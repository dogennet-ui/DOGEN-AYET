# DOGEN AYET — Güncelleme altyapısı

Yayın deposu: dogennet-ui/DOGEN-AYET.

## Durum
v2.1 güncelleme modülü GitHub Actions üzerinde Android SDK 34 ve D8 ile derlendi. Kur’an verisi ve özel imzalama anahtarı bu depoda bulunmaz. Mevcut paket adı korunur: com.dogen.ayet.sync18. v2.0 sürüm kodu 20, v2.1 sürüm kodu 21.

## Gelecek yayınlar
- Sürüm kodunu her yayında artırın. Aynı uygulama sertifikasıyla imzalayın.
- Yerel güvenli derleme ve imzalama betiklerinden elde edilen DOGEN_AYET.apk, update.json ve SHA256SUMS.txt dosyalarını birlikte kullanın.
- update.json imzalı zarfı APK SHA-256, boyut, paket adı, versionCode, sürüm adı, Türkçe notlar, en düşük desteklenen sürüm ve yayın etiketini içerir.
- GitHub Releases altında yeni etiket için yayın oluşturun. Üç dosya tam olarak yüklendikten sonra Latest yapın. İmzalama anahtarı ve parolası asla depoya veya iş akışı günlüklerine eklenmez.
- Güncelleme adresi: https://github.com/dogennet-ui/DOGEN-AYET/releases/latest/download/update.json
- İlk güncelleme özellikli APK bir kez elle yüklenir. Android sonraki güncellemelerde de kullanıcı kurulum onayı isteyebilir.
- Açık yayın öncesinde içerik dağıtım izinleri, cihazda yükseltme ve kullanıcı verilerinin korunması doğrulanmalıdır.

Henüz açık APK yayını yapılmadı. Gerçek cihaz testi ve içerik dağıtım izni kontrolü gereklidir.
