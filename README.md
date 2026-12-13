# Radyo Plus Auto — Android Auto Uyumlu İnternet Radyosu

Türkiye odaklı, Jetpack Media3 (`MediaLibraryService` + `ExoPlayer`), Jetpack Compose (Material 3) ve Room ile geliştirilmiş **Android Auto** uyumlu internet radyo uygulaması.

## Geri Bildirim & Kanal Yönetimi
- **Google Form:** `https://docs.google.com/forms/d/e/1FAIpQLSfRnQHMrJj7ECfXAnmDzJK0DQXyl1oLXyv-JhVrp7IQZ9HOYw/viewform`
- **Google Sheets ID:** `1nzbInobKWr9kJjj1P2DRt2TlpKano2HdBy5gqSvMvzY` (`gsheets readonly read-all 1nzbInobKWr9kJjj1P2DRt2TlpKano2HdBy5gqSvMvzY`)

## Özellikler
- **Android Auto Entegrasyonu:** `MediaLibraryService` ile araç ekranında doğrudan *Favoriler*, *Kategoriler*, *Şehirler* ve *Son Dinlenenler* sekmeleri.
- **Direksiyon Tuşları & Sesli Komut:** Aynı kategorideki kanallar arasında ileri/geri geçiş (`onSetMediaItems`) ve sesli arama (`onSearch`).
- **689 Doğrulanmış Türkiye Radyosu:** `tools/fetch_stations.py` ile canlı stream doğrulaması yapılmış ve kategorize edilmiş kanal listesi (`app/src/main/assets/stations.json`).
- **Telefon Arayüzü:** Karanlık tema, kategori/şehir filtreleme, anlık arama, Mini Player, Tam Ekran Oynatıcı (ICY çalan şarkı bilgisi) ve Uyku Zamanlayıcısı.

## Radyo Listesini Güncelleme
```powershell
python tools/fetch_stations.py
Copy-Item data/stations.json app/src/main/assets/stations.json -Force
```
İstersen `RadioRepository.kt` içindeki `REMOTE_CATALOG_URL` alanına GitHub Raw veya Cloudflare Pages URL'ni yazarak market güncellemesi olmadan uzaktan kanal güncellemesi (OTA) açabilirsin.

## Android Auto DHU ile Test Etme
1. Telefonunda **Geliştirici Seçenekleri > USB Hata Ayıklama** açık olsun ve telefonu USB ile bağla.
2. Uygulamayı telefona kur:
   ```powershell
   .\gradlew.bat installDebug
   ```
3. Telefonda **Android Auto** ayarları > en altta **Sürüm** yazısına 10 kez dokun (*Geliştirici Modu*) > sağ üst menüden **"Ana ünite sunucusunu başlat"** seç.
4. Bilgisayarda DHU'yu başlat:
   ```powershell
   adb forward tcp:5277 tcp:5277
   C:\Users\USER\AppData\Local\Android\Sdk\extras\google\auto\desktop-head-unit.exe
   ```

## Google Play Yayın Kontrol Listesi (Android Auto)
- `AndroidManifest.xml` içinde `com.google.android.gms.car.application` -> `@xml/automotive_app_desc` (`<uses name="media" />`) tanımlı.
- Araç ekranında reklam veya web görünümü yok.
- `usesCleartextTraffic="true"` ile hem `https://` hem `http://` radyo stream'leri destekleniyor.
- Yayın hatalarında uygulama çökmeden kullanıcıya bilgi veriyor.
