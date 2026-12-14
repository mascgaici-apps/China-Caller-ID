package com.chinacallerid.caller

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.ConcurrentHashMap

/**
 * Adds non-interactive, translucent region labels to phone-number nodes exposed by
 * supported dialer accessibility trees. All number matching and lookup stay on-device.
 */
/** Runtime-only signal: distinguishes a user-enabled service from a service currently bound by Android. */
object CallerRegionServiceRuntime {
    @Volatile
    var isConnected: Boolean = false
        private set

    fun markConnected() {
        isConnected = true
    }

    fun markDisconnected() {
        isConnected = false
    }
}

class CallerRegionOverlayService : AccessibilityService() {
    private val mainHandler by lazy { android.os.Handler(mainLooper) }
    private val lookupExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "caller-region-overlay").apply { isDaemon = true }
    }
    private val generation = AtomicLong()
    // Region lookup is local and deterministic; memoizing it keeps repeated scroll
    // frames from waiting behind identical database queries.
    private val regionLabelCache = ConcurrentHashMap<String, String?>()
    private data class OverlayHost(val context: Context, val manager: WindowManager, val metrics: DisplayMetrics)
    private data class OverlayEntry(val view: View, val manager: WindowManager)
    private data class RootEntry(val root: AccessibilityNodeInfo, val displayId: Int)
    private val overlays = linkedMapOf<String, OverlayEntry>()
    private val overlayHosts = mutableMapOf<Int, OverlayHost>()
    private val displayManager by lazy { getSystemService(Context.DISPLAY_SERVICE) as DisplayManager }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = invalidateDisplayHosts()
        override fun onDisplayRemoved(displayId: Int) = invalidateDisplayHosts()
        override fun onDisplayChanged(displayId: Int) = invalidateDisplayHosts()
    }
    private var scanRunnable: Runnable? = null
    private var lookupFuture: Future<*>? = null
    private var pendingEventAnchor: VisibleNumber? = null
    private var pendingEventPackage: String? = null
    private var displaySettingReceiverRegistered = false
    private val displaySettingReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: android.content.Intent?) {
            regionLabelCache.clear()
            if (OverlayDisplaySettings.isEnabled(this@CallerRegionOverlayService)) {
                scheduleScan()
            } else {
                clearOverlays()
            }
        }
    }
    @Volatile private var destroyed = false

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onServiceConnected() {
        super.onServiceConnected()
        CallerRegionServiceRuntime.markConnected()
        displayManager.registerDisplayListener(displayListener, mainHandler)
        if (!displaySettingReceiverRegistered) {
            val filter = android.content.IntentFilter(OverlayDisplaySettings.ACTION_CHANGED)
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(displaySettingReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(displaySettingReceiver, filter)
            }
            displaySettingReceiverRegistered = true
        }
        scheduleScan()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Fold/unfold and rotation can change the active display bounds. Rebuild
        // every label from fresh accessibility coordinates instead of retaining
        // positions measured for the previous screen configuration.
        clearOverlays()
        overlayHosts.clear()
        scheduleScan()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val observedPackage = event.packageName?.toString()
        CallerRegionOverlayDiagnostics.recordEvent(
            this, event.eventType, observedPackage,
            CallerRegionOverlayWindowPolicy.isSupported(observedPackage)
        )
        val isWindowTransition = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED

        // Window-transition event package names are not a reliable source of
        // foreground ownership: our own TYPE_APPLICATION_OVERLAY can generate
        // TYPE_WINDOWS_CHANGED events. Do not clear labels based on that event
        // alone. Debounce a scan and let rootInActiveWindow.packageName decide
        // whether the actual active content belongs to a supported phone app.
        if (isWindowTransition) {
            scheduleScan(WINDOW_SCAN_DELAY_MS)
            return
        }

        val packageName = event.packageName?.toString() ?: return
        if (packageName == packageNameSelf || !CallerRegionOverlayWindowPolicy.isSupported(packageName)) return
        val scanDelay = if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            SCROLL_SCAN_DELAY_MS
        } else {
            TEXT_SCAN_DELAY_MS
        }
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_FOCUSED -> captureEventTextAnchor(event, packageName)
        }
        scheduleScan(scanDelay)
    }

    override fun onInterrupt() {
        clearOverlays()
    }

    override fun onUnbind(intent: android.content.Intent): Boolean {
        CallerRegionServiceRuntime.markDisconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        CallerRegionServiceRuntime.markDisconnected()
        destroyed = true
        if (displaySettingReceiverRegistered) {
            runCatching { unregisterReceiver(displaySettingReceiver) }
            displaySettingReceiverRegistered = false
        }
        mainHandler.removeCallbacksAndMessages(null)
        clearOverlays()
        overlayHosts.clear()
        runCatching { displayManager.unregisterDisplayListener(displayListener) }
        lookupExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun scheduleScan(delayMs: Long = SCAN_DELAY_MS) {
        if (destroyed) return
        if (!OverlayDisplaySettings.isEnabled(this)) {
            clearOverlays()
            return
        }
        // Coalesce bursts of dial-pad edits into one fresh scan. Replacing the
        // pending callback (rather than dropping events while a scan is queued)
        // ensures the final typed/deleted digits are not lost between key taps.
        scanRunnable?.let(mainHandler::removeCallbacks)
        val task = Runnable {
            scanRunnable = null
            if (!destroyed) scanActiveWindow()
        }
        scanRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    private fun scanActiveWindow() {
        if (!OverlayDisplaySettings.isEnabled(this)) {
            clearOverlays()
            return
        }

        // Incoming-call UI, lock-screen call UI and the folded cover display may
        // expose separate accessibility windows. Looking only at
        // rootInActiveWindow misses valid call windows whenever SystemUI or another
        // top-level window owns focus. Inspect only explicitly supported phone
        // packages across interactive windows; never traverse arbitrary apps.
        val roots = accessibilityRoots()
        rootInActiveWindow?.let { activeRoot ->
            val activePackage = activeRoot.packageName?.toString()
            if (CallerRegionOverlayWindowPolicy.isSupported(activePackage)) {
                if (roots.none { it.root.windowId == activeRoot.windowId }) {
                    roots.add(RootEntry(activeRoot, displayIdForWindow(activeRoot.windowId)))
                } else {
                    @Suppress("DEPRECATION")
                    activeRoot.recycle()
                }
            } else {
                @Suppress("DEPRECATION")
                activeRoot.recycle()
            }
        }
        if (roots.isEmpty()) {
            CallerRegionOverlayDiagnostics.recordScan(this, 0, 0, 0, 0)
            clearOverlays()
            return
        }

        val candidates = ArrayList<VisibleNumber>(MAX_LABELS)
        val obstaclesByDisplay = linkedMapOf<Int, MutableList<Rect>>()
        val scannedNodeCount = intArrayOf(0)
        val supportedWindowCount = roots.count { entry ->
            CallerRegionOverlayWindowPolicy.isSupported(entry.root.packageName?.toString())
        }
        roots.forEach { entry ->
            val root = entry.root
            try {
                val activePackage = root.packageName?.toString()
                if (!CallerRegionOverlayWindowPolicy.isSupported(activePackage)) return@forEach
                val host = overlayHost(entry.displayId) ?: return@forEach
                val screenBounds = Rect(0, 0, host.metrics.widthPixels, host.metrics.heightPixels)
                val obstacles = obstaclesByDisplay.getOrPut(entry.displayId) { arrayListOf() }
                collectVisibleNumbers(root, candidates, obstacles, 0, screenBounds, scannedNodeCount, entry.displayId)
                val eventAnchor = pendingEventAnchor
                if (pendingEventPackage == activePackage && eventAnchor != null) {
                    addCandidate(eventAnchor.number, eventAnchor.bounds, candidates, eventAnchor.identity, entry.displayId)
                    pendingEventPackage = null
                    pendingEventAnchor = null
                }
            } catch (_: RuntimeException) {
                // Vendor accessibility windows can disappear between enumeration
                // and traversal during call-screen transitions. Keep other roots.
            } finally {
                @Suppress("DEPRECATION")
                root.recycle()
            }
        }
        CallerRegionOverlayDiagnostics.recordScan(
            this, roots.size, supportedWindowCount, scannedNodeCount[0], candidates.size
        )
        if (candidates.isEmpty()) {
            clearOverlays()
            return
        }

        // Remove labels whose exact number-and-bounds anchor is no longer in
        // any supported visible phone window before starting database work.
        val visibleKeys = candidates.mapTo(HashSet(candidates.size)) { overlayKey(it.displayId, it.key) }
        overlays.keys.filter { it !in visibleKeys }.toList().forEach { key ->
            overlays.remove(key)?.let { entry -> runCatching { entry.manager.removeView(entry.view) } }
        }
        lookupFuture?.cancel(true)
        val requestGeneration = generation.incrementAndGet()
        lookupFuture = runCatching {
            lookupExecutor.submit {
                val results = ArrayList<OverlayResult>(candidates.size)
                for (item in candidates) {
                    if (Thread.currentThread().isInterrupted || destroyed) return@submit
                    val label = regionLabelCache.computeIfAbsent(item.number) { number ->
                        runCatching {
                            when (val identity = CallerIdentityDirectory.resolve(
                                number, CallerInfoSettings.identityPreferences(applicationContext)
                            )) {
                                is CallerIdentityLabel.Risk -> "风险提示：${identity.text}"
                                is CallerIdentityLabel.Organization -> identity.text
                                null -> if (CallerInfoSettings.showRegion(applicationContext)) {
                                    val mobileRegion = CallerRegionDatabase.getInstance(applicationContext).lookup(number)
                                    mobileRegion?.displayName()
                                        ?: LandlineAreaCodeLookup.lookup(applicationContext, number)
                                } else null
                            }
                        }.getOrNull()
                    }
                    CallerRegionOverlayDiagnostics.recordLookup(applicationContext, label != null)
                    if (label == null) continue
                    if (Thread.currentThread().isInterrupted || destroyed) return@submit
                    results += OverlayResult(item.key, item.bounds, label, item.displayId)
                }
                if (!Thread.currentThread().isInterrupted && !destroyed) {
                    mainHandler.post {
                        if (!destroyed && requestGeneration == generation.get()) {
                            renderResults(results, candidates, obstaclesByDisplay)
                        }
                    }
                }
            }
        }.getOrNull()
    }

    /**
     * Samsung's dial-pad input can expose the edited value on the text-change
     * event source even when the active-window tree omits that transient node.
     * Capture its exact bounds once, then merge it into the next debounced scan.
     */
    private fun captureEventTextAnchor(event: AccessibilityEvent, packageName: String) {
        val source = event.source ?: return
        try {
            if (!source.isVisibleToUser ||
                !CallerRegionOverlayAnchorPolicy.isTextAnchor(source.className?.toString(), source.childCount)
            ) return
            val text = buildString {
                source.text?.toString()?.takeIf { it.isNotBlank() }?.let(::append)
                source.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let {
                    if (isNotEmpty()) append(' ')
                    append(it)
                }
                // Some Samsung dial-pad builds publish the edited value on
                // AccessibilityEvent.text while source.text is temporarily stale.
                event.text.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                    .forEach { value ->
                        if (isNotEmpty() && !contains(value)) append(' ')
                        if (!contains(value)) append(value)
                    }
            }
            val number = PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber(text)
            if (number == null) {
                // A deletion below the seven-digit mobile allocation threshold
                // must immediately invalidate the previous dial-pad badge.
                val className = source.className?.toString().orEmpty()
                if (className.endsWith("EditText")) {
                    pendingEventAnchor = null
                    pendingEventPackage = packageName
                }
                return
            }
            val bounds = Rect()
            source.getBoundsInScreen(bounds)
            val displayId = displayIdForWindow(source.windowId)
            val host = overlayHost(displayId) ?: return
            val screenBounds = Rect(0, 0, host.metrics.widthPixels, host.metrics.heightPixels)
            if (bounds.isEmpty || !bounds.intersect(screenBounds) ||
                !isPlausibleNumberAnchor(bounds, screenBounds)
            ) return
            val identity = source.viewIdResourceName?.takeIf { it.isNotBlank() }
                ?: source.className?.toString().orEmpty()
            val key = stableOverlayKey(number, identity, bounds)
            pendingEventAnchor = VisibleNumber(number, key, Rect(bounds), identity, displayId)
            pendingEventPackage = packageName
        } finally {
            @Suppress("DEPRECATION")
            source.recycle()
        }
    }

    private fun collectVisibleNumbers(
        node: AccessibilityNodeInfo,
        output: MutableList<VisibleNumber>,
        interactiveObstacles: MutableList<Rect>,
        depth: Int,
        screenBounds: Rect,
        scannedNodeCount: IntArray,
        displayId: Int
    ) {
        // Bound total work as well as recursion depth. Some vendor accessibility
        // trees contain very wide recycled hierarchies; a depth limit alone does
        // not prevent a single scan from visiting thousands of sibling nodes.
        if (depth > MAX_TREE_DEPTH || scannedNodeCount[0] >= MAX_SCANNED_NODES) return
        scannedNodeCount[0]++
        // Ignore accessibility nodes that are hidden or positioned outside the
        // currently usable display. Some dialers keep recycled/off-screen rows
        // in their accessibility tree during fast scrolling.
        if (!node.isVisibleToUser) return
        val nodeBounds = Rect()
        node.getBoundsInScreen(nodeBounds)
        if (!nodeBounds.isEmpty && nodeBounds.width() > 0 && nodeBounds.height() > 0 &&
            Rect.intersects(nodeBounds, screenBounds) &&
            CallerRegionOverlayAnchorPolicy.isInteractiveObstacle(
                node.className?.toString(), node.isClickable, node.isFocusable
            )
        ) {
            val visibleControlBounds = Rect(nodeBounds)
            if (visibleControlBounds.intersect(screenBounds) &&
                visibleControlBounds.width() <= (screenBounds.width() * MAX_CONTROL_WIDTH_FRACTION).toInt() &&
                visibleControlBounds.height() <= (screenBounds.height() * MAX_CONTROL_HEIGHT_FRACTION).toInt() &&
                interactiveObstacles.none { it == visibleControlBounds }
            ) {
                interactiveObstacles += visibleControlBounds
            }
        }
        val text = buildString {
            node.text?.toString()?.let(::append)
            node.contentDescription?.toString()?.let {
                if (isNotEmpty()) append(' ')
                append(it)
            }
        }
        // Prefer actual text-bearing widgets or leaf accessibility nodes. A
        // clickable row/container can expose its descendant number as aggregate
        // text while its bounds span the whole row; anchoring to that container
        // would place the badge far away from the number itself.
        if (text.isNotBlank() && CallerRegionOverlayAnchorPolicy.isTextAnchor(
                node.className?.toString(), node.childCount
            )
        ) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (!bounds.isEmpty && bounds.width() > 0 && bounds.height() > 0 &&
                Rect.intersects(bounds, screenBounds)) {
                // Clip partially visible rows to the actual display. Accessibility
                // trees can retain off-screen portions of recycled list items; using
                // their unclipped bounds would push a label away from the visible row.
                val visibleBounds = Rect(bounds)
                if (visibleBounds.intersect(screenBounds) &&
                    isPlausibleNumberAnchor(visibleBounds, screenBounds)) {
                    // The node's bounds must identify one unambiguous number.
                    // Very large row/container bounds are not reliable text anchors:
                    // skip them and let a more precise child text node win instead.
                    PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber(text)?.let { number ->
                        if (output.size < MAX_LABELS) {
                            val identity = node.viewIdResourceName?.takeIf { it.isNotBlank() }
                                ?: node.className?.toString().orEmpty()
                            addCandidate(number, visibleBounds, output, identity, displayId)
                        }
                    }
                }
            }
        }
        for (index in 0 until node.childCount) {
            val child = runCatching { node.getChild(index) }.getOrNull() ?: continue
            try {
                collectVisibleNumbers(child, output, interactiveObstacles, depth + 1, screenBounds, scannedNodeCount, displayId)
            } finally {
                @Suppress("DEPRECATION")
                child.recycle()
            }
        }
    }

    private fun stableOverlayKey(number: String, identity: String, bounds: Rect): String =
        CallerRegionOverlayAnchorPolicy.stableOverlayKey(
            number, identity, bounds.left, bounds.top, bounds.right, bounds.bottom
        )

    private fun isPlausibleNumberAnchor(bounds: Rect, screenBounds: Rect): Boolean {
        if (screenBounds.width() <= 0 || screenBounds.height() <= 0) return false
        // A phone-number TextView should occupy a local part of the screen. Full-row
        // containers are poor anchors because placing a label beside their right edge
        // can put it far away from the actual number. Child nodes remain eligible.
        return bounds.width() <= (screenBounds.width() * MAX_ANCHOR_WIDTH_FRACTION).toInt() &&
            bounds.height() <= (screenBounds.height() * MAX_ANCHOR_HEIGHT_FRACTION).toInt()
    }

    private fun addCandidate(
        number: String,
        bounds: Rect,
        output: MutableList<VisibleNumber>,
        identity: String,
        displayId: Int
    ) {
        val overlappingIndex = output.indexOfFirst { existing ->
            existing.displayId == displayId && existing.number == number &&
                existing.identity == identity && Rect.intersects(existing.bounds, bounds)
        }
        if (overlappingIndex >= 0) {
            val existing = output[overlappingIndex]
            val newArea = bounds.width().toLong() * bounds.height().toLong()
            val oldArea = existing.bounds.width().toLong() * existing.bounds.height().toLong()
            if (newArea >= oldArea) return
            output.removeAt(overlappingIndex)
        }
        val key = stableOverlayKey(number, identity, bounds)
        val existingIndex = output.indexOfFirst { it.displayId == displayId && it.key == key }
        if (existingIndex >= 0) {
            val existing = output[existingIndex]
            val newArea = bounds.width().toLong() * bounds.height().toLong()
            val oldArea = existing.bounds.width().toLong() * existing.bounds.height().toLong()
            if (newArea >= oldArea) return
            output.removeAt(existingIndex)
        }
        output += VisibleNumber(number, key, Rect(bounds), identity, displayId)
    }

    private fun renderResults(
        results: List<OverlayResult>,
        visibleAnchors: List<VisibleNumber>,
        obstaclesByDisplay: Map<Int, List<Rect>>
    ) {
        val wanted = results.mapTo(HashSet(results.size)) { overlayKey(it.displayId, it.key) }
        overlays.keys.filter { it !in wanted }.toList().forEach { key ->
            overlays.remove(key)?.let { entry -> runCatching { entry.manager.removeView(entry.view) } }
        }
        // Reserve every visible number anchor before placing any badge. This
        // prevents a badge for one call-log row from covering the number in a
        // neighboring row. Also reserve badges already placed in this pass.
        val placedByDisplay = mutableMapOf<Int, MutableList<CallerRegionOverlayObstacle>>()

        results.forEach { result ->
            val host = overlayHost(result.displayId) ?: return@forEach
            val entryKey = overlayKey(result.displayId, result.key)
            val existingEntry = overlays[entryKey]
            val existingView = existingEntry?.view as? TextView
            val view = existingView ?: createLabel(host.context)
            view.text = result.label
            view.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val controlObstacles = obstaclesByDisplay[result.displayId].orEmpty()
                .filterNot { it == result.bounds }
                .map { bounds ->
                    CallerRegionOverlayObstacle(bounds.left, bounds.top, bounds.right, bounds.bottom)
                }
            val numberObstacles = visibleAnchors.filter { it.displayId == result.displayId && it.key != result.key }
                .map { anchor -> CallerRegionOverlayObstacle(
                    anchor.bounds.left, anchor.bounds.top, anchor.bounds.right, anchor.bounds.bottom
                ) }
            val placed = placedByDisplay.getOrPut(result.displayId) { arrayListOf() }
            val obstacles = numberObstacles + controlObstacles.map { bounds ->
                CallerRegionOverlayObstacle(bounds.left, bounds.top, bounds.right, bounds.bottom)
            } + placed
            val position = CallerRegionOverlayPlacement.calculate(
                numberLeft = result.bounds.left,
                numberTop = result.bounds.top,
                numberRight = result.bounds.right,
                numberBottom = result.bounds.bottom,
                screenWidth = host.metrics.widthPixels,
                screenHeight = host.metrics.heightPixels,
                labelWidth = view.measuredWidth,
                labelHeight = view.measuredHeight,
                horizontalGap = dp(6, host.context),
                verticalGap = dp(2, host.context),
                obstacles = obstacles
            )
            if (position == null) {
                CallerRegionOverlayDiagnostics.recordOverlay(this, "placement_rejected")
                // Never force a badge onto the number or a call control when
                // the current viewport has no safe, non-overlapping placement.
                overlays.remove(entryKey)?.let { unsafeEntry ->
                    runCatching { unsafeEntry.manager.removeView(unsafeEntry.view) }
                }
                return@forEach
            }

            val safeX = position.x.coerceAtLeast(0)
            val targetY = position.y
            if (existingView == null) {
                // Attach the label at its final coordinates so it never flashes
                // at the top-left corner before the first layout update.
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    windowAnimations = 0
                    x = safeX
                    y = targetY
                }
                runCatching { host.manager.addView(view, params) }
                    .onSuccess {
                        CallerRegionOverlayDiagnostics.recordOverlay(this, "added")
                        overlays[entryKey] = OverlayEntry(view, host.manager)
                        placed += CallerRegionOverlayObstacle(
                            safeX, targetY, safeX + view.measuredWidth, targetY + view.measuredHeight
                        )
                    }
                    .onFailure {
                        CallerRegionOverlayDiagnostics.recordOverlay(this, "add_failed")
                    }
            } else {
                val params = view.layoutParams as? WindowManager.LayoutParams
                val positioned = if (params == null) {
                    false
                } else if (params.x != safeX || params.y != targetY) {
                    // Avoid redundant window updates that can feed accessibility
                    // TYPE_WINDOWS_CHANGED events back into the scan scheduler.
                    params.x = safeX
                    params.y = targetY
                    runCatching { host.manager.updateViewLayout(view, params) }
                        .onSuccess { CallerRegionOverlayDiagnostics.recordOverlay(this, "updated") }
                        .onFailure { CallerRegionOverlayDiagnostics.recordOverlay(this, "update_failed") }
                        .isSuccess
                } else {
                    true
                }
                if (positioned) {
                    placed += CallerRegionOverlayObstacle(
                        safeX, targetY, safeX + view.measuredWidth, targetY + view.measuredHeight
                    )
                } else {
                    overlays.remove(entryKey)
                    runCatching { host.manager.removeView(view) }
                }
            }
        }
    }

    private fun createLabel(context: Context): TextView = TextView(context).apply {
        // A restrained system-chip appearance: compact typography, opaque-enough
        // contrast, subtle outline and a small elevation without a flashy glow.
        textSize = 11f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        letterSpacing = 0.01f
        includeFontPadding = false
        setTextColor(Color.rgb(248, 249, 250))
        setPadding(dp(9, context), dp(5, context), dp(9, context), dp(5, context))
        minHeight = dp(26, context)
        alpha = 0.96f
        elevation = dp(2, context).toFloat()
        background = GradientDrawable().apply {
            setColor(Color.argb(232, 32, 33, 36))
            cornerRadius = dp(9, context).toFloat()
            setStroke(dp(1, context), Color.argb(42, 255, 255, 255))
        }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
        isFocusable = false
        maxLines = 1
        setIncludeFontPadding(false)
    }

    private fun clearOverlays() {
        pendingEventAnchor = null
        pendingEventPackage = null
        generation.incrementAndGet()
        lookupFuture?.cancel(true)
        lookupFuture = null
        overlays.values.toList().forEach { entry ->
            runCatching { entry.manager.removeView(entry.view) }
        }
        overlays.clear()
    }

    private fun overlayHost(displayId: Int): OverlayHost? {
        overlayHosts[displayId]?.let { return it }
        return runCatching {
            val hostContext = if (android.os.Build.VERSION.SDK_INT >= 30) {
                val display = displayManager.getDisplay(displayId) ?: return null
                createDisplayContext(display).createWindowContext(
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, null
                )
            } else {
                if (displayId != android.view.Display.DEFAULT_DISPLAY) return null
                this
            }
            val manager = hostContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
            OverlayHost(hostContext, manager, hostContext.resources.displayMetrics).also {
                overlayHosts[displayId] = it
            }
        }.getOrNull()
    }

    /**
     * getWindows() is scoped to the service's current display. Foldable cover
     * displays are separate logical displays on some Samsung builds, so querying
     * only that list silently misses the entire incoming-call window tree.
     * API 33 added getWindowsOnAllDisplays(); use it whenever available.
     */
    private fun accessibilityRoots(): MutableList<RootEntry> {
        val result = mutableListOf<RootEntry>()
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val allDisplays = getWindowsOnAllDisplays()
                for (displayIndex in 0 until allDisplays.size()) {
                    val displayId = allDisplays.keyAt(displayIndex)
                    val displayWindows = allDisplays.valueAt(displayIndex) ?: continue
                    displayWindows.forEach { window ->
                        runCatching { window.root }.getOrNull()?.let { root ->
                            result += RootEntry(root, displayId)
                        }
                    }
                }
            } else {
                windows.forEach { window ->
                    runCatching { window.root }.getOrNull()?.let { root ->
                        result += RootEntry(
                            root,
                            if (android.os.Build.VERSION.SDK_INT >= 30) window.displayId
                            else android.view.Display.DEFAULT_DISPLAY
                        )
                    }
                }
            }
        }
        return result
    }

    private fun displayIdForWindow(windowId: Int): Int {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val allDisplays = getWindowsOnAllDisplays()
                for (displayIndex in 0 until allDisplays.size()) {
                    val displayId = allDisplays.keyAt(displayIndex)
                    if (allDisplays.valueAt(displayIndex)?.any { it.id == windowId } == true) {
                        return displayId
                    }
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT < 30) return android.view.Display.DEFAULT_DISPLAY
        return windows.firstOrNull { it.id == windowId }?.displayId ?: android.view.Display.DEFAULT_DISPLAY
    }

    private fun overlayKey(displayId: Int, key: String): String = "$displayId|$key"

    private fun invalidateDisplayHosts() {
        if (destroyed) return
        clearOverlays()
        overlayHosts.clear()
        scheduleScan()
    }

    private fun dp(value: Int, context: Context = this): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private data class VisibleNumber(
        val number: String, val key: String, val bounds: Rect, val identity: String, val displayId: Int
    )
    private data class OverlayResult(val key: String, val bounds: Rect, val label: String, val displayId: Int)

    companion object {
        private const val packageNameSelf = "com.chinacallerid"
        // Keep number tracking responsive while coalescing the event bursts emitted
        // by Samsung dial-pad edits and fast list scrolling.
        private const val SCAN_DELAY_MS = 40L
        private const val TEXT_SCAN_DELAY_MS = 24L
        private const val SCROLL_SCAN_DELAY_MS = 16L
        private const val WINDOW_SCAN_DELAY_MS = 45L
        private const val MAX_LABELS = 40
        private const val MAX_TREE_DEPTH = 24
        private const val MAX_SCANNED_NODES = 4_000
        private const val MAX_ANCHOR_WIDTH_FRACTION = 0.82f
        private const val MAX_ANCHOR_HEIGHT_FRACTION = 0.22f
        private const val MAX_CONTROL_WIDTH_FRACTION = 0.50f
        private const val MAX_CONTROL_HEIGHT_FRACTION = 0.25f

        private val PHONE_PATTERN = Regex("""(?:\+?86[ -]?)?1[3-9](?:[ -]?\d){9}""")
    }
}
