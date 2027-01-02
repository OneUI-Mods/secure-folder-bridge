# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · [Bahasa Indonesia](README.id.md) · Türkçe · [Español](README.es.md)

Kurulum için Android 17 (API 37) veya üzeri gerekir.

Samsung Galaxy cihazlardaki Güvenli Klasör (Secure Folder) paylaşılan dosyalarını, ana profil ve iş profilindeki dosya yöneticilerinde normal klasör olarak açan bir root uygulamasıdır. Dosyaları kopyalamadan dahili depolamadaki `SecureFolder` klasörünü özgün paylaşılan depolamaya bağlar.

## Arayüz ve ayarlar

Material 3 bileşenlerini kullanır ve cihazın açık/koyu temasını izler. Material 3 Dynamic Color destekleyen cihazlarda **Material You** anahtarı (varsayılan açık) renkleri duvar kağıdına uyarlar; kapalı veya desteklenmiyorsa standart mavi tema kullanılır.

Üst kart bağlantı durumunu ve okuma/yazma modunu gösterir; her profil kartından klasör yolu kopyalanabilir. Bağlıyken hedef, erişim modu ve kilit davranışı sabitlenir; hata ayrıntıları ayrı bir kartta gösterilir.

Sağ üst menüdeki **Açık kaynak lisansları**, uygulama ve açık kaynak kütüphanelerinin lisanslarını tam ekranda arayıp kopyalamanızı sağlar.

## Desteklenen diller

Uygulama arayüzü, standart 10 dile Almanca ve Fransızca eklenerek **12 dili** destekler:

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`) ve Français (`fr`).

Varsayılan olarak cihaz dili kullanılır. Yalnızca bu uygulamanın dilini değiştirmek için sağ üst menüden **Dil** seçeneğini veya Android **Ayarlar → Uygulamalar → Secure Folder Bridge → Dil** yolunu kullanabilirsiniz.

## Kullanım

1. Uygulamayı [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) veya [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) üzerinden yükleyin ve KernelSU'da root izni verin.
2. **Klasörü bağla** seçeneğini açın. Güvenli Klasör kilidinin açılması gerekiyorsa varsayılan olarak kilit açma ekranı açılmadan beklenir; bekleme bildirimine dokunun veya Güvenli Klasörü doğrudan açın, kilit açılır açılmaz bağlanır.
3. Samsung Dosyalarım veya başka bir dosya yöneticisinde dahili depolamadaki `SecureFolder` klasörünü açın.

Hızlı Ayarlar düzenleyicisinden **Klasör Köprüsü** kutucuğunu ekleyebilirsiniz. Tek dokunuşla bağlanır; bağlı, bağlanıyor veya kilit açma bekleniyorken tekrar dokunulduğunda durdurulur. Otomatik ve kutucuk bağlantılarında bekleme bildirimi almak için **Bildirimlere izin ver** düğmesine dokunun.

## Kilit davranışı ve otomatik bağlantı

**Varsayılan olarak ekran kapandıktan veya telefon/Güvenli Klasör yeniden kilitlendikten sonra bile paylaşılan depolama erişimi olan uygulamalar özgün dosyalara erişmeye devam edebilir.** Paylaşımı durdurmak için bağlantıyı kapatın.

- **Hızlı bağlantı (varsayılan açık)**: Yeniden başlatma sonrası Güvenli Klasör bir kez açıldığında, depolama şifresi çözülü kaldığı sürece tekrar kilitlense bile kilit açmadan anında bağlanır. Kapatıldığında Güvenli Klasör kilitlenince bağlantı kesilir.
- **Ekran kapalıyken bağlı kal (varsayılan açık)**: Ekran kapandığında veya cihaz kilitlendiğinde bağlantıyı korur ve bekleme pil tüketimini azaltmak için arka plan yoklama sıklığını düşürür. Sıkı davranış için bu seçenekle birlikte Hızlı bağlantıyı kapatın.
- **Bağlanmadan önce onayla (varsayılan kapalı)**: Uygulamadan bağlanırken onay ekranı gösterir (kutucuk her zaman tek dokunuşla bağlanır).
- **Kilit açma ekranını otomatik aç (varsayılan kapalı)**: Yalnızca uygulama veya kutucuktan başlatılan bağlantılarda gerektiğinde Güvenli Klasör kilit açma ekranını açar.
- **Başlangıçta bağlan (varsayılan açık)**: İlk kilit açmadan sonra bir kez bağlanmayı dener ve gerekirse bildirimle bekler.

## Hedefler ve dosya erişimi

**İş profilinde de göster** varsayılan olarak açıktır ve hem ana kullanıcı (0) hem iş kullanıcısı (10) dahili depolamasına aynı özgün dosyalara bağlı `SecureFolder` ekler. İş profili yoksa yalnızca ana taraf çalışır.

Varsayılan mod **okuma/yazma** olup değişiklikler doğrudan Güvenli Klasördeki özgün dosyalara yansır. Değişiklikleri önlemek için bağlanmadan önce **Salt okunur** seçeneğini açın.

## Desteklenen kapsam

- APK yalnızca `arm64-v8a` destekler; `minSdk` ve `targetSdk` 37'dir.
- Yayın derlemesi R8 kod/kaynak küçültme uygular ve yalnızca yukarıdaki 12 dili içerir.
- Root ve global mount namespace erişimine sahip KernelSU gerekir.
- Güvenli Klasörün kullanıcı 150 olarak çalıştığı Galaxy cihazlar içindir (Galaxy S26 Ultra / Android 17 üzerinde doğrulandı).
- Yalnızca fotoğraf, Download gibi paylaşılan depolama bağlanır; uygulama içi özel veriler hariçtir. Yollar: `/storage/emulated/0/SecureFolder` ve `/storage/emulated/10/SecureFolder`.
- Salt okunur mod Linux detached-mount API'lerini kullanır; eksikse sessizce okuma/yazmaya düşmeden hata ile durur.

Bağlıyken etkin profillerde paylaşılan depolama erişimi olan uygulamalar dosyaları görebilir. Bağlantıyı kesmek yalnızca yeni yol erişimini kapatır; açık dosyaları, küçük resimleri veya kopyaları silmez. Kimlik bilgileri, ekran kilidi, şifreleme, dosya sahipliği veya SELinux ilkesi değiştirilmez.

## Doğrulama ve lisans

Kaynak kodu, derleme talimatları ve doğrulama kapsamı için [geliştirici belgeleri](development.md) ile [derleme ortamı](build-environment.md) belgelerine bakın.

[MIT License](../LICENSE) altında dağıtılmaktadır. Bağımlılık ayrıntıları için [NOTICE](../NOTICE) dosyasına bakın.

## Geliştirmeye destek olun

Bu projeyi yararlı bulduysanız çalışmalarıma [GitHub Sponsors](https://github.com/sponsors/ryuya0124) üzerinden destek olabilirsiniz.

[![Geliştirmeye destek olun](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
