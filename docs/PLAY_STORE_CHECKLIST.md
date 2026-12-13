# Google Play Console Yayın Kontrol Listesi — Radyo Plus Auto

## 1. Uygulama Bilgileri
- **Uygulama Adı:** Radyo Plus Auto
- **Paket Adı (`applicationId`):** `com.radyoplusauto.app`
- **Kategori:** Müzik ve Ses (Music & Audio)
- **Ücret:** Ücretsiz (İlk sürüm reklamsız)
- **Kısa Açıklama (80 karakter):**
  `Android Auto uyumlu Türkiye radyoları: 1200+ kanal, favoriler ve il bazlı yayın.`
- **Tam Açıklama:**
  `Radyo Plus Auto ile Türkiye'nin 1200'den fazla ulusal ve yerel radyo kanalını hem telefonunuzda hem de Android Auto destekli aracınızda kesintisiz dinleyin.

  Öne Çıkan Özellikler:
  • Tam Android Auto Desteği: Favoriler, Kategoriler, Şehirler, Son Çalınan ve direksiyon tuşlarıyla güvenli sürüş deneyimi.
  • Araca Binince Otomatik Devam: Kaldığınız radyo kanalından anında devam etme.
  • Zengin Kategoriler: Türkçe Pop, Arabesk & Damar, Halk Müziği & Türkü, Nostalji, Rock, Haber & Spor, Klasik & Caz, Karadeniz, Yabancı ve 68 ilin yerel radyoları.
  • Canlı Şarkı & Sanatçı Bilgisi (ICY Metadata) ve 9 saniyelik Otomatik Tarama modu.
  • Uyku Zamanlayıcısı, Koyu/Açık Tema ve tek tıkla Radyo Öner / Bozuk Yayın Bildir.`

## 2. Veri Güvenliği (Data Safety) Formu
- Uygulama kullanıcı verisi topluyor veya paylaşıyor mu? -> **Hayır (No)**
- *(Favoriler ve son çalınanlar yalnızca cihaz içi yerel veritabanında saklanır.)*

## 3. Android Auto (Car App) Onayı
- Play Console > **Yayın > Kurulum > Gelişmiş ayarlar > Form faktörleri** bölümünden **Android Auto** form faktörünü ekle.
- `automotive_app_desc.xml` (`<uses name="media" />`) ve `MediaLibraryService` zaten uygulamada tanımlı.
- Hesap/giriş gerekmediği için *Uygulama Erişimi* bölümünde **"Tüm işlevlere özel erişim olmadan ulaşılabilir"** seçeneğini işaretle.

## 4. Gizlilik Politikası URL'si
- Bu projeyi GitHub'a yükleyip **Settings > Pages > Source: `main` branch, `/docs` folder** açtığında gizlilik politikası adresin otomatik olarak şu olur:
  `https://<KULLANICI_ADIN>.github.io/<REPO_ADIN>/privacy-policy.html`

## 5. Mağaza Görselleri
- **512x512 Uygulama İkonu:** `docs/play_store_icon_512.png`
- **Release AAB Dosyası:** `app/build/outputs/bundle/release/app-release.aab`
- **ÖNEMLİ:** `keystore/radyoplusauto-release.jks` ve `keystore.properties` dosyalarını güvenli bir yerde yedekle! (GitHub'a `.gitignore` sayesinde yüklenmez.)
