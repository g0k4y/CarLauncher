# Car Launcher

Android 6.0+ (API 23+) için Java tabanlı, bağımlılıksız araç ana ekranı.

## Derleme
- Android Studio güncel sürüm
- JDK 17
- Android SDK Platform 35
- Gradle senkronizasyonundan sonra `app` > `assembleDebug`
- APK: `app/build/outputs/apk/debug/app-debug.apk`

## Kurulum ve ilk kullanım
1. APK'yı Android multimedya cihazına yükleyin.
2. Uygulamayı açıp konum iznini verin.
3. Android Ayarları > Bildirim erişimi bölümünden Car Launcher'a izin verin.
4. Ana ekran seçicisinde Car Launcher'ı varsayılan ana ekran yapın.
5. Telefonu multimedya cihazına Bluetooth ile bağlayın. Müzik sesi cihazın BT Music bağlantısından gelir.

## Bluetooth ve medya hakkında önemli not
Bluetooth A2DP ses aktarımı, telefon ile multimedya cihazı arasındaki Bluetooth sistem servisi tarafından yapılır; bu uygulama sesi kendisi taşımaz. iPhone/Android telefonlardan AVRCP oynat/duraklat/ileri/geri komutlarının uygulama üzerinden gönderilmesi, multimedya cihazının Bluetooth yığınına ve AVRCP profiline bağlıdır. Standart üçüncü taraf Android API'leri her araç ünitesinde uzaktaki telefonun medya oturumunu kontrol etmeye izin vermez. Bu nedenle uygulamadaki medya düğmeleri, Android cihazda görünür olan aktif MediaSession'ı kontrol eder; Bluetooth telefon kontrolü her cihazda garanti edilmez.

USB bağlantısı tek başına CarPlay/Android Auto uyumluluğu anlamına gelmez. Bu proje resmi CarPlay veya Android Auto istemcisi değildir.

## Ekran ve performans
Arayüz sabit ekran çözünürlüğüne bağlı değildir; yatay ekran, ağırlıklı LinearLayout ve dp ölçüleri kullanır. GPS yalnızca Activity görünürken güncellenir. Harita/Spotify gibi uygulamalar cihazda yüklüyse kısayollardan açılır.
