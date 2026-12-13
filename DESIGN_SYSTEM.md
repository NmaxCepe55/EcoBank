# EcoBank Design System (Jetpack Compose & Material 3)

Panduan desain resmi untuk aplikasi **EcoBank** (`com.example.ecobank`). Seluruh implementasi UI wajib mengacu pada token di `ui/theme/` (`Color.kt`, `Type.kt`, `Theme.kt`) dan dilarang melakukan *hardcode* warna hex atau ukuran `dp`/`sp` sembarangan di dalam *Composable*.

## 1. Visual Direction & Guardrails
- **Gaya Visual:** *Corporate Minimalist* — bersih, fungsional, dan berorientasi kejelasan transaksi finansial serta pencatatan sampah.
- **Anti-Clutter:** Dilarang menambahkan elemen dekoratif, *banner* promosi, grafik/chart analitik, *gamification/leaderboard*, atau fitur di luar ruang lingkup MVP.
- **Tabular Figures:** Seluruh angka nominal mata uang (`Rp` / `IDR`) dan berat sampah (`kg`) **wajib** menggunakan `fontFeatureSettings = "tnum"` agar sejajar secara vertikal di dalam daftar transaksi.

## 2. Color Tokens (`ui/theme/Color.kt`)
Gunakan palet berikut untuk pemetaan `lightColorScheme` Material 3 dan komponen khusus:

### Core & Surface Colors
- `PrimaryGreen = Color(0xFF1B6B46)` — Tombol utama, fokus *input field*, dan latar *Hero Balance Card*.
- `OnPrimaryWhite = Color(0xFFFFFFFF)` — Teks dan ikon di atas `PrimaryGreen`.
- `PrimaryContainerGreen = Color(0xFF005232)` — Variasi kontainer gelap / state aktif.
- `OnPrimaryContainer = Color(0xFF9BE9BA)`
- `SecondaryEmerald = Color(0xFF2E7D32)` — Aksi sekunder, tag kategori, dan aksen pendukung.
- `SecondaryContainer = Color(0xFFA0F399)`
- `BackgroundSurface = Color(0xFFF8FAF9)` — Latar belakang utama seluruh *screen*.
- `CardSurface = Color(0xFFFFFFFF)` — Latar belakang *card*, *input field*, dan *bottom sheet*.
- `TextPrimary = Color(0xFF1E293B)` — Judul, angka nominal utama, dan teks isi utama.
- `TextSecondary = Color(0xFF64748B)` — Label pendukung, tanggal/waktu, satuan (`kg`, `IDR`), dan *placeholder*.
- `OutlineBorder = Color(0xFFE2E8F0)` — Garis tepi *card*, *divider*, dan border *input field* non-aktif (`1.dp`).
- `ErrorRed = Color(0xFFBA1A1A)` — State error validasi form dan tombol *logout*/tolak.
- `ErrorContainer = Color(0xFFFFDAD6)`
- `OnErrorContainer = Color(0xFF93000A)`

### Semantic Status Badge Colors
Gunakan pasangan warna berikut khusus untuk komponen *Status Badge*:
- **Pending:** Container `Color(0xFFFEF3C7)`, Content `Color(0xFF92400E)`
- **Approved:** Container `Color(0xFFDCFCE7)`, Content `Color(0xFF166534)`
- **Rejected:** Container `Color(0xFFFEE2E2)`, Content `Color(0xFF991B1B)`

## 3. Typography (`ui/theme/Type.kt`)
Gunakan jenis huruf **Inter** (atau `FontFamily.SansSerif` sebagai *fallback* sistem) dengan skala berikut:
- `headlineLarge` (Hero Saldo): `28.sp`, `FontWeight.Bold`, `lineHeight = 36.sp`, `letterSpacing = (-0.02).em`, `fontFeatureSettings = "tnum"`
- `headlineMedium`: `24.sp`, `FontWeight.SemiBold`, `lineHeight = 32.sp`, `letterSpacing = (-0.01).em`
- `headlineSmall` (Judul Halaman): `20.sp`, `FontWeight.SemiBold`, `lineHeight = 28.sp`
- `titleLarge`: `18.sp`, `FontWeight.SemiBold`, `lineHeight = 24.sp`
- `titleMedium` (Judul Card / Section): `16.sp`, `FontWeight.SemiBold`, `lineHeight = 24.sp`
- `titleSmall` (Item Transaksi / Nominal): `14.sp`, `FontWeight.SemiBold`, `lineHeight = 20.sp`
- `bodyLarge`: `16.sp`, `FontWeight.Normal`, `lineHeight = 24.sp`
- `bodyMedium` (Teks Form & Isi): `14.sp`, `FontWeight.Normal`, `lineHeight = 20.sp`
- `bodySmall` (Metadata & Tanggal): `12.sp`, `FontWeight.Normal`, `lineHeight = 16.sp`
- `labelLarge` (Teks Tombol): `14.sp`, `FontWeight.Medium`, `lineHeight = 20.sp`
- `labelMedium` (Suffix Unit KG/IDR): `12.sp`, `FontWeight.SemiBold`, `lineHeight = 16.sp`, `letterSpacing = 0.02.em`
- `labelSmall` (Status Badge & Eyebrow): `11.sp`, `FontWeight.SemiBold`, `lineHeight = 16.sp`, `letterSpacing = 0.04.em`

## 4. Layout, Spacing & Shapes
- **Horizontal Screen Margin:** `20.dp` di sisi kiri dan kanan setiap halaman.
- **Vertical Stack Rhythm:** `16.dp` jarak antar-*card* dan antar-modul dalam satu halaman (gunakan `4.dp`, `8.dp`, `12.dp`, `16.dp`, `20.dp`, `24.dp` untuk skala mikro-makro).
- **Tablet / Foldable Constraint:** Batasi lebar kontainer maksimum `560.dp` rata tengah untuk layar `>= 600.dp`.
- **Shapes (`Shapes.kt`):**
  - *Cards & Containers:* `RoundedCornerShape(16.dp)`
  - *Buttons & Text Inputs:* `RoundedCornerShape(12.dp)`
  - *Status Badges & Filter Chips:* `CircleShape`
- **Elevation & Depth:** Hindari *drop shadow* tebal. Gunakan struktur datar:
  - *Standard Card:* `shadowElevation = 0.dp`, `border = BorderStroke(1.dp, OutlineBorder)`, warna `CardSurface`.
  - *Hero Balance Card:* `shadowElevation = 0.dp`, tanpa border, warna `PrimaryGreen`.
  - *Modals / Bottom Sheets:* `shadowElevation = 8.dp`, warna `CardSurface`.

## 5. Spesifikasi Komponen UI
- **Hero Balance Card:** Latar `PrimaryGreen`, *internal padding* `20.dp`, margin bawah `16.dp`. Label atas menggunakan `labelSmall` (`Color.White.copy(alpha = 0.8f)`), nominal saldo menggunakan `headlineLarge` putih, dan metrik sekunder (total berat kg) menggunakan `bodySmall` (`Color.White.copy(alpha = 0.9f)`). Tombol aksi di dalam kartu menggunakan kontainer transparan `Color.White.copy(alpha = 0.15f)`.
- **Standard Card:** Latar `CardSurface`, border `1.dp` `OutlineBorder`, radius `16.dp`, *internal padding* `16.dp`.
- **Buttons:**
  - *Primary Button:* Tinggi minimal `48.dp`, radius `12.dp`, latar `PrimaryGreen`, teks `OnPrimaryWhite` (`labelLarge`).
  - *Outlined / Secondary Button:* Tinggi minimal `48.dp`, radius `12.dp`, latar `CardSurface`, border `1.dp` `OutlineBorder`, teks `TextPrimary`.
  - *Text Button:* Tanpa latar, teks `PrimaryGreen`, *padding* internal `12.dp`.
- **Status Badges & Chips:** Tinggi `24.dp`–`28.dp`, bentuk `CircleShape`, *horizontal padding* `10.dp`, teks `labelSmall` sesuai warna semantik status.
- **Transaction List Row:** *Vertical padding* `12.dp`–`16.dp`, pemisah `HorizontalDivider(thickness = 1.dp, color = OutlineBorder)`. Susunan: ikon kategori di kiri, judul transaksi (`titleSmall`) + tanggal/jenis sampah (`bodySmall`) di tengah, nominal (`titleSmall` tabular) + *status badge* di kanan.
- **Input Fields (`EcoTextField`):** Tinggi kontainer `52.dp`, *horizontal padding* `16.dp`, radius `12.dp`, latar `CardSurface`. Border `1.dp` `OutlineBorder` saat normal, berubah menjadi `2.dp` `PrimaryGreen` saat fokus. Sertakan label unit di ujung kanan (`trailingIcon` / *suffix* bertuliskan `"KG"` atau `"IDR"` dengan gaya `labelMedium` warna `TextSecondary`) pada input numerik.
- **Checkbox & Radio Button:** Warna terpilih `PrimaryGreen`, border non-aktif `1.5.dp` `OutlineBorder`, dengan area sentuh minimal `48.dp x 48.dp`.