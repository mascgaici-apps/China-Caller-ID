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

## F. 可见归属地悬浮标签专项验收

> 本节只在功能分支完成代码审查、自动化检查通过，并明确提供可覆盖安装的同签名测试包后执行。当前实现尚未在 SM-F731N 真机验证，不要把 CI 成功视为可以验收或发布。

### F1. 权限与范围

1. 在应用内查看“显示在其他应用上层”和“号码界面识别服务”的用途说明，确认两项权限均由用户主动进入系统设置授权。
2. 只授权悬浮窗、不启用无障碍服务：不应出现号码标签。
3. 启用无障碍服务但关闭悬浮窗：不应崩溃，也不应残留标签；重新授权后可恢复。
4. 打开非电话类应用，确认不会出现归属地标签；切换离开电话/联系人/短信支持界面后，旧标签应及时消失。
5. 撤销任一权限、关闭服务或强制停止应用，确认标签消失且系统电话仍可正常使用。

### F2. 来电与通话界面

1. 分别在锁屏和解锁状态接收一个可识别的大陆手机号来电，观察号码附近是否出现唯一、半透明的省份/城市标签。
2. 标签不得覆盖号码关键字符、接听/拒接按钮或系统来电操作区域，也不得拦截触摸。
3. 对未知号码、非大陆手机号、无法唯一识别的号码，不显示猜测出来的归属地。
4. 接听后检查通话中界面；挂断后确认标签不残留在其他应用或桌面。
5. 锁屏来电若因系统安全窗口或 Samsung 受保护窗口而无法显示，记录实际现象，不得以解锁来电表现代替锁屏验收。

### F3. 通话记录与拨号盘

1. 打开三星电话 App 的最近通话列表，确认每个可见且可唯一识别的号码旁显示对应标签；相同号码出现在不同记录行时，每一行都应跟随自己的号码节点。
2. 快速上下滚动列表，确认标签随可见行更新，不闪烁、不串行、不把上一屏归属地留在新号码旁。
3. 打开号码详情页，检查标签位置与号码对应；返回列表后不应遗留重复标签。
4. 在拨号盘逐位输入、删除和替换号码，检查标签只在号码足够完整且唯一可识别时更新；清空号码后标签应消失。
5. 对包含多个号码的短信/联系人描述或混合文本，不能把一个号码的归属地贴到整段文字旁；只有号码节点本身能唯一锚定时才显示。

### F4. 折叠屏、坐标与生命周期

1. 分别在 Z Flip5 内屏和外屏测试来电、通话记录和拨号盘；记录每个界面的实际包名及标签位置。
2. 在通话记录列表滚动时折叠/展开设备，确认旧坐标标签先清理，再按新屏幕坐标重新定位。
3. 测试屏幕旋转、锁屏/解锁、电话界面与其他应用来回切换，确认无残留、无重复标签、无崩溃。
4. 检查屏幕四边和底部导航/系统栏附近的号码，标签必须尽量留在可见区域；无法放置时宁可不显示，也不能遮挡关键通话控件。
5. 在飞行模式或关闭网络后重复查询，已打包的本地号码库仍应工作。

### F5. 结果记录

- 对每个失败界面记录：内屏/外屏、锁屏状态、界面名称、实际前台包名、是否出现号码节点、标签是否出现及其相对位置。
- 截图前遮盖电话号码、联系人姓名、通话时间及其他个人信息；不要提交原始号码或包含个人号码的无障碍日志。
- 若界面没有标签，先记录权限状态和界面包名；不要通过放宽到全局扫描或猜测号码来掩盖兼容性问题。

## 验收标准

- [ ] 正式 APK 可安装/覆盖升级，签名一致。
- [ ] 来电界面、通话记录列表和拨号盘的悬浮标签通过 F 节真机验收；未实测的界面明确标记未验证。
- [ ] 标签不串号、不残留、不遮挡通话控件；离开支持界面或撤销权限后及时消失。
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
