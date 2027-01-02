# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · Bahasa Indonesia · [Türkçe](README.tr.md) · [Español](README.es.md)

Pemasangan memerlukan Android 17 (API 37) atau lebih baru.

Aplikasi root untuk perangkat Galaxy yang menampilkan berkas bersama di Secure Folder sebagai folder biasa di pengelola berkas profil utama dan profil kerja. Menghubungkan **Penyimpanan internal / SecureFolder** ke penyimpanan bersama asli tanpa menyalin berkas.

## Antarmuka dan setelan

Menggunakan komponen Material 3 dan mengikuti tema terang/gelap perangkat. Pada perangkat yang mendukung Material 3 Dynamic Color, sakelar **Material You** (aktif secara default) menyesuaikan warna dengan wallpaper; jika dimatikan atau tidak didukung, digunakan tema biru standar.

Kartu teratas menampilkan status koneksi dan mode baca/tulis, serta tombol salin jalur untuk tiap profil. Selama terhubung, tujuan, mode akses, dan aturan kunci dikunci; rincian galat ditampilkan di kartu terpisah.

Pilih **Lisensi sumber terbuka** dari menu kanan atas untuk mencari, membaca, dan menyalin teks lengkap lisensi aplikasi serta pustaka pihak ketiga.

## Bahasa yang didukung

Antarmuka aplikasi mendukung **12 bahasa** (10 bahasa standar ditambah Jerman dan Prancis):

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`), dan Français (`fr`).

Secara default mengikuti bahasa perangkat. Pilih **Bahasa** dari menu kanan atas — atau buka **Setelan → Aplikasi → Secure Folder Bridge → Bahasa** — untuk mengubah bahasa khusus aplikasi ini.

## Cara menggunakan

1. Pasang aplikasi dari [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) atau [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) dan berikan akses root di KernelSU.
2. Aktifkan **Hubungkan folder**. Jika Secure Folder perlu dibuka kuncinya, secara default jembatan menunggu tanpa membuka layar buka kunci; ketuk notifikasi menunggu atau buka Secure Folder langsung untuk langsung terhubung.
3. Buka **Penyimpanan internal / SecureFolder** di Samsung File Saya atau pengelola berkas lain.

Tambahkan ubin **Jembatan Folder** di Pengaturan Cepat untuk menghubungkan atau memutus/membatalkan dengan satu ketukan. Ketuk **Izinkan notifikasi** agar menerima pengingat buka kunci saat koneksi otomatis atau lewat ubin.

## Perilaku kunci dan koneksi otomatis

**Secara default, aplikasi dengan akses penyimpanan bersama tetap dapat membuka berkas asli setelah layar mati atau ponsel/Secure Folder terkunci kembali.** Putuskan koneksi untuk menghentikan berbagi.

- **Koneksi cepat (aktif default)**: setelah Secure Folder dibuka sekali pasca-restart, koneksi dapat langsung dilakukan tanpa membuka kunci lagi selama penyimpanannya tetap terdekripsi. Matikan untuk memutus saat Secure Folder terkunci.
- **Tetap terhubung saat layar mati (aktif default)**: menjaga koneksi saat layar mati atau terkunci sambil menurunkan frekuensi polling latar untuk menghemat daya siaga. Matikan opsi ini dan Koneksi cepat untuk perilaku ketat sebelumnya.
- **Konfirmasi sebelum menghubungkan (nonaktif default)**: menampilkan dialog konfirmasi saat menghubungkan dari aplikasi (ubin selalu satu ketukan).
- **Buka layar buka kunci otomatis (nonaktif default)**: hanya membuka layar buka kunci Secure Folder bila diperlukan saat memulai dari aplikasi atau ubin.
- **Hubungkan setelah mulai (aktif default)**: mencoba terhubung sekali setelah buka kunci pertama dan menunggu lewat notifikasi bila perlu.

## Tujuan dan akses berkas

**Tampilkan di profil kerja** aktif secara default dan menambahkan `SecureFolder` di penyimpanan internal pengguna utama (0) serta pengguna kerja (10), keduanya terhubung ke berkas asli yang sama. Tanpa profil kerja, hanya sisi utama yang berjalan.

Mode default adalah **baca/tulis** sehingga perubahan langsung berlaku pada berkas asli di Secure Folder. Aktifkan **Hanya baca** sebelum menghubungkan jika ingin mencegah perubahan.

## Cakupan dukungan

- APK khusus `arm64-v8a`; `minSdk` dan `targetSdk` keduanya 37.
- Build rilis memakai R8 untuk penyusutan kode/sumber daya dan hanya menyertakan 12 bahasa di atas.
- Memerlukan KernelSU dengan root dan akses ke global mount namespace.
- Menargetkan Galaxy dengan Secure Folder pada user 150 (diuji di Galaxy S26 Ultra / Android 17).
- Hanya menghubungkan penyimpanan bersama (foto, Download, dll.), tidak termasuk data internal privat aplikasi. Jalur: `/storage/emulated/0/SecureFolder` dan `/storage/emulated/10/SecureFolder`.
- Mode hanya baca memakai API detached-mount Linux; jika API tidak tersedia, koneksi gagal secara eksplisit tanpa diam-diam beralih ke baca/tulis.

Saat terhubung, aplikasi dengan akses penyimpanan bersama di profil aktif dapat melihat berkas ini. Pemutusan hanya menutup akses jalur baru tanpa menghapus berkas terbuka, thumbnail, atau salinan lain. Aplikasi tidak mengubah kredensial, kunci layar, enkripsi, kepemilikan berkas asli, maupun kebijakan SELinux.

## Verifikasi dan lisensi

Lihat [dokumentasi pengembang](development.md) dan [lingkungan build](build-environment.md) untuk detail sumber, build, dan cakupan pengujian.

Didistribusikan di bawah [MIT License](../LICENSE). Lihat [NOTICE](../NOTICE) untuk detail pustaka dependensi.

## Dukung pengembangan

Jika proyek ini bermanfaat bagi Anda, Anda bisa mendukung pengembangannya melalui [GitHub Sponsors](https://github.com/sponsors/ryuya0124).

[![Dukung pengembangan](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
