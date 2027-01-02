# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · [简体中文](README.zh-CN.md) · 繁體中文 · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · [Bahasa Indonesia](README.id.md) · [Türkçe](README.tr.md) · [Español](README.es.md)

安裝本應用程式需要 Android 17（API 37）以上版本。

專為已取得 root 權限的 Galaxy 裝置設計，可在一般空間與工作設定檔的檔案管理器中，將「安全資料夾（Secure Folder）」內的共享檔案直接當作普通資料夾開啟與讀寫。不會複製檔案，而是將內部儲存空間的 `SecureFolder` 連接至原始共享儲存空間。

## 介面與設定

採用 Material 3 元件並跟隨系統淺色／深色主題。在支援 Material 3 Dynamic Color 的裝置上，應用程式內的 **Material You** 開關預設開啟並依桌布套用主題色；關閉或不支援時使用標準藍色主題。

上方卡片顯示連線狀態與讀寫模式，可從一般／工作設定檔卡片複製路徑。連線期間會鎖定目標、讀寫模式與鎖定行為，錯誤詳情顯示於獨立卡片中。

從右上角選單開啟 **開放原始碼授權**，即可於全螢幕清單搜尋、檢視並複製本應用程式與相依函式庫的完整授權條款。

## 支援語言

應用程式介面支援 **12 種語言**（通用 10 種語言加上德文與法文）：

- English (`en`)、日本語 (`ja`)、한국어 (`ko`)、简体中文 (`zh-CN`)、繁體中文 (`zh-TW`)、Русский (`ru`)、Português (Brasil) (`pt-BR`)、Bahasa Indonesia (`id`)、Türkçe (`tr`)、Español (`es`)、Deutsch (`de`)、Français (`fr`)

預設跟隨系統語言。可透過右上角選單的 **語言**，或在 Android **設定 → 應用程式 → Secure Folder Bridge → 語言** 單獨變更本應用程式的語言。

## 使用方式

1. 從 [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) 或 [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) 安裝應用程式，並在 KernelSU 授予 root 權限。
2. 開啟 **連接資料夾**。若安全資料夾需要解鎖，預設不會自動開啟解鎖畫面而是等待；點選等待通知或直接開啟安全資料夾解鎖後即自動連接。
3. 在三星「我的檔案」或其他檔案管理器中開啟內部儲存空間的 `SecureFolder`。

可在快速設定編輯畫面新增 **資料夾連線** 磚塊：點一下即可連線，於已連線、連線中或等待解鎖時再點一下即可中斷或取消。若希望在自動連線或磚塊連線時接收解鎖提醒，請點選應用程式內的 **允許通知**。

## 鎖定行為與自動連線

**預設設定下，螢幕關閉或手機／安全資料夾重新鎖定後，具有共享儲存讀取權限的應用程式仍可存取原始檔案。** 如要停止共享，請手動關閉連線。

- **快速連線（預設開啟）**：重開機後只要解鎖過一次安全資料夾，在儲存空間仍處於解密狀態期間即使重新鎖定也能直接連線；關閉後會在安全資料夾鎖定時自動中斷。
- **關閉螢幕後維持連線（預設開啟）**：螢幕關閉或手機鎖定時維持共享，並降低背景輪詢頻率以減少待機耗電；關閉後則立即中斷。同時關閉此項與「快速連線」可恢復先前的嚴格模式。
- **連線前確認（預設關閉）**：於應用程式內連線時顯示確認畫面（快速設定磚塊一律單擊連線）。
- **自動開啟解鎖畫面（預設關閉）**：僅在使用應用程式或快速設定磚塊連線且需要解鎖時，自動開啟安全資料夾解鎖畫面。
- **開機後自動連線（預設開啟）**：開機首次解鎖後嘗試連線一次，必要時以通知等待解鎖而不自動開啟解鎖畫面。

## 目標路徑與讀寫模式

**也在工作設定檔顯示** 預設開啟，會同時在主使用者（0）與工作設定檔（10）的內部儲存空間建立 `SecureFolder`，兩者指向同一份原始檔案並共享變更。無工作設定檔時僅主空間運作。

預設為 **可讀寫**，建立、編輯、移動與刪除皆直接套用於安全資料夾原檔；僅需唯讀時請於連線前開啟 **唯讀**。

## 支援範圍

- 僅提供 `arm64-v8a` APK，`minSdk` 與 `targetSdk` 皆為 37。
- 正式版採用 R8 程式碼與資源縮減，並僅收錄上述 12 種語言資源以縮減體積。
- 需要支援 root 與全域 mount namespace 的 KernelSU。
- 目前支援安全資料夾以使用者 150 執行的 Galaxy，已在 Galaxy S26 Ultra / Android 17 完成指令層級實機驗證。
- 僅連接相片、Download 等共享儲存空間，不含應用程式私有資料；路徑分別為 `/storage/emulated/0/SecureFolder` 與 `/storage/emulated/10/SecureFolder`。
- 唯讀模式使用 Linux detached mount API，缺少所需 API 時會直接失敗停止，不會擅自改以可讀寫連線。

連線期間，啟用設定檔內擁有共享儲存讀取權限的應用程式均可見內容；中斷連線僅封鎖新路徑存取，不清除已開啟檔案、縮圖或複本。本程式不修改憑證、螢幕鎖定、加密、原檔擁有者或 SELinux 原則。

## 驗證與授權

原始碼、建置方式與驗證範圍請參閱 [開發者文件](development.md) 與 [建置環境](build-environment.md)。

本應用程式以 [MIT License](../LICENSE) 釋出，相依函式庫說明請參閱 [NOTICE](../NOTICE)。

## 支持開發

如果這個專案對你有幫助，歡迎透過 [GitHub Sponsors](https://github.com/sponsors/ryuya0124) 支持我的開發工作。

[![支持開發](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
