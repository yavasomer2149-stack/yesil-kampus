# 🌿 Yeşil Kampüs — Karbon Ayak İzi Takibi

Üniversite öğrencileri ve personelinin günlük aktivitelerinden karbon ayak izini hesaplayan Android uygulaması ve sunucusu.
Bandırma Onyedi Eylül Üniversitesi odaklı; tüm üniversiteler tek bir yönetim panelinden izlenir.

```
yesil-kampus/
├── app/      → Android uygulaması (Kotlin + Jetpack Compose)
└── server/   → API sunucusu (Kotlin + Ktor + Exposed, PostgreSQL / H2)
```

## Özellikler

| Ekran | İçerik |
|---|---|
| Giriş / Kayıt | E-posta + şifre, üniversite seçimi (aranabilir liste), isteğe bağlı fakülte |
| Alışkanlık anketi | Ulaşım, sigara, kahve, çay, beslenme, pet şişe, klima soruları; ana ekrandaki sayaçları kişiselleştirir |
| Bugün | Kategorilere ayrılmış sayaçlar (− / + veya sayıya dokunup elle giriş), anlık toplam kg CO₂e, ağaç karşılığı, üniversite ortalamasıyla kıyas, 30 güne kadar geçmiş gün düzenleme |
| İstatistik | 🔥 kayıt serisi, rozet vitrini (kazanılanlar + ilerleme); 7 gün / 30 gün / 1 yıl grafikleri, kategori dağılımı, üniversite kıyası, kişisel öneri |
| Profil | Bilgiler, alışkanlıkları güncelleme, **günlük hatırlatıcı** (aç/kapa, saat; o gün kayıt girildiyse bildirim gelmez), çıkış |
| **Yönetim** (yalnızca yönetici) | Tüm üniversitelerin toplamı, kayıtlı/aktif kullanıcı, kategori dağılımı, üniversite sıralaması (arama + filtre), sabitlenmiş **Bandırma Onyedi Eylül** kartı, üniversite detayı (günlük grafik, kategoriler, en çok emisyon yaratan aktiviteler, fakülte kırılımı) |
| **Üniversite yöneticileri** (ana yönetici) | Kayıtlı bir kullanıcıyı e-postasıyla bir üniversiteye yönetici atama, yetki kaldırma |
| Üniversite yöneticisi paneli | `UNI_ADMIN` rolü: kendi kayıtlarını girer, Yönetim sekmesinde yalnızca kendi üniversitesinin detayını görür |

## Çalıştırma (Android Studio)

1. **Android Studio**'yu kurun (Ladybug 2024.2 veya daha yeni) ve `yesil-kampus` klasörünü **Open** ile açın. Gradle senkronizasyonu gerekli her şeyi indirir.
2. **Sunucuyu başlatın:** sağdaki *Gradle* panelinde `YesilKampus › server › Tasks › application › run`.
   Varsayılan olarak `server/data/` içinde dosya tabanlı bir H2 veritabanı oluşturur; kurulum gerekmez.
   Tarayıcıda `http://localhost:8080/` → “Yeşil Kampüs API çalışıyor” görmelisiniz.
   Terminalden de başlatılabilir: `.\gradlew.bat --configure-on-demand :server:run`
   (`--configure-on-demand`, Android SDK kurulu olmayan bir makinede yalnızca sunucuyu derlemeyi sağlar).
3. **Uygulamayı çalıştırın:** bir emülatör seçip ▶ `app`. Emülatör, bilgisayardaki sunucuya `10.0.2.2:8080` üzerinden ulaşır.

### Yönetici girişi
İlk açılışta otomatik oluşturulur:

- E-posta: `admin@yesilkampus.app`
- Şifre: `Admin123!`

Bu hesapla girişte alt menüde **Yönetim** sekmesi görünür. Üretimde mutlaka `ADMIN_EMAIL` / `ADMIN_PASSWORD` ile değiştirin.

### Gerçek telefonda deneme
Telefon ve bilgisayar aynı Wi-Fi ağında olmalı. `gradle.properties` dosyasına bilgisayarın yerel IP'sini ekleyin:

```properties
apiBaseUrl=http://192.168.1.20:8080/
```

## Sunucu yapılandırması (ortam değişkenleri)

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `PORT` | `8080` | |
| `DATABASE_URL` | H2 dosyası | PostgreSQL için: `jdbc:postgresql://localhost:5432/yesilkampus` |
| `DB_USER` / `DB_PASSWORD` | `sa` / boş | |
| `JWT_SECRET` | geliştirme anahtarı | **Üretimde mutlaka değiştirin** |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | yukarıdaki | İlk yönetici hesabı |

Tablolar ve tohum verisi (40 üniversite, 23 aktivite) açılışta otomatik oluşturulur. Listeye yeni üniversite eklemek için `server/.../db/Seed.kt` dosyasına satır ekleyin ya da `POST /admin/universities` uç noktasını kullanın.

## API özeti

| Yöntem | Yol | Yetki |
|---|---|---|
| GET | `/universities`, `/activities` | herkes |
| POST | `/auth/register`, `/auth/login` | herkes |
| GET | `/me`, `/me/stats?days=7` | kullanıcı |
| PUT | `/me/habits` | kullanıcı |
| GET / PUT | `/entries?date=YYYY-MM-DD` / `/entries` | kullanıcı |
| GET | `/me/achievements` (seri ve rozetler) | kullanıcı |
| GET | `/admin/overview?days=30` | yönetici (üniversite yöneticisi yalnızca kendi üniversitesini görür) |
| GET | `/admin/universities/{id}?days=30` | yönetici (üniversite yöneticisi yalnızca kendi üniversitesi) |
| POST | `/admin/universities` | ana yönetici |
| PUT | `/admin/activities/{code}` (katsayı güncelle) | ana yönetici |
| GET / POST / DELETE | `/admin/uni-admins`, `/admin/uni-admins/{userId}` | ana yönetici |

## Emisyon katsayıları

Kamuya açık kaynaklardan (DEFRA/BEIS dönüşüm faktörleri, Our World in Data gıda emisyonları, Türkiye şebekesi ≈ 0,44 kg CO₂/kWh) yuvarlanmış **yaklaşık** değerlerdir:

| Aktivite | kg CO₂e / birim |
|---|---|
| Otomobil / Taksi | 0,17 / 0,20 per km |
| Otobüs, Motosiklet, Tren | 0,10 / 0,11 / 0,035 per km |
| Kahve / Çay | 0,21 / 0,02 per fincan |
| Kırmızı et / Tavuk / Vejetaryen öğün | 3,0 / 1,0 / 0,5 |
| Pet şişe, Karton bardak, Plastik poşet | 0,08 / 0,11 / 0,033 |
| Sigara | 0,014 per adet |
| Klima saati, Sıcak duş dakikası | 0,60 / 0,05 |
| Geri dönüşüm | −0,03 per adet (tasarruf) |

Her kayıt, girildiği andaki katsayıyla saklanır; katsayı değişse de geçmiş veriler bozulmaz.

## Rozetler

Rozetler, kullanıcının kayıtlarından her seferinde yeniden hesaplanır (ek tablo yok). Geçmiş bir gün düzeltilirse rozet de buna göre güncellenir.

| Rozet | Koşul |
|---|---|
| 🌱 İlk adım | İlk kayıt |
| 🔥 Bir hafta seri / 🏆 30 günlük seri | 7 / 30 gün üst üste kayıt |
| 🚭 Bir hafta sigarasız | 7 gün üst üste sigarasız kayıtlı gün (yalnızca sigara içenlere gösterilir) |
| 🌊 Plastiksiz hafta | 7 gün üst üste pet şişe, poşet, karton bardak yok |
| 🚲 Yeşil ulaşım | Toplam 50 km yürüyüş / bisiklet |
| ♻️ Geri dönüşüm kahramanı | 50 atık |
| 🍃 Düşük karbon | 5 gün 2 kg CO₂e altı |

Seri, bugün henüz kayıt girilmemişse dünkü gün itibarıyla korunur.

## Ekran görüntüleri

`onizleme/ekranlar.html` tüm ekranları örnek veriyle gösterir. Kod değişince yeniden üretmek için:

```
.\gradlew.bat :app:recordPaparazziDebug
```

## BlueStacks / emülatörde deneme

Uygulamanın debug sürümü sunucuya `http://10.0.2.2:8080/` adresinden bağlanır. Emülatör ve BlueStacks bu adresle bilgisayardaki sunucuya ulaşır.

1. `Baslat.bat` dosyasını çift tıklayın. Sunucuyu başlatır, hazır olmasını bekler ve BlueStacks'i açar.
2. APK'yı BlueStacks'e sürükleyip bırakın (ilk seferde) ve **Yeşil Kampüs** uygulamasını açın.

Sunucu penceresi açık kaldığı sürece uygulama çalışır.

## Cloudflare sürümü (`cloud/`)

`cloud/` klasöründe aynı API'nin Cloudflare Workers + D1 (SQLite) için TypeScript sürümü vardır. Sunucuyu internette 7/24 açık tutmak için kullanılır; adresine `/` ile girildiğinde uygulamanın web prototipi açılır.

```
cd cloud
npm install
npx wrangler login
npx wrangler d1 create yesil-kampus      # çıkan database_id'yi wrangler.toml'a yazın
npm run db:remote                        # tabloları ve başlangıç verisini kurar
npx wrangler secret put JWT_SECRET       # uzun rastgele bir değer
npx wrangler secret put ADMIN_EMAIL
npx wrangler secret put ADMIN_PASSWORD
npm run deploy
```

Ardından APK'yı yeni adresle derleyin: `.\gradlew.bat :app:assembleDebug -PapiBaseUrl=https://<adres>.workers.dev/`

Yerelde denemek için `cloud/.dev.vars` dosyasına `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` yazıp `npm run db:local` ve `npm run dev` çalıştırın.
