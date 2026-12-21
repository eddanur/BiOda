# BiOda

BiOda, ortak yaşam alışkanlıklarına göre oda arkadaşı eşleştirmeyi ve ev içi ortak gider takibini kolaylaştırmak için Kotlin ile geliştirilmiş bir Android prototip uygulamasıdır.

## Ekranlar ve Özellikler

* **Hesap ve Mahremiyet (`MainActivity`):** Anonim profil ayarları ve başlangıç tercihleri.
* **Yaşam Profili (`ProfileActivity`):** İki adımlı yaşam alışkanlığı formu (temizlik, uyku düzeni, gürültü toleransı, misafir politikası, sigara, alkol, yemek alışkanlığı ve kişisel bakım).
* **Önerilen Profiller (`DiscoverActivity`):** Kart görünümünde profil keşfi, beğenme/geçme, detay inceleme, engelleme/şikâyet ve canlı sayaçlı bağlantılar geçişi.
* **Arama ve Filtreleme (`SearchActivity`):** Minimum uyum puanına göre profil listesini daraltma.
* **Beğenilenler ve Engellenenler (`ConnectionsActivity`):** Beğenilen profilleri tekrar inceleme, hazır mesaj seçenekli prototip tanışma isteği gönderme ve engellenen profillerin engelini kaldırma.
* **Ev Panosu (`ExpensesActivity`):** Evdeki kişi sayısına göre ortak gider toplamı, kişi başı düşen pay hesabı ve nazik hatırlatma seçeneği.

## Kullanılan Teknolojiler

* **Dil:** Kotlin
* **Arayüz:** Android XML Layouts ve Material Components (`MaterialCardView`, `MaterialButton`)
* **Eşleştirme Mantığı:** `MatchingEngine.kt` ile ağırlıklı uyum puanı hesaplama ve sıralama
* **Yerel Veri Saklama:** `SharedPreferences` (sunucu/veritabanı gerektirmeyen prototip yapı)

## Kurulum

1. Depoyu bilgisayarına indir:
   ```bash
   git clone [https://github.com/eddanur/BiOda.git](https://github.com/eddanur/BiOda.git)
   ```
2. Klasörü Android Studio ile açıp Gradle eşitlemesinin bitmesini bekle.
3. Bir Android emülatörde veya USB Hata Ayıklama açık bir Android telefonda **Run** ile çalıştır.