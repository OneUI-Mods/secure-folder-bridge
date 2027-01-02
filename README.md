# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

日本語 · [English](README.en.md) · [한국어](docs/README.ko.md) · [简体中文](docs/README.zh-CN.md) · [繁體中文](docs/README.zh-TW.md) · [Русский](docs/README.ru.md) · [Português (Brasil)](docs/README.pt-BR.md) · [Bahasa Indonesia](docs/README.id.md) · [Türkçe](docs/README.tr.md) · [Español](docs/README.es.md)

インストールには Android 17（API 37）以降が必要です。

GalaxyのSecure Folder内にあるファイルを、通常側と仕事用プロファイルのファイルマネージャーからフォルダとして開くrootアプリです。ファイルをコピーせず、内部ストレージの `SecureFolder` から元の共有ストレージへ接続します。

## 画面と設定

Material 3 のコンポーネントを使い、端末のライト・ダークテーマに合わせて表示します。Material 3 Dynamic Color 対応端末では、アプリ内の **Material You** スイッチ（初期設定はオン）で壁紙の色に合わせたテーマカラーを適用できます。オフにした場合や非対応端末では、標準のブルーテーマを使います。

画面上部で接続状態と読み書きモードを確認でき、通常側・仕事用それぞれのフォルダカードからパスをコピーできます。接続中は接続先や読み書きモード、ロック時の動作を固定し、エラーの詳細は別のカードに表示します。

右上のメニューから「オープンソースライセンス」を開くと、アプリ本体とオープンソースライブラリのライセンスをフルスクリーンの一覧でまとめて検索できます。項目を選ぶと、詳細画面でライセンス全文を確認し、クリップボードにコピーできます。

## 対応言語

アプリUIは、共通の10言語にドイツ語・フランス語を加えた **12言語** に対応しています。

- English (`en`) / 日本語 (`ja`) / 한국어 (`ko`) / 简体中文 (`zh-CN`) / 繁體中文 (`zh-TW`) / Русский (`ru`) / Português (Brasil) (`pt-BR`) / Bahasa Indonesia (`id`) / Türkçe (`tr`) / Español (`es`) / Deutsch (`de`) / Français (`fr`)

初期設定では端末の言語に従います。右上のメニュー **「言語」**、または Android の **システム設定 → アプリ → Secure Folder Bridge → 言語** から、アプリ単位で表示言語を変更できます。

## 使い方

1. [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) または [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) からアプリをインストールし、KernelSUでrootを許可します。
2. 「フォルダを接続」をオンにします。Secure Folder のロック解除が必要な場合、初期設定では解除画面を開かずに待機します。待機通知をタップするか、Secure Folder を直接開いてロックを解除すると接続します。
3. Samsungマイファイルなどで、内部ストレージの `SecureFolder` を開きます。

クイック設定の編集画面で **「フォルダ接続」** タイルを追加できます。タップで接続し、接続中・接続処理中・解除待ちにもう一度タップすると停止します。初期設定では解除待ちになってもパネルは閉じません。

自動接続やタイルからの接続でも解除待ちの通知を受け取るには、アプリ画面の「通知を許可」をタップしてください。切断に失敗した場合は共有が続いている可能性があります。画面のエラー詳細と接続先を確認してください。

## ロック時の動作と自動接続

**初期設定では、画面消灯後や本体・Secure Folder の再ロック後も、共有ストレージを読めるアプリから元ファイルにアクセスできます。** 共有を止めるには接続をオフにしてください。

- **クイック接続（初期設定はオン）**　再起動後に一度 Secure Folder を解除すると、ストレージが復号済みの間は再ロック中も解除なしで即接続できます。オフにすると Secure Folder のロック時に切断し、解除するまで接続しません。
- **画面消灯後も接続を維持（初期設定はオン）**　オフにすると画面消灯時や本体ロック時に切断します。オンのときはバックグラウンド監視のポーリング間隔を抑えて待機時の消費電力を低減します。従来の厳格な動作に戻すには、この設定と「クイック接続」を両方オフにします。
- **接続前に確認（初期設定はオフ）**　オンにするとアプリから接続する際に確認画面を表示します。タイルは常にワンタップで接続します。
- **解除画面を自動で開く（初期設定はオフ）**　オンにすると、アプリやクイック設定タイルから接続するときに、ロック解除が必要な場合だけ Secure Folder の解除画面を自動で開きます。
- **起動時に自動接続（初期設定はオン）**　本体の初回解除後に一度だけ接続を試み、必要なら通知を表示して解除を待ちます。解除画面は自動で開きません。待機は接続をオフにすると取り消せます。保存済みのオフ設定は維持します。

## 接続先と読み書き

「仕事用プロファイルにも表示」は初期設定でオンです。通常側（ユーザー0）と仕事用側（ユーザー10）のそれぞれの内部ストレージへ `SecureFolder` を表示します。どちらも同じSecure Folder内の元ファイルへ接続するため、編集内容は共通です。クイック接続は仕事用にも適用されます。仕事用のストレージが利用できなくなると、その側だけを切断し、利用可能になったら再接続します。仕事用が存在しない端末では通常側だけで動作し、仕事用の設定は無効になります。

各ユーザーの `SecureFolder` は複製ではなく、同じ元データへの入口です。検証端末の共有ストレージではシンボリックリンクを開けないため、普通のフォルダとして読み書きできる接続方式を使います。

初期設定は**読み書き可能**です。作成・編集・移動・削除はSecure Folder内の元ファイルへ直接反映されます。必要な場合だけ「読み取り専用」をオンにしてから接続してください。

## 対応範囲

- APK は `arm64-v8a` 専用です。`minSdk` と `targetSdk` はともに 37 です。
- リリース APK は、R8 によるコード圧縮とリソース縮小に加え、収録する言語リソースを上記の12ロケールに絞って軽量化しています。
- rootとグローバルmount namespaceを使えるKernelSUが必要です。
- 現在の対象は、Secure Folderがユーザー150として動くGalaxyです。
- 実機でのコマンド検証はGalaxy S26 Ultra / Android 17です。
- 接続元は写真・Downloadなどの共有ストレージです。各アプリの内部データは含みません。
- ファイルマネージャー側には、そのプロファイルの共有ストレージへアクセスする権限が必要です。接続先は通常側が `/storage/emulated/0/SecureFolder`、仕事用側が `/storage/emulated/10/SecureFolder` です。
- 読み取り専用にはLinuxのdetached mount APIを使います。必要なAPIがない場合は読み書き接続へ勝手に変更せず、失敗として停止します。

接続中は、有効にした各プロファイルで共有ストレージを読めるアプリから内容が見えます。接続解除は新しいパスアクセスを閉じる処理です。他アプリが既に開いたファイルや保存したサムネイル、コピーは消去しません。アプリは認証情報、画面ロック、暗号化、元ファイルの所有権やSELinuxポリシーを変更しません。

## 動作確認

実データを使わない一時フォルダで、通常側・仕事用側からの読み書き・作成・名前変更・削除と編集内容の共有、読み取り専用時の書き込み拒否、制御プロセス終了後の切断を確認しています。ファイルマネージャーのGUI操作と実際の消灯・ロック操作は別の確認項目です。

ソース・ビルド方法・検証範囲は[開発者向け文書](docs/development.md)と[ビルド環境](docs/build-environment.md)を参照してください。

## ライセンス

アプリ本体は[MITライセンス](LICENSE)で配布しています。Material Components・AndroidX・KotlinのApache 2.0ライセンスをアプリ内に同梱しています。依存ライブラリについては[NOTICE](NOTICE)を参照してください。署名鍵やパスワードはリポジトリと配布物へ含めません。

## 開発を応援する

このプロジェクトが役に立ったら、[GitHub Sponsors](https://github.com/sponsors/ryuya0124) で開発を応援していただけるとうれしいです。

[![開発を応援する](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
