# Astra Farm 2

Android 11 ve üzeri için deneysel dokunma otomasyonu. Uygulama yalnızca Mark2 ön plandayken işlem göndermek için tasarlandı. Telefonda veya canlı oyun sunucusunda doğrulanmadı. Otomasyon izni yoksa kullanmayın. Hesap cezası riski bulunur.

## İlk kullanım

1. Releases bölümünden AstraFarm-v2.apk dosyasını indirin. 2. sürüm ayrı uygulama olarak kurulur. Eski Astra Farm erişilebilirlik hizmetini kapatın. Ayarlar ve rotalar kendiliğinden taşınmaz.
2. Erişilebilirlik hizmeti etkin pencereyi kontrol eder, dokunma gönderir ve ekranı okuyabilir. Ağ durumu ve titreşim izni kullanılır. İnternet izni yoktur. Ekran görüntüleri cihazda işlenir ve kaydedilmez. Son oturum özeti ve kalibrasyon yerel olarak saklanır.
3. İlk denemede akıllı modu açık, üç odayı kapalı bırakın. Süre 5 dk, pil alt sınırı %15, pil sıcaklığı sınırı 42 °C, can eşiği %22 olarak başlar. Bunlar değiştirilebilir deneme değerleridir. Oyunun otomatik pot ve saldırı özelliklerini kullanıcı yönetir.
4. Yatay tam ekranda çanta ve karakter menüsünü kapatın. **Oku** ile dokunma göndermeden can, EXP ve hedef tahminini kontrol edin. Fark varsa başlatmayın. Üst paneli başlığından taşıyabilirsiniz. Sol üstteki göstergeleri veya mini haritayı örtmeyin.
5. **Kurulum** altında B1, B2 ve B3 için ilgili becerinin merkezine dokunun. Kullanmadığınız becerileri kapatın. B4 ve ek saldırı isteğe bağlıdır. Gerçek beceri sürelerini ayarlayın. Can çubuğu farklıysa tam doluyken Can ile sol ve sağ uçlarını seçin. Ardından Başlat ve Dur ile kısa bir test yapın.
6. Üç oda için Kurulum menüsünden A → B, B → C ve C → A yollarını tek tek kaydedin. Bir hareketi bırakınca o hareket uygulanır. Sonraki harekete başlamadan önce ekrandaki sonucu bekleyin. Varınca Bitir düğmesine basın. Her hareketi tek parmakla ve en fazla 12 saniye kaydedin. Aynı kamera ve hızla A noktasına dönüp üç oda seçeneğini etkinleştirin. Her oturum A'dan başlar.

## Akıllı modun sınırları

- 1536 × 709 oranındaki yatay arayüzü esas alır. Mini haritanın merkezindeki kırmızı noktaları ve karakterin çevresindeki kırmızı adları arar. Yakın hedef sinyali yokken beceri ve saldırı bekler. Zamanı gelen beceriler arasında en az 650 ms bekler. Beceri ikonunun yeniden hazır olduğunu oyundan doğrulamaz.
- Geçiş, en az 9 saniye ve üç ardışık hedefsiz okumadan sonra başlar. Belirlenen oda süresi 20 saniye aşılırsa durur. Mini harita değişimini hareket göstergesi olarak kullanır. Değişim yetersizse isteğe bağlı olarak kaydı bir kez daha uygular, sonra durur. Kesin oda konumunu bulamaz veya kendi yolunu çizemez.
- EXP değerleri art arda tutarlı okumalardan hesaplanır. En az bir dakikanın ardından saat başına seviye yüzdesi artışı gösterilir. Rakam okuma ve seviye geçişi tahmini yanılabilir.
- Can sıfır görünürse olası ölüm, ekran işaretleri kaybolursa olası bağlantı veya arayüz sorunu olarak durur. Cihazın aktif ağı yoksa da durur. Ağ açıkken sunucunun yanıt vermediğini kesin anlayamaz. Menüler her zaman yakalanamaz. Cihaz destekliyorsa sıcaklık ve pil durumu izlenir. Uyarı titreşim ve durum satırıyla verilir. Geçmiş özeti ayarlarda görünür.
- Akıllı mod kapalıyken görsel kontroller devre dışıdır. Zamanlayıcı, cihaz ve ön plan kontrolleri devam eder. Başlamış bir hareket durma anında tamamlanabilir. Gözetimsiz kullanmayın. Otomatik giriş, dirilme veya doğrulama geçme yoktur.

## Derleme

JDK 17, Gradle 8.9 ve Android SDK 35 ile `gradle :app:assembleDebug` çalıştırın. `bash tests/run-tests.sh` yerel mantık kontrollerini, Java sözdizimini ve XML dosyalarını denetler. GitHub Actions test anahtarıyla imzalanmış APK'yı doğrular. Test anahtarları farklı çalışmalarda değişebilir.
