# Astra Farm

Android 11 ve üzeri için deneysel, kullanıcı kontrollü bir dokunma otomasyonu. Yalnızca Mark2 ön plandayken çalışmak üzere tasarlanmıştır. Yapay zekâ hizmetine bağlanmaz.

## GitHub Actions ile APK

Actions sekmesinde **Astra Farm APK** adlı başarılı bir çalışmayı açın. **Artifacts** bölümünden **AstraFarm-APK** arşivini indirip çıkarın. İçindeki **AstraFarm.apk** test anahtarıyla imzalanır. Her yeni çalışmada imza değişebilir. Bu durumda Android önceki sürümün üstüne kuruluma izin vermeyebilir. Önceki sürümü kaldırmak yerel ayarları ve kayıtları siler.

## İzinler ve sınırlar

Uygulama erişilebilirlik hizmetiyle etkin pencereyi kontrol eder ve seçilen konumlara dokunma gönderir. Deneysel can kontrolü açıkken ekran görüntüsünü cihazda işler. Görüntüyü kaydetmez. İnternet izni yoktur. Bu izinler geniş kapsamlıdır. Kodu ve kaynağını doğrulamadan hizmeti açmayın. Yalnızca otomasyona izin verilen ortamlarda kullanın. Oyun kurallarını ihlal etmek hesap cezasına yol açabilir.

1. İlk testte rota ve can kontrolünü kapalı tutun. Beceri sürelerini kendi ekranınıza göre ayarlayın.
2. Oyunu yatay tam ekranda açın. Kurulum panelinde etkin becerilerin her birini seçip ilgili simgenin ortasına dokunun. Oyun kendi saldırısını yapıyorsa ek saldırıyı kapalı bırakın.
3. Başlat ile kısa ve gözetimli bir deneme yapın. Dur ile durdurun.
4. Üç odalı modda A → B, B → C ve C → A geçişlerini sırasıyla kaydedin. Her harekette parmağınızı kaldırınca hareket oyuna iletilir. Varınca Bitir düğmesine basın. Tek parmaklı hareketleri 12 saniye ile sınırlayın. Tura A konumunda başlayın.
5. Oyun arka plana geçince veya cihaz kilitlenince çalışma durur. Hareket sırasında başlamış bir dokunma tamamlanabilir. Kamera veya karakter konumu değişince rota sapabilir. Uygulama oda, ölüm, bağlantı kesintisi veya oyun içi pencereleri tanımaz. Can tahmini piksel rengine dayalıdır ve yanılabilir.

## Geliştirme

JDK 17, Gradle 8.9 ve Android SDK 35 ile `gradle :app:assembleDebug` çalıştırın. `bash tests/run-tests.sh` temel zamanlama ve rota kontrollerini, Java sözdizimini ve XML dosyalarını denetler. Derleme ve imza denetimi gerçek cihazdaki çalışmayı doğrulamaz.
