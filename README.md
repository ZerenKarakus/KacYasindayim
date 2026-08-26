# Kaç Yaşındayım?

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![TensorFlow Lite](https://img.shields.io/badge/TensorFlow%20Lite-On--device%20AI-FF6F00?logo=tensorflow&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite-003B57?logo=sqlite&logoColor=white)

**Kaç Yaşındayım?**, kullanıcının kamerayla çektiği veya galeriden seçtiği bir yüz fotoğrafı üzerinden yaklaşık yaş tahmini yapan Android uygulamasıdır. Uygulama, yüz bölgesini YOLO ile tespit edip kırpar; ardından Xception tabanlı TensorFlow Lite modeliyle yaş tahmini üretir. Tahmin sonucu, kullanıcının girdiği kısa yaşam tarzı bilgileriyle desteklenir ve başarılı tahminler cihazdaki yerel veritabanına kaydedilir.

> **Uyarı:** Uygulamanın ürettiği sonuç yaklaşık bir görünür yaş tahminidir. Kimlik doğrulama, kesin yaş tespiti veya tıbbi değerlendirme amacıyla kullanılamaz. Işık, kamera açısı, görüntü kalitesi, yüz ifadesi ve yüzün kapanması sonucu etkileyebilir.

## Özellikler

- Kamera ile fotoğraf çekme ve galeriden görsel seçme
- YOLO ile yüz tespiti ve yüz bölgesini otomatik kırpma
- Xception tabanlı model ile yaş regresyonu
- TensorFlow Lite sayesinde tahminlerin Android cihaz üzerinde çalıştırılması
- Uyku süresi, stres, sigara kullanımı ve cilt bakımı bilgilerinin değerlendirilmesi
- Kullanıcı kayıt ve giriş sistemi
- Şifrelerin açık metin yerine özetlenmiş biçimde saklanması
- Kullanıcıya ait en yeni beş tahminin geçmiş ekranında gösterilmesi
- Tahmin ayrıntılarının ve tarihin görüntülenmesi
- Hesap silme ve oturumu kapatma
- Aydınlık ve karanlık tema desteği

## Sistem Akışı

1. Kullanıcı giriş yapar veya yeni hesap oluşturur.
2. Kameradan ya da galeriden bir yüz fotoğrafı seçer.
3. YOLO modeli görüntüdeki yüzü tespit eder ve yüz bölgesini kırpar.
4. Kırpılan yüz, Xception tabanlı TensorFlow Lite modeline aktarılır.
5. Model görüntüden yaklaşık yaş tahmini üretir.
6. Kullanıcının verdiği kısa bilgiler tahmin sonucunun yorumlanmasında kullanılır.
7. Başarılı tahmin, aktif kullanıcıyla ilişkilendirilerek Room veritabanına kaydedilir.
8. Kullanıcı son beş tahminini geçmiş ekranından inceleyebilir.

## Model ve Veri Setleri

### Nihai model

- **Mimari:** ImageNet ağırlıklarıyla önceden eğitilmiş Xception tabanlı regresyon modeli
- **Nihai eğitim veri seti:** [UTKFace](https://susanqq.github.io/UTKFace/)
- **Görev:** Tek bir sayısal yaş değeri üretme
- **Test MAE değeri:** Yaklaşık **5,17 yıl**
- **Mobil kullanım:** TensorFlow Lite formatı

MAE değerinin 5,17 olması, test verilerinde tahminlerin gerçek yaştan ortalama olarak yaklaşık 5,17 yıl sapabildiğini ifade eder. Bu değer her fotoğrafta hatanın tam olarak 5,17 yıl olacağı anlamına gelmez.

### Karşılaştırmalı çalışma

Proje sürecinde [IMDB-WIKI](https://data.vision.ee.ethz.ch/cvl/rrothe/imdb-wiki/) veri seti kullanılarak ayrı bir model eğitimi ve karşılaştırma çalışması da gerçekleştirilmiştir. Karşılaştırma sonucunda UTKFace ile geliştirilen model daha uygun sonuç verdiği için uygulamanın nihai modeli değiştirilmemiştir.

## Kullanılan Teknolojiler

| Alan | Teknoloji |
| --- | --- |
| Mobil geliştirme | Android Studio, Kotlin |
| Arayüz | Jetpack Compose, Material Design |
| Sayfa geçişleri | Navigation Compose |
| Yüz tespiti | YOLO |
| Yaş tahmini | Xception, TensorFlow/Keras |
| Mobil model çalıştırma | TensorFlow Lite |
| Yerel veritabanı | Room (SQLite) |
| Görüntü kaynağı | Kamera ve galeri |

## Uygulama Ekranları

- **Giriş/Kayıt:** Kullanıcı hesabı oluşturma ve oturum açma
- **Ana Sayfa:** Uygulamanın amacı ve tahmin sürecinin kısa açıklaması
- **Tahmin:** Fotoğraf seçme, kısa bilgileri girme ve yaş tahmini oluşturma
- **Geçmiş:** Aktif kullanıcının son beş tahminini görüntüleme
- **Ayarlar:** Tema değiştirme, hesap yönetimi ve çıkış işlemleri

## Proje Yapısı

```text
app/
├── src/main/java/com/zeren/kacyasindayim/   # Kotlin kaynak kodları
├── src/main/assets/                          # TensorFlow Lite model dosyaları
├── src/main/res/                             # Görseller, temalar ve Android kaynakları
└── build.gradle.kts                          # Uygulama modülü yapılandırması

build.gradle.kts                              # Proje düzeyi yapılandırma
settings.gradle.kts                           # Gradle proje ayarları
gradle/                                       # Gradle Wrapper dosyaları
```

## Kurulum ve Çalıştırma

1. Projeyi bilgisayarınıza indirin:

   ```bash
   git clone https://github.com/ZerenKarakus/KacYasindayim.git
   ```

   Git kullanmıyorsanız GitHub sayfasındaki **Code > Download ZIP** seçeneğini de kullanabilirsiniz.

2. İndirdiğiniz proje klasörünü Android Studio ile açın.
3. Gradle eşitlemesinin tamamlanmasını bekleyin.
4. Gerekli YOLO ve yaş tahmin `.tflite` dosyalarının `app/src/main/assets/` klasöründe bulunduğunu kontrol edin.
5. Kamera özelliğini test edebilmek için kamera erişimi bulunan fiziksel cihazı veya uygun şekilde yapılandırılmış bir emülatörü seçin.
6. Uygulamayı **Run** düğmesiyle çalıştırın.

## Model Dosyaları Hakkında

TensorFlow Lite model dosyaları GitHub'ın tarayıcıdan yükleme sınırını aşıyorsa dosyalar doğrudan kaynak kod deposuna eklenmemelidir. Bu durumda model dosyaları projenin **Releases** bölümünde paylaşılmalı, indirildikten sonra `app/src/main/assets/` klasörüne yerleştirilmelidir.

UTKFace veri seti yalnızca ticari olmayan akademik çalışma kapsamında kullanılmıştır. Veri setine ait ham görüntüler bu repository içerisinde paylaşılmamaktadır; repository yalnızca eğitilmiş TensorFlow Lite modelini ve uygulama kaynak kodlarını içerir.

## Veri Gizliliği

- Tahmin işlemleri TensorFlow Lite ile cihaz üzerinde gerçekleştirilir.
- Kullanıcı ve tahmin kayıtları Room/SQLite veritabanında yerel olarak saklanır.
- Projeye gerçek kullanıcı veritabanı, şifre, API anahtarı veya kişisel fotoğraf eklenmemelidir.

## Sınırlılıklar

- Tahmin doğruluğu görüntü kalitesi ve çekim koşullarına göre değişebilir.
- Veri setindeki yaş grubu dağılımı model performansını etkileyebilir.
- Çok bulanık, karanlık, düşük çözünürlüklü veya yüzün kapalı olduğu görsellerde hata artabilir.
- Uygulama görünür yaş hakkında yaklaşık bir sonuç verir; kesin yaş belirlemez.

## Geliştirici

**Zeren Karakuş**  
Manisa Celal Bayar Üniversitesi  
Yazılım Mühendisliği

## Proje Durumu

Proje, eğitim ve staj çalışması kapsamında geliştirilmiş tamamlanmış bir prototiptir.
