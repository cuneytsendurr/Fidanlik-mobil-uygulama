# Fidanlık – Sunum Provası ve Kod Açıklama Rehberi

Sunumda jüri/hoca "bu bölümü neden böyle yazdın?" diye sorduğunda verebileceğin kısa, net teknik cevaplar:

## 1. Mimari: Neden MVVM + Repository Katmanı?
- **UI (`ui/`):** Sadece state'i çizer ve kullanıcı olaylarını ViewModel'e iletir. Veritabanı veya API kodu içermez.
- **ViewModel (`viewmodel/`):** `viewModelScope` ile coroutine'leri yönetir; ekran döndürmelerinde veriyi korur ve hataları kullanıcı dostu Türkçe mesajlara çevirir.
- **Repository (`data/`):** Firebase veya Retrofit detaylarını UI'dan gizler; böylece veri kaynağı değişse bile ekranlar etkilenmez.

## 2. Kimlik Doğrulama ve Rol Tabanlı Yönlendirme (`AuthRepository.kt`, `AppNavigation.kt`)
- Kayıt sırasında önce Firebase Auth ile kullanıcı oluşturulur, ardından `users/{uid}` belgesine `role = "user"` ve `isActive = true` yazılır. Firestore yazımı başarısız olursa yetim hesap kalmaması için Auth kullanıcısı silinir (`firebaseUser.delete()`).
- Girişte `isActive == false` kontrolü yapılır; pasif hesaplar oturumu açamaz.
- `role` alanına göre `admin` ise `Routes.ADMIN_HOME`, `user` ise `Routes.USER_HOME` ekranına `popUpTo` ile yönlendirilir (geri tuşuyla login'e dönülmez).
- "Şifremi unuttum" akışı `AuthRepository.sendPasswordReset()` ile Firebase şifre sıfırlama e-postası gönderir.

## 3. Gerçek Zamanlı Dinleme (`callbackFlow` + `addSnapshotListener`)
- `ProductRepository`, `CartRepository`, `OrderRepository` ve `UserAdminRepository` içinde `callbackFlow` kullanılmıştır.
- Firestore'daki `addSnapshotListener`, dinleyiciyi Kotlin `Flow` akışına çevirir; ekran kapandığında `awaitClose { registration.remove() }` ile dinleyici otomatik kapatılır ve bellek sızıntısı önlenir.

## 4. Sipariş ve Stok Tutarlılığı (`OrderRepository.placeOrder`)
- **Neden Firestore Transaction?** İki kullanıcı aynı anda son 1 adet kalan fidanı almaya çalışırsa normal okuma-yazmada stok `-1` olabilir. Transaction içinde önce tüm okumalar, sonra stok/satış kontrolleri, en son stok düşümü, sepet temizliği ve sipariş kaydı atomik olarak yapılır.
- Sipariş kalemlerine ürünün **o anki adı ve fiyatı kopyalanır**; admin sonradan ürün fiyatını değiştirse bile geçmiş siparişlerin tutarı bozulmaz.
- Stok `0`'a düştüğünde `isOnSale` otomatik `false` yapılır.

## 5. Fotoğraf Yükleme (`ImageUploader.kt`)
- Seçilen fotoğraf doğrudan yüklenmez; önce `BitmapFactory.inSampleSize` ile en uzun kenarı 1280 px olacak şekilde küçültülüp JPEG (%82) olarak sıkıştırılır. Bu sayede mobil veri ve yükleme süresi azaltılır.
- Ardından OkHttp `MultipartBody` ile Cloudinary unsigned preset üzerinden yüklenir.

## 6. Harici API Entegrasyonu (`Api.kt`, `WeatherViewModel.kt`, `CurrencyViewModel.kt`)
- Retrofit + Gson + OkHttp kullanıldı; 15 saniye timeout tanımlandı.
- `WeatherViewModel` ve `CurrencyViewModel` içinde `job?.cancel()` kullanılarak kullanıcı hızlıca şehir değiştirdiğinde veya yenilediğinde önceki ağ isteği iptal edilir (yarış durumu / race condition engellenir).
- Hata durumunda `apiErrorMessage` internet kesintisi (`IOException`) ile sunucu hatasını (`HttpException`) ayırır.

## 7. Tema ve UI Tutarlılığı (`AppTheme.kt`, `DashboardComponents.kt`)
- Tüm ekranlar ortak `DashboardBackground`, `DashboardPageScaffold` ve `DashboardCard` bileşenlerini kullanır.
- Fidanlık temasına uygun olarak ana renk Doğal Yaprak Yeşili (`#2E7D32`), arka plan açık yeşil (`#F1F8F2`) seçilmiştir.

## 8. Veritabanı Yedeği (`scripts/backup_firestore.py`)
- Firestore'un yönetilen export özelliği ücretli Blaze plan gerektirdiği için ücretsiz Spark planda `firebase-admin` SDK'sı ile tüm koleksiyonları (`users`, `products`, `orders` ve `carts/{uid}/items`) JSON formatında dışa aktaran Python betiği yazılmıştır.
