# Google Play Console Adım Adım Yayın Rehberi — Radyo Plus Auto

> **GitHub Hesabı:** `mehmet784` • **Repo:** `mehmet784/radyo-plus-auto`  
> **Paket Adı (`applicationId`):** `com.radyoplusauto.app`  
> **İmzalı Paket:** `app/build/outputs/bundle/release/app-release.aab`

---

## Adım 1: GitHub'a Yükle ve Gizlilik Politikası URL'sini Aç (2 Dakika)
1. GitHub'da sağ üst **`+` > New repository** tıkla:
   - **Repository name:** `radyo-plus-auto`
   - **Visibility:** `Public` *(GitHub Pages ve uzaktan `stations.json` OTA için Public olmalı)*
   - **Create repository** de.
2. Proje klasöründe şu komutu çalıştır *(remote zaten ayarlandı)*:
   ```powershell
   git push -u origin main
   ```
3. GitHub repo içinde **Settings > Pages** menüsüne gir:
   - **Source:** `Deploy from a branch`
   - **Branch:** `main` — Klasör: `/docs` → **Save**
4. 1 dakika içinde şu iki URL otomatik aktif olur:
   - **Gizlilik Politikası URL'si:** `https://mehmet784.github.io/radyo-plus-auto/privacy-policy.html`
   - **OTA Kanal Güncelleme URL'si (Uygulamada gömülü):** `https://raw.githubusercontent.com/mehmet784/radyo-plus-auto/main/data/stations.json`

---

## Adım 2: Google Play Console — Uygulama Oluştur
1. [play.google.com/console](https://play.google.com/console) > **Uygulama oluştur**:
   - **Uygulama adı:** `Radyo Plus Auto`
   - **Varsayılan dil:** `Türkçe (tr-TR)`
   - **Uygulama mı oyun mu?:** `Uygulama`
   - **Ücretsiz mi ücretli mi?:** `Ücretsiz`
   - Beyan kutularını işaretleyip **Uygulama oluştur** de.

---

## Adım 3: Ana Mağaza Girişi (Birebir Kopyala-Yapıştır)
Sol menü > **Büyüme > Mağaza varlığı > Ana mağaza girişi**:
- **Uygulama adı:** `Radyo Plus Auto`
- **Kısa açıklama (80 karakter):**
  `Android Auto uyumlu Türkiye radyoları: 1200+ kanal, favoriler ve il bazlı yayın.`
- **Tam açıklama:**
  ```text
  Radyo Plus Auto, doğrudan Android Auto uyumlu olarak tasarlanmış Türkiye internet radyo uygulamasıdır. Türkiye'nin 1200'den fazla ulusal ve yerel radyo kanalını hem telefonunuzda hem de Android Auto destekli aracınızda kesintisiz ve güvenli şekilde dinleyin.

  🚗 TAM ANDROID AUTO UYUMU
  • Araç ekranına özel sade ve sürücü dostu arayüz: Favoriler, Kategoriler, Şehirler ve Son Çalınan sekmeleri.
  • Direksiyon tuşlarıyla ileri/geri kanal değiştirme ve Google Asistan sesli arama desteği.
  • Araca bindiğinizde en son dinlediğiniz radyo kanalından otomatik devam etme.
  • Android Auto'da "Size özel" panelinde favorilerinize ve Karışık Çal moduna hızlı erişim.
  • Araç ekranında reklamsız, sürüş güvenliği kurallarına %100 uyumlu deneyim.

  📻 ZENGİN KANAL VE KATEGORİ ARŞİVİ
  • 1200+ doğrulanmış ulusal ve 68 ilin yerel radyosu (Türkçe alfabetik ve Popüler sıralama).
  • Türkçe Pop, Arabesk & Damar, Halk Müziği & Türkü, Nostalji, Rock & Alternatif, Haber & Spor, Klasik & Caz, Karadeniz & Yöresel, Yabancı Müzik ve Tasavvuf kategorileri.

  📱 TELEFON UYGULAMASI ÖZELLİKLERİ
  • Anlık çalan şarkı ve sanatçı bilgisi (ICY Metadata).
  • 9 saniyelik Otomatik Tarama (Oto Tara) ve Karışık Çal modu.
  • Koyu / Açık Tema desteği, Uyku Zamanlayıcısı (15-60 dk) ve ekran kapalıyken kesintisiz arka plan oynatma.
  • Tek tıkla yeni radyo önerme veya bozuk yayın bildirme.
  ```
- **Görseller (Hepsi `docs/` klasöründe hazır!):**
  - **Uygulama ikonu (`512x512`):** `docs/play_store_icon_512.png`
  - **Özellik grafiği (`1024x500`):** `docs/play_store_feature_1024x500.png`
  - **Telefon ekran görüntüleri:** `docs/screenshots/` içindeki PNG dosyaları

---

## Adım 4: Uygulama İçeriği & Politikalar (Sol Menü > Politika > Uygulama içeriği)
1. **Gizlilik Politikası:** `https://mehmet784.github.io/radyo-plus-auto/privacy-policy.html`
2. **Reklamlar:** `Hayır, uygulamam reklam içermiyor` *(ilk sürüm reklamsız)*
3. **Uygulama Erişimi:** `Tüm işlevlere özel erişim olmadan ulaşılabilir`
4. **İçerik Derecelendirmesi (Anket):** `Eğlence / Müzik & Ses`, şiddet/kumar/yetişkin içerik: `Hayır`
5. **Hedef Kitle:** `13+` (veya `18+` — çocuklara özel aile politikası beyanı gerekmemesi için `13+` önerilir)
6. **Veri Güvenliği (Data Safety):** `Uygulamanız gerekli kullanıcı veri türlerinden herhangi birini topluyor veya paylaşıyor mu?` → **`Hayır`**
7. **Kategori:** `Müzik ve Ses (Music & Audio)`

---

## Adım 5: Android Auto Form Faktörünü Aktif Et (ÇOK ÖNEMLİ!)
1. Sol menü > **Test et ve yayınla > Kurulum > Gelişmiş ayarlar > Form faktörleri** sekmesine git.
2. **Form faktörü ekle > Android Auto** seç ve kaydet.
3. Bu seçenek açık olduğunda Google Play inceleme ekibi uygulamanı **Android Auto Medya** kalite kurallarına göre onaylar ve kullanıcılar yüklediği anda araç ekranlarında doğrudan görünür!

---

## Adım 6: `.aab` Yükleme ve İncelemeye Gönderme
1. Sol menü > **Üretim** (veya yeni geliştirici hesabıysa önce **Kapalı test** — 12 test kullanıcısı / 14 gün kuralı) > **Yeni sürüm oluştur**.
2. `app/build/outputs/bundle/release/app-release.aab` dosyasını sürükleyip bırak.
3. Sürüm notu: `İlk sürüm: Android Auto uyumlu 1200+ Türkiye radyosu, favoriler, şehirler, canlı şarkı bilgisi ve otomatik devam desteği.`
4. **İleri > İncelemeye gönder**!
