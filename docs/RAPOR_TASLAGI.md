# Fidanlık – TBL223 Mobil Uygulama Geliştirme Proje Raporu (Taslak)

> **Not:** Bu taslak dersin 4–6 sayfalık Word/PDF rapor şablonuna doğrudan kopyalanacak şekilde hazırlanmıştır. Teslim öncesi kendi **Ad-Soyad / Öğrenci No**, **ekran görüntüleri**, **GitHub depo linki** ve **herkese açık Drive/OneDrive linkini** ekleyip `ogrencino.pdf` olarak dışa aktarın.

---

## 1. Özet
Fidanlık, bitki ve fidan satışı gerçekleştiren rol tabanlı bir Android e-ticaret mobil uygulamasıdır. Kotlin programlama dili, Jetpack Compose bildirimsel arayüz kütüphanesi ve MVVM (Model-View-ViewModel) mimarisi kullanılarak geliştirilmiştir. Kimlik doğrulama ve gerçek zamanlı veri depolama için Firebase Authentication ve Cloud Firestore; ürün görsellerinin buluta yüklenmesi için Cloudinary; dış servis entegrasyonu için ise Open-Meteo (hava durumu ve bitki bakım önerileri) ile Frankfurter (güncel döviz karşılıkları) REST API'leri kullanılmıştır. Müşteri (`user`) ve yönetici (`admin`) rolleri için ayrı iş akışları sunulmuş, sipariş sırasında oluşabilecek eşzamanlı stok çakışmaları Firestore Transaction yapısı ile engellenmiştir.

**Anahtar Kelimeler:** Android, Kotlin, Jetpack Compose, MVVM, Firebase Firestore, REST API, E-Ticaret.

---

## 2. Giriş
Günümüzde fidanlık ve peyzaj işletmelerinin ürünlerini dijital ortama taşıması, müşterilerin bitki stoklarını anlık takip edebilmesi ve sipariş verebilmesi açısından önem taşımaktadır. Bu projede amaç; yalnızca klasik bir ürün listeleme uygulaması geliştirmek değil, aynı zamanda gerçek zamanlı stok yönetimi, güvenli rol tabanlı yetkilendirme, eşzamanlı sipariş bütünlüğü ve bitki bakımına yönelik hava durumu/döviz gibi katma değerli servisleri tek bir Android uygulamasında birleştirmektir.

Uygulama iki ana kullanıcı rolünü desteklemektedir:
- **Kullanıcı (Müşteri):** Satıştaki fidan ve bitkileri inceleyebilir, sepete ekleyip çıkarabilir, sipariş verebilir, sipariş durumunu takip edebilir, profil bilgilerini yönetebilir ve hava durumu/döviz ekranlarından yararlanabilir.
- **Yönetici (Admin):** Ürün ekleyebilir, düzenleyebilir, silebilir, satış durumunu yönetebilir, kullanıcıları listeleyip dondurabilir/düzenleyebilir, gelen siparişleri onaylayabilir ve satış istatistiklerini grafik üzerinden inceleyebilir.

---

## 3. Yöntem

### 3.1 Kullanılan Teknolojiler ve Mimari (MVVM)
Uygulama **MVVM (Model-View-ViewModel)** mimari deseni ile katmanlı olarak tasarlanmıştır:
- **UI Katmanı (`ui/`):** Jetpack Compose ve Material 3 bileşenleri ile oluşturulmuştur. Tüm ekranlarda ortak `DashboardBackground`, `DashboardPageScaffold` ve `DashboardCard` bileşenleri kullanılarak Doğal Yaprak Yeşili (`#2E7D32`) ve açık yeşil (`#F1F8F2`) tonlarında tutarlı bir tasarım dili sağlanmıştır.
- **ViewModel Katmanı (`viewmodel/`):** Ekran durumlarını (`State`) tutar, `viewModelScope` üzerinden asenkron işlemleri yönetir ve ağ/veritabanı hatalarını kullanıcı dostu Türkçe mesajlara dönüştürür.
- **Veri Katmanı (`data/`):** `AuthRepository`, `ProductRepository`, `CartRepository`, `OrderRepository`, `ProfileRepository`, `UserAdminRepository`, `ImageUploader` ve Retrofit tabanlı `ApiClient` sınıflarını içerir.
- **Navigasyon (`navigation/AppNavigation.kt`):** Jetpack Compose Navigation ile ekranlar arası yönlendirme yönetilir; giriş yapan kullanıcının Firestore'daki `role` alanına göre `user_home` veya `admin_home` rotasına geçiş yapılır.

### 3.2 Veritabanı Tasarımı (Cloud Firestore & ERD)
Veritabanı olarak NoSQL belge tabanlı **Cloud Firestore** kullanılmıştır:
- `users/{uid}`: Kullanıcı kimlik bilgileri, rol (`user` / `admin`) ve hesap aktiflik durumu (`isActive`).
- `products/{productId}`: Ürün adı, açıklaması, stok miktarı, fiyatı, görsel bağlantısı (`imageUrl`) ve satış durumu (`isOnSale`).
- `carts/{uid}/items/{productId}`: Kullanıcıya özel sepet kalemleri (`productId`, `quantity`, `addedAt`).
- `orders/{orderId}`: Sipariş başlık bilgileri (`userId`, `userName`, `total`, `status`, `createdAt`) ve sipariş anındaki ürün adı/fiyat kopyalarını içeren `items` dizisi.

```mermaid
erDiagram
    USERS {
        string uid PK
        string fullName
        string email
        string role
        boolean isActive
        timestamp createdAt
    }
    PRODUCTS {
        string id PK
        string name
        string description
        long stock
        double price
        string imageUrl
        boolean isOnSale
        timestamp createdAt
    }
    CARTS_ITEMS {
        string userId FK
        string productId FK
        long quantity
        timestamp addedAt
    }
    ORDERS {
        string id PK
        string userId FK
        string userName
        double total
        string status
        timestamp createdAt
        timestamp approvedAt
        list items
    }

    USERS ||--o{ CARTS_ITEMS : "sahiptir (carts/uid/items)"
    PRODUCTS ||--o{ CARTS_ITEMS : "eklenir"
    USERS ||--o{ ORDERS : "olusturur"
    PRODUCTS ||--o{ ORDERS : "siparis kaleminde yer alir"
```

### 3.3 Sipariş İşlemi ve Transaction Akışı
Birden fazla kullanıcının aynı anda son kalan ürünü satın almasını engellemek amacıyla `OrderRepository.placeOrder()` metodu tek bir **Firestore Transaction** bloğu içinde çalıştırılır:
1. Kullanıcının sepetindeki tüm ürünler ve güncel `products` belgeleri okunur (Firestore kuralı gereği önce tüm okumalar tamamlanır).
2. Her ürün için `isOnSale == true` ve `quantity <= stock` kontrolleri yapılır; yetersiz stok durumunda işlem geri alınır (`OrderException`).
3. Ürün stokları düşürülür; stok `0` olursa `isOnSale` otomatik olarak `false` yapılır.
4. Kullanıcının sepet belgeleri silinir ve `orders` koleksiyonuna `beklemede` durumunda yeni sipariş kaydı oluşturulur.

```mermaid
flowchart LR
    A["Kullanıcı: Ürünleri Sepete Ekler"] --> B["Sepetim: Sipariş Ver Butonu"]
    B --> C{"Firestore Transaction"}
    C -->|"Stok Yeterli & Satışta"| D["Stok Düş + Stok=0 ise Satışı Kapat"]
    D --> E["Sepeti Temizle + Siparişi Yaz (beklemede)"]
    E --> F["Siparişlerim Ekranı"]
    C -->|"Stok Yetersiz / Satışta Değil"| G["Transaction İptal + Hata Mesajı"]
    F --> H["Admin: Sipariş Yönetimi"]
    H --> I["Siparişi Onayla (onaylandı)"]
```

### 3.4 Harici API ve Medya Entegrasyonları
- **Hava Durumu API (Open-Meteo):** `https://api.open-meteo.com/v1/forecast` uç noktasına şehir enlem/boylam bilgisi gönderilerek anlık sıcaklık, nem, rüzgar ve yağış olasılığı çekilir. Alınan değerler `careTips()` fonksiyonu ile don, aşırı sıcak, yağmur ve rüzgar kurallarına göre bitki bakım önerilerine dönüştürülür.
  - *Örnek İstek:* `GET https://api.open-meteo.com/v1/forecast?latitude=40.77&longitude=29.94&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto`
- **Döviz API (Frankfurter):** `https://api.frankfurter.dev/v2/rates?base=TRY&quotes=USD,EUR` üzerinden merkez bankası tabanlı güncel kurlar alınarak satıştaki her ürünün TL, USD ve EUR karşılıkları hesaplanır.
- **Fotoğraf Yükleme (Cloudinary):** `ImageUploader` sınıfı seçilen görseli bellek dostu biçimde ölçeklendirir (en uzun kenar 1280 px, JPEG %82 kalite) ve OkHttp multipart isteğiyle Cloudinary'ye yükleyerek güvenli URL'i Firestore ürün belgesine kaydeder.

---

## 4. Deneysel Sonuçlar ve Testler

### 4.1 Hata ve Sınır Durumu Testleri
- **İnternet Bağlantısı Yok / Zaman Aşımı:** `AuthRepository.friendlyMessage` ve `apiErrorMessage` fonksiyonları `UnknownHostException`, `IOException`, `FirebaseNetworkException` ve `FirebaseFirestoreException(UNAVAILABLE)` durumlarını yakalayarak ekranda anlamlı Türkçe uyarı mesajları gösterir. Hava durumu ve döviz ekranlarında **"Tekrar dene"** butonu sunulur.
- **Geçersiz Giriş ve Pasif Hesap:** Boş alanlar, `@` içermeyen e-posta adresleri ve 6 karakterden kısa şifreler istemci tarafında doğrulanır. Ayrıca `isActive == false` olan kullanıcıların girişi engellenir.
- **Boş Liste Durumları:** Ürün bulunmaması, sepetin boş olması veya sipariş/kullanıcı kaydı olmaması durumlarında tüm ekranlarda ortak `DashboardMessageCard` ile bilgilendirme gösterilir.
- **Birim Testleri (`BusinessLogicUnitTest.kt`):** Sepet satır/toplam tutar hesaplamaları, yönetici satış istatistikleri (`computeStats`), hava durumu bakım önerileri (`careTips`, `describeWeatherCode`) ve hata mesajı dönüştürücüleri JUnit4 birim testleri ile doğrulanmıştır (`./gradlew testDebugUnitTest` başarılı).

### 4.2 Ekran Görüntüleri
*(Buraya emülatörden veya telefondan aldığınız ekran görüntülerini yerleştirin: Giriş Ekranı, Kullanıcı Dashboard, Ürünler, Sepetim, Siparişlerim, Hava ve Bakım, Döviz, Admin Paneli ve Satış İstatistikleri)*

---

## 5. Sonuç
Fidanlık mobil uygulaması; kimlik doğrulama, rol tabanlı erişim, gerçek zamanlı ürün/sepet/sipariş yönetimi, stok tutarlılığı sağlayan transaction yapısı, bulut görsel yükleme ve iki farklı harici REST API entegrasyonu ile belirlenen tüm gereksinimleri eksiksiz olarak karşılamaktadır. İlerleyen sürümlerde çevrimdışı yerel önbellekleme (Room), bildirim desteği (FCM) ve çevrimiçi ödeme altyapısı eklenerek uygulama genişletilebilir.

---

## 6. Bağlantılar ve Kaynakça
- **GitHub Deposu:** `https://github.com/cuneytsendurr/Fidanlik-mobil-uygulama`
- **Drive / OneDrive Paylaşım Linki (Kod + Veritabanı Yedeği):** *(Buraya herkesin erişebileceği paylaşım linkini ekleyin)*
- **Veritabanı Yedeği:** Firestore Spark (ücretsiz) plan sınırlaması nedeniyle `scripts/backup_firestore.py` betiği ile tüm koleksiyonlar JSON formatında yedeklenmiştir.

### Kaynakça
1. Android Developers — Jetpack Compose & Material 3 Documentation: https://developer.android.com/jetpack/compose
2. Firebase Documentation — Authentication & Cloud Firestore Transactions: https://firebase.google.com/docs/firestore
3. Square Open Source — Retrofit & OkHttp: https://square.github.io/retrofit/
4. Coil Image Loading for Compose: https://coil-kt.github.io/coil/
5. Open-Meteo Weather Forecast API (CC BY 4.0): https://open-meteo.com/
6. Frankfurter Exchange Rates API: https://frankfurter.dev/
7. Cloudinary Upload API Documentation: https://cloudinary.com/documentation
