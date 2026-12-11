# İşDevTakip

İşe gittiğim günleri takip etmek için yazdığım, kişisel kullanımlı bir Android uygulaması.

Takvimde her gün için "İşe gittim mi?" işaretlenir. Uygulama aylık ve yıllık özet çıkarır, resmi tatilleri hesaba katar, istenirse personel devam çizelgesini PDF ya da Excel olarak hazırlar.

## Özellikler

- Takvim üzerinden günlük işaretleme ve not ekleme
- Aylık ve yıllık özet, çalışma günleri ve resmi tatiller
- Birden fazla iş yeri tanımlama
- Personel devam çizelgesi: PDF (kaydet / yazdır) ve Excel olarak dışa aktarma
- Günlük hatırlatma bildirimi (saat seçilebilir)
- Dosyaya yedekleme ve yedekten geri yükleme
- Açık / koyu tema

## Gizlilik

- Tüm kayıtlar yalnızca telefonda saklanır.
- Uygulamanın **internet izni yoktur**; hiçbir veri dışarı gönderilmez.
- İstenen izinler yalnızca bildirim (hatırlatma için) ve telefon açılışında hatırlatmayı yeniden kurmak içindir.

## Kurulum

En son APK dosyası [Releases](https://github.com/mustafacarx/IsDevTakip/releases/latest) sayfasındadır.

1. `app-release.apk` dosyasını telefona indir.
2. Dosyaya dokun ve kur. "Bilinmeyen kaynaklar" ya da Play Protect uyarısı çıkarsa izin ver.
3. İlk açılışta **Ayarlar** sekmesinden bilgilerini ve iş yerini gir.

Telefon değiştirmeden önce **Ayarlar → Yedekleme → Yedeği dosyaya kaydet** ile yedek al, yeni telefonda **Dosyadan geri yükle** ile geri getir.

## Teknik

- Android 8.0 (API 26) ve üzeri
- Java + WebView: arayüz `app/src/main/assets/index.html` içinde, Android tarafı (dosya, bildirim, yazdırma) `app/src/main/java/com/isdevam/takip/` altında
- Harici kütüphane yok (yalnızca `androidx.core`)
- Android Studio ile derlenir

## Not

Bu uygulama Claude (yapay zekâ) desteğiyle geliştirildi; ihtiyaçları, tasarımı ve testleri bana ait.
