# 拾题 Shiti 1.9

安卓离线悬浮搜题工具。轻点悬浮点，应用会在本机识别题干和选项，从内置的 205 道《软件过程与项目管理》习题中检索答案。支持多选、选项乱序、手动框选、相册导入和题库编辑。

## 使用

支持 Android 10 及以上的 arm64-v8a 设备。开启悬浮搜题时需要悬浮窗和屏幕共享权限。让题干和全部选项出现在屏幕上，再点白色圆点。长按圆点停止共享。

默认按需截图。勾选“保持截图连接”后，在首次搜题到停止共享之间会持续接收并丢弃空闲帧。应用未申请联网权限。识别可能出错，请核对题干中的否定词、数字和选项文字。

## 在 Windows 上构建

准备 JDK 21、Android SDK Platform 35 和 Build Tools 35，并将 JDK 工具加入 PATH。仓库包含 OCR 模型、字典和 ONNX Runtime Android 运行库，来源与许可见 assets 目录。使用单独保管的签名文件，签名密码通过当前 PowerShell 会话的 LAN_PASS 环境变量提供。

```powershell
$sdk = $env:ANDROID_HOME
$key = Read-Host '签名文件的绝对路径'
$env:LAN_PASS = [System.Net.NetworkCredential]::new('', (Read-Host '签名密码' -AsSecureString)).Password
try {
  ./build.ps1 "$sdk/build-tools/35.0.0" "$sdk/platforms/android-35" $key "$PWD/Shiti.apk"
} finally {
  Remove-Item Env:LAN_PASS
}
```

覆盖安装需使用与原版一致的签名。仓库不含原始签名文件。题库位于 Seed.java，应用启动时会保留本地编辑并执行相应版本迁移。

## 本地回归测试

在仓库根目录用 PowerShell 运行以下命令。测试覆盖换行、乱序、错字和题干关键词冲突。部分其他测试依赖本地历史 OCR 文本或旧版题库，未随仓库分发。

```powershell
javac -encoding UTF-8 -d . Bank.java Seed.java Choices.java Auto.java Lines.java AutoTest.java ShuffleTest.java VariantTest.java
foreach ($test in 'AutoTest','ShuffleTest','VariantTest') {
  java "cn.potatofish.shiti.$test"
}
```

上述测试不能验证真机的屏幕共享权限、画面刷新和运行性能。
