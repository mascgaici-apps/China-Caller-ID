# SM-F731N 实机验收测试清单

本清单用于首轮真实设备验收。CI 通过只证明代码可构建、单元测试通过及发布 APK 签名正确；**不能替代 Galaxy Z Flip5（SM-F731N）上的电话、通知和运营商网络测试**。

## 测试环境记录

- 设备型号：SM-F731N
- Android / One UI 版本：
- 基带版本（设置 > 关于手机 > 软件信息）：
- SIM：运营商、实体卡/eSIM、卡槽：
- 默认移动数据卡：
- 测试地点与日期：
- 应用版本 / versionCode：
- 安装来源：GitHub Actions 的 signed-release-apk（不要使用 debug-validation-only）

请勿在报告或截图中暴露电话号码、IMEI、IMSI、ICCID、账户信息或短信内容。

## A. 安装与权限

1. 安装正式签名 APK；如果设备已有旧版，直接覆盖安装，确认 Android 没有提示签名不一致。
2. 打开应用，先不授予权限，确认页面明确显示权限未授权，不崩溃。
3. 点击“授权网络诊断与通知权限”，分别检查电话状态权限和通知权限状态。
4. 暂不启用来电筛选角色，退出再进入应用，确认权限状态和诊断页面正常刷新。
5. 确认应用没有要求设为默认拨号器，也没有请求通讯录、通话记录或短信权限。

## B. 来电归属地

1. 在确认不会影响现有骚扰拦截功能后，再手动授予“来电筛选角色”。若 Samsung/其他拦截应用因此发生角色变化，立即停止测试并恢复原设置。
2. 用另一部手机分别拨打测试号码：已知中国大陆号码、未知/不在数据库号码、带 +86 格式号码（仅在可安全安排时）。
3. 每次来电都确认：电话正常响铃、可接听、可拒接；应用不自动静音、不自动拒接、不隐藏通话记录或系统通知。
4. 对已收录号码，检查通知省份/城市/运营商是否合理；对未知号码，不应伪造归属地。
5. 锁屏状态下触发一次测试来电，确认通知不会在锁屏上直接显示归属地详情；解锁后可按系统通知隐私设置查看。
6. 在系统设置中关闭该通知渠道或应用通知，再测试一次；应用必须尊重用户关闭设置，不得自行重新开启。

## C. 数据库与稳定性

1. 首次启动等待数据库预热完成，再进行归属地查询。
2. 连续多次来电，检查应用不崩溃、不明显拖慢响铃，通知不会全部覆盖成同一条。
3. 强制停止后重新打开应用，再测试查询。
4. 重启手机后再次测试。
5. 在网络关闭状态下测试：已打包的号码库仍应可查询。
6. 记录任何“数据库初始化失败”或“Caller region lookup failed”日志；不要把含个人号码的日志或通话截图公开。

## D. 双 SIM 与网络诊断

1. 分别在单 SIM、双 SIM（若有条件）状态打开诊断页。
2. 确认每个 SIM 卡槽显示的运营商、默认移动数据卡标记和该卡网络类型没有串卡。
3. 在系统设置中切换默认移动数据 SIM，返回应用，确认摘要会更新；不要沿用上一张 SIM 的 5G 显示状态。
4. 开关飞行模式、移动数据，等待网络稳定后手动刷新诊断。
5. 在确实有 5G 覆盖且套餐/账户允许的地点测试，记录系统状态栏显示、应用报告的网络类型与 NSA/SA 标记。
6. 如果应用显示 LTE，不要仅凭这一点断定手机不支持 5G；如果显示 NR，也不要仅凭 UI 标记认定所有 5G 频段/组合均可用。

## E. 折叠屏与生命周期

1. 分别在外屏和内屏打开应用（若系统允许），检查页面内容可滚动、按钮可操作、系统栏不遮挡文字。
2. 打开应用后切换到后台、锁屏、解锁，再返回；确认旧 SIM 的 5G 标记不会残留。
3. 旋转/折叠/展开设备并反复进入退出页面，检查不崩溃、诊断回调不会重复堆积。

## 验收标准

- [ ] 正式 APK 可安装/覆盖升级，签名一致。
- [ ] 所有来电均正常放行，系统电话行为不受应用干扰。
- [ ] 已知号码归属地基本正确，未知号码不产生错误结论。
- [ ] 通知权限/通知渠道关闭时应用尊重系统设置。
- [ ] 首次初始化、重启、离线查询均稳定。
- [ ] 双 SIM 切换后诊断信息对应正确 SIM。
- [ ] 5G 结论与 Android 实际回报一致，未知/不可读值明确标注。
- [ ] 折叠/展开、后台/前台切换不崩溃。

## 发现问题时提供的信息

请提供应用版本、Android/One UI 版本、复现步骤、预期结果、实际结果，以及已去除个人标识的诊断报告。不要发送电话号码、IMEI、IMSI、ICCID、Keystore、密码或包含这些信息的原始日志。

**限制：**普通无 Root 应用无法修改三星 CSC、基带 NV、运营商白名单或受保护的网络模式配置。本清单只验证诊断准确性与引导能力，不承诺通过应用本身恢复 5G 注册。

## GitHub in-app update acceptance

1. Install the signed release APK from the current published release.
2. Open **检查软件更新** with a working network connection; confirm the app reports the current version when no newer stable Release exists.
3. Increment `versionCode` and `versionName`, update `CHANGELOG.md`, and push to `main`; confirm the release workflow publishes the matching version and the app displays its version and release notes.
4. Start the in-app download; confirm the Android Download Manager notification reports progress and completion.
5. Tap the completed download notification and confirm Android presents the package installer.
6. Confirm the installer recognizes this as an update to the existing `com.chinacallerid` app, not a separate app; complete the system confirmation and verify app data/settings remain.
7. Confirm an APK signed with a different certificate is rejected by Android, and confirm no silent installation occurs.
8. Test a failed/offline GitHub request; the app must remain usable and report the failure without blocking caller-ID functions.

The update download is stored in the app-specific external Downloads directory to avoid requesting broad storage permission. Android still controls package installation and may require the user to allow installs from the component that opens the downloaded APK.
