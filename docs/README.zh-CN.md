# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · 简体中文 · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · [Bahasa Indonesia](README.id.md) · [Türkçe](README.tr.md) · [Español](README.es.md)

安装本应用需要 Android 17（API 37）及以上系统。

一款面向已获取 root 权限的 Galaxy 设备的应用，可在常规空间和工作资料的文件管理器中将“安全文件夹（Secure Folder）”的共享文件作为普通文件夹直接打开和读写。文件不会被复制，而是将内部存储中的 `SecureFolder` 直接连接到原始共享存储。

## 界面与设置

应用采用 Material 3 组件并跟随系统浅色/深色主题。在支持 Material 3 Dynamic Color 的设备上，应用内的 **Material You** 开关默认开启并随壁纸配色；关闭或不支持时使用标准蓝色主题。

顶部卡片展示连接状态与读写模式，常规/工作资料卡片支持一键复制路径。连接期间目标、读写模式和锁定策略保持锁定，错误详情显示于独立卡片中。

通过右上角菜单的 **开源许可证** 可在全屏列表中搜索、查看并复制本应用与第三方库的完整许可证文本。

## 支持语言

应用界面支持 **12 种语言**（通用 10 种语言外加德语与法语）：

- English (`en`)、日本語 (`ja`)、한국어 (`ko`)、简体中文 (`zh-CN`)、繁體中文 (`zh-TW`)、Русский (`ru`)、Português (Brasil) (`pt-BR`)、Bahasa Indonesia (`id`)、Türkçe (`tr`)、Español (`es`)、Deutsch (`de`)、Français (`fr`)

默认跟随系统语言。你可通过右上角菜单中的 **语言**，或在 Android **设置 → 应用 → Secure Folder Bridge → 语言** 中为本应用单独指定语言。

## 使用方法

1. 通过 [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) 或 [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) 安装应用，并在 KernelSU 中授予 root 权限。
2. 打开 **连接文件夹**。当安全文件夹需要解锁时，默认不会主动弹出解锁界面而是保持等待；点击等待通知或直接打开安全文件夹解锁后即自动连接。
3. 在三星“我的文件”或其他文件管理器中打开内部存储中的 `SecureFolder`。

可在快捷设置面板编辑器中添加 **文件夹连接** 磁贴：点按即连接，在已连接、连接中或等待解锁时再次点按即断开或取消。若需在自动连接或磁贴连接时收到解锁提醒，请点击应用内的 **允许通知**。

## 锁定行为与自动连接

**默认设置下，息屏或手机/安全文件夹重新锁定后，具备共享存储访问权限的应用仍可访问原始文件。** 如需停止共享，请手动关闭连接。

- **快速连接（默认开启）**：重启后只要解锁过一次安全文件夹，在存储保持解密状态期间即使再次锁定也可无需解锁立即连接；关闭后会在安全文件夹锁定时自动断开。
- **息屏后保持连接（默认开启）**：息屏或锁屏时保持共享，并降低后台轮询频率以节省待机功耗；关闭则在息屏或锁屏时立即断开。同时关闭此项与“快速连接”可恢复严格的传统行为。
- **连接前确认（默认关闭）**：在应用内连接时弹出确认框（快捷磁贴始终一键连接）。
- **自动打开解锁界面（默认关闭）**：仅在通过应用或快捷磁贴连接且需要解锁时自动打开安全文件夹解锁界面。
- **启动后自动连接（默认开启）**：开机首次解锁后尝试连接一次，必要时发送通知等待解锁，不自动弹出解锁界面。

## 目标位置与读写权限

**同时在工作资料中显示** 默认开启，会同时在主用户（0）和工作资料（10）的内部存储中映射 `SecureFolder`，两者指向同一份原始文件并共享修改。无工作资料时仅主空间生效。

默认为 **读写模式**，创建、编辑、移动与删除会直接作用于安全文件夹原文件；如需防止修改，请在连接前开启 **只读模式**。

## 适用范围

- 仅提供 `arm64-v8a` APK，`minSdk` 与 `targetSdk` 均为 37。
- 正式版启用 R8 代码与资源缩减，并仅打包上述 12 种语言资源以减小体积。
- 需要支持 root 与全局 mount namespace 的 KernelSU。
- 当前适用于安全文件夹以用户 150 运行的 Galaxy 设备，已在 Galaxy S26 Ultra / Android 17 上完成命令级实机验证。
- 仅连接照片、Download 等共享存储，不包含应用私有数据；路径分别为 `/storage/emulated/0/SecureFolder` 与 `/storage/emulated/10/SecureFolder`。
- 只读模式使用 Linux detached mount API，缺少所需 API 时会直接报错停止而不会擅自回退为读写模式。

连接期间，已启用配置文件中拥有共享存储读取权限的应用可见这些文件；断开连接仅阻止新的路径访问，不会清除已打开句柄、缩略图或副本。本应用不修改凭据、锁屏、加密、原始文件属主或 SELinux 策略。

## 验证与许可证

源码、构建方式与验证范围请参阅 [开发者文档](development.md) 与 [构建环境](build-environment.md)。

本应用基于 [MIT License](../LICENSE) 发布，依赖库声明见 [NOTICE](../NOTICE)。

## 支持开发

如果这个项目对你有帮助，欢迎通过 [GitHub Sponsors](https://github.com/sponsors/ryuya0124) 支持我的开发工作。

[![支持开发](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
