# 系统架构

FCM 服务端 → GMS 长连接 → GMS 本地队列 → HyperOS 广播和应用唤醒 → 目标应用通知。MCS 向服务端反馈设备休眠状态。

生产代码位于 app/src/main/java/io/github/virgooooox/pushawake/。

| 组件 | 源码 | 边界 |
| --- | --- | --- |
| LSPosed Hook | Hooker、Utils | 连接、唤醒、队列、MCS |
| 策略 | Policy、NightFreezePolicy、McsPolicy | 应用授权、时段、MCS 持续开关 |
| Queue 适配 | GmsMapping、MappingVerifier、QueueTemplate | 独立严格结构模板 |
| MCS 适配 | McsMapping、McsMappingVerifier、McsTemplate | 独立严格结构模板及协议字段 |
| 公共适配 | GmsIdentity、GmsVersion、MappingStore、Adaptation*、DexKitScanner | 管理 App 扫描、指纹绑定、缓存、更新触发；未知结构原生回退 |
| 管理界面 | MainActivity、UiKit、ServiceBroker、RuntimeStatus、RuntimeStatusReader | 配置与各层诊断 |

MCS 默认关闭，用户启用后持续生效。只允许验证过的出站结构，保留系统实际 Doze 和消息正文、Priority、TTL。未知 GMS 版本不得猜测符号。

分支使用独立应用 ID `io.github.jiajiaxd.pushawake`，Java 命名空间沿用上游。管理端和 Hook 端均按当前构建的应用 ID 识别诊断记录与更新信号。

连接保护独立于应用名单。即时投递和强停后接收都依赖唤醒授权，两者互不依赖。AMS 只为调用者 UID 与 GMS 进程一致且目标明确的 FCM 接收广播追加停止包投递标志。停止原因在这里不可区分，因此默认关闭。验证时对比同一应用在开关关闭和开启两种情况下的广播结果，分别检查消息到达 GMS、广播成功和用户实际看到通知，避免将三者混淆。

Queue 与 MCS 的完整审计映射独立编译至 PresetMappings；三个历史样本的 Base APK 与包含 DEX 的 split 指纹均须精确匹配。缓存按 VersionCode 保存且读取时仍严格校验本机安装身份；未知构建走原有扫描与结构验证，禁止按版本号猜测。适配状态与 Hook 实际挂载分别展示。
