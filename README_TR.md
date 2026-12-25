# İlaç Hatırlatıcı – Android kaynak projesi

Bu klasör, Android Studio / Gradle ile derlenebilen başlangıç sürümüdür.

## İçerik
- İlaç adı, miktarı, saat ve her gün / haftanın günleri seçimi
- Telefonda kalıcı kayıt (SharedPreferences)
- Günlük listede "Aldım" işaretleme
- Ardışık tamamlanan gün sayacı
- Saatinde bildirim ve 15 dakika sonra ikinci hatırlatma
- Telefon yeniden başlatılınca hatırlatmaların yeniden kurulması
- Reklamsız, internet izni istemeyen temel uygulama

## APK oluşturma (GitHub Actions ile)
1. Bu ZIP'i açın.
2. İçeriği yeni bir GitHub deposuna yükleyin.
3. GitHub deposunda Actions sekmesine girin.
4. "Android APK build" iş akışının tamamlanmasını bekleyin.
5. Tamamlanan çalışmanın Artifacts bölümünden `IlacHatirlatici-debug-apk` dosyasını indirin.
6. ZIP içindeki `app-debug.apk` dosyasını Android telefona gönderip kurun.

## Android izinleri
- Android 13 ve üstünde bildirim izni istenir.
- Android 12 ve üstünde tam zamanlı alarm izni sistem ayarlarından ayrıca gerekebilir. Bu ilk sürüm, izin yoksa Android'in daha esnek zamanlayıcısını kullanır; bildirim dakikası kesin olmayabilir.
- Üretici pil tasarrufu ayarları bildirimleri geciktirebilir.

## Bilinen sınırlar – ilk sürüm
- Bir kayıt bir ilaç + tek saat şeklindedir. Aynı ilacın farklı saatleri için ayrı kayıt eklenebilir.
- Geçmiş ekranı ve ilaç düzenleme henüz eklenmedi.
- Seri sayacı, bugünden geriye doğru tüm planlı dozları alınmış ardışık günleri sayar.
- Bu uygulama tıbbi doz önermez; yalnızca kullanıcının girdiği programı hatırlatır.
- Bildirimlerin her cihazda ve her pil ayarında kesin zamanında geleceği garanti edilemez.

## Teknik
- Java / Android SDK
- Minimum Android 6.0 (API 23)
- Hedef Android 15 (API 35)
- Paket adı: `com.ornek.ilachatirlatici`
