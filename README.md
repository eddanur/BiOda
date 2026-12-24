# BiOda

BiOda, ortak yaşam alışkanlıklarına göre oda arkadaşı eşleştirmeyi, ev içi ortak gider takibini ve yönetici onaylı ev arkadaşı yorumlarını kolaylaştırmak için Kotlin ile geliştirilmiş bir Android prototip uygulamasıdır.

## Ekranlar ve Özellikler

- **Giriş ve Kayıt (`AuthActivity`):** Uygulama açılışında **Giriş Yap** ve **Kayıt Ol** seçenekleri sunulur. Açık oturum varsa kullanıcı kaldığı yerden devam edebilir veya çıkış yapabilir. Şifreler ve yönetici PIN'i rastgele tuz (`salt`) ve **SHA-256** özetiyle cihazda saklanır.
- **Detaylı Profil ve Fotoğraf (`ProfileDetailsActivity`):** Ad soyad, ayrı `@kullanici_adi`, eğitim durumu, yaş, cinsiyet, aylık ortak gider bütçesi, isteğe bağlı meslek/hobiler ve galeriden profil fotoğrafı ekleme. Seçilen görsel en fazla **512 px** boyutuna küçültülerek `filesDir/profile_photos` klasörüne kaydedilir ve Android 7.0+ cihazlarda EXIF yönü düzeltilir.
- **Hesap ve Mahremiyet (`MainActivity`):** Anonim profil ayarları, kullanıcı adı görünürlüğü ve başlangıç gizlilik tercihleri (`1 / 5`).
- **Yaşam Profili ve Ayarlar (`ProfileActivity`):** İki adımlı yaşam alışkanlığı formu (`2 / 5`: temizlik, uyku düzeni, gürültü toleransı, misafir politikası, sigara, alkol, yemek alışkanlığı ve kişisel bakım). Ayrıca **Hesap ve Ayarlar** kartından profil güncelleme, kendi yorumlarını görme, yönetici onay paneline geçiş ve çıkış yapma.
- **Önerilen Profiller (`DiscoverActivity`):** Kart görünümünde sağa/sola kaydırarak beğenme/geçme, **Geri Al** desteği, 8 kriterlik ağırlıklı uyum puanı kırılımı (Temizlik %20, Gürültü %20, Uyku düzeni %15, Misafir %15, Sigara %15, Alkol %5, Yemek %5, Kişisel bakım %5), onaylı yıldız puanı rozeti, **Yorumlar ve puanla** butonu, engelleme/şikâyet ve canlı sayaçlı bağlantılar geçişi (`3 / 5`).
- **Yıldız Puanı ve Yorumlar (`ReviewsActivity`):** Profil özeti, ortalama yıldız puanı ve yalnızca yönetici tarafından onaylanmış yorumların listesi. Kullanıcılar *"Bu kişiyle daha önce birlikte evde kaldım"* onayını işaretleyerek 1–5 yıldız ve yorum gönderebilir.
- **Yönetici Yorum Onay Paneli (`AdminReviewsActivity`):** PIN korumalı (`Bekleyen`, `Onaylı`, `Ret` sekmeleri) moderasyon ekranı. Gönderilen yorumlar onaylanmadan profillerde görünmez; yönetici yorumları onaylayabilir, reddedebilir, yayından kaldırabilir, silebilir ve PIN değiştirebilir.
- **Arama ve Filtreleme (`SearchActivity`):** Şehir seçici, yakındakiler/konum izni desteği ve minimum uyum puanına göre profil listesini daraltma.
- **Beğenilenler ve Engellenenler (`ConnectionsActivity`):** Beğenilen profilleri tekrar inceleme, hazır mesaj seçenekli prototip tanışma isteği gönderme ve engellenen profillerin engelini kaldırma.
- **Ev Panosu (`ExpensesActivity`):** Evdeki kişi sayısına göre ortak gider toplamı, kişi başı düşen pay hesabı, nazik hatırlatma seçeneği, iki taraflı onay, ay seçici, ödeyen/ödendi takibi, ek gider ve aylık geçmiş.

## Proje Yapısı

Paket: `com.edanur.bioda`

| Dosya | Görev |
| --- | --- |
| `AuthActivity.kt` | Uygulama açılışı, giriş yapma ve kayıt olma akışı |
| `ProfileDetailsActivity.kt` | Detaylı kişisel profil oluşturma/güncelleme ve fotoğraf seçimi |
| `MainActivity.kt` | Güvenli başlangıç ve gizlilik tercihleri (`1 / 5`) |
| `ProfileActivity.kt` | İki adımlı yaşam tercihleri (`2 / 5`) ve Hesap / Ayarlar kartı |
| `DiscoverActivity.kt` | Kaydırmalı kart keşfi, uyum kırılımı ve yorum geçişi (`3 / 5`) |
| `ReviewsActivity.kt` | Profil özeti, onaylı yorumlar ve yorum gönderme formu |
| `AdminReviewsActivity.kt` | PIN korumalı yönetici yorum onay paneli |
| `SearchActivity.kt` | Arama, şehir seçici ve minimum uyum filtresi |
| `ConnectionsActivity.kt` | Beğenilen ve engellenen profiller |
| `ExpensesActivity.kt` | Ortak gider hesabı ve ev panosu |
| `AccountStore.kt` | Yerel hesap, oturum, yorum ve yönetici PIN yönetimi |
| `MatchingEngine.kt` | Örnek profil verileri ve ağırlıklı uyum hesaplaması |
| `CityData.kt` / `LocationHelper.kt` | Şehir listesi ve konum yardımcıları |

## Kullanılan Teknolojiler

- **Dil:** Kotlin
- **Arayüz:** Android XML Layouts, Material Components (`MaterialCardView`, `MaterialButton`), Karanlık Mod (`values-night/colors.xml` ve `DayNight` tema desteği)
- **Eşleştirme Mantığı:** `MatchingEngine.kt` ile ağırlıklı uyum puanı hesaplama ve sıralama
- **Görsel Seçimi ve İşleme:** `ActivityResultContracts.GetContent()` ve `ExifInterface` (512 px boyutlandırma, uygulama içi depolama)
- **Yerel Veri Saklama ve Güvenlik:** `SharedPreferences`, `org.json` (`JSONArray` / `JSONObject`) ve rastgele `salt` + `SHA-256` özetleme (`AccountStore.kt`)

## Kurulum

1. Depoyu bilgisayarına indir:
   ```bash
git clone [https://github.com/eddanur/BiOda.git](https://github.com/eddanur/BiOda.git)
2. Klasörü Android Studio ile açıp Gradle eşitlemesinin bitmesini bekle.
3. Bir Android emülatörde veya USB Hata Ayıklama açık bir Android telefonda **Run (`▷`)** ile çalıştır.

## APK Oluşturma

1. Android Studio üst menüsünden **`Build → Generate App Bundles or APKs → Generate APKs`** yolunu izle (eski sürümlerde **`Build → Build Bundle(s) / APK(s) → Build APK(s)`**).
2. Derleme tamamlanınca sağ alttaki bildirimde **`Locate`** bağlantısına tıkla.
3. Üretilen kurulum dosyası: `app/build/outputs/apk/debug/app-debug.apk`.

## Prototip Notu ve Sınırlar

- Bu sürüm sunucusuz, **tek cihazda çalışan yerel bir prototiptir**; hesaplar, fotoğraflar ve yorumlar cihaz içindeki `SharedPreferences` ve uygulama hafızasında saklanır.
- Keşif ekranındaki (`DiscoverActivity`) kartlar şu an `MatchingEngine.sampleProfiles` örnek verilerini kullanır.
- Çok kullanıcılı canlı kullanım için kimlik doğrulama, fotoğraf depolama ve yorum onayının bir sunucuya (ör. Firebase) taşınması gerekir.