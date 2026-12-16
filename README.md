# 定位诊断助手（Android）

这是一个原生 Android Studio Java 示例项目，提供：
- 精确/大致位置权限状态检查
- GPS、网络定位及系统位置总开关检查
- 读取系统最近一次定位及单次定位更新
- 展示经纬度、精度、定位来源、时间
- 展示 Android 系统提供的模拟位置标记
- 使用系统 Geocoder 查询地点/地址经纬度

## 安全与适用范围
本项目用于设备定位诊断、应用开发测试和合规验证。它不修改系统定位，不向其他应用注入坐标，不伪造第三方应用的打卡地点，也不绕过云闪付等平台的风控或到场校验。第三方应用可能采用独立的位置真实性检测，诊断结果不代表其必然接受该位置。

## 编译
1. 电脑安装 Android Studio（建议较新版本）及 Android SDK 35。
2. 解压项目，在 Android Studio 选择 `Open` 打开项目根目录（包含 settings.gradle）。
3. 等待 Gradle Sync；如提示安装 Android Gradle Plugin/SDK，按提示安装。
4. 连接 Android 手机，启用 USB 调试，点击 Run。
5. 首次启动时授予位置权限。

## 兼容性说明
- minSdk 26（Android 8.0）。
- 目标 SDK 35。
- 地址查询依赖设备厂商提供的 Geocoder 服务和网络状况。
- `Location.isMock()` / `isFromMockProvider()` 只能读取 Android 系统提供的标记，不代表完整反作弊检测。


## 手机端云构建（无需本地电脑）
项目已附带 GitHub Actions 工作流 `.github/workflows/build-apk.yml`。将项目上传到你自己的 GitHub 仓库并推送到 `main` 分支后，GitHub 会在云端构建 Debug APK。也可在仓库 Actions 页面手动运行 `Build Android APK`。构建成功后，在该次运行页面的 Artifacts 区域下载 `location-diagnostics-debug-apk`，解压得到 `app-debug.apk`。
注意：这一步需要你自己的 GitHub 账号和仓库；我无法替你登录或创建仓库。APK 是调试签名版本，仅供个人测试安装。

\n## 1.1 版本新增
- 本地保存定位测试记录（时间、坐标、精度、provider、Android mock 标记）。
- 通过系统分享面板导出文本记录。
- 提供微信、云闪付手动启动入口，便于在授权设备上进行人工兼容性观察。
- 不会自动读取目标应用内部数据，不会向其注入位置，也不会隐藏模拟位置标记或绕过安全机制。
