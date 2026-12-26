# Keuanganku Android (Kotlin + Jetpack Compose Native)

Aplikasi Android **native murni** (bukan WebView wrapper) menggunakan **Kotlin**, **Jetpack Compose (Material 3)**, dan **Supabase Kotlin SDK (`supabase-kt`)**.

## Tahap 1 — Fondasi & MVP (Selesai)
- Login **Email/Password** & **Google OAuth** (`com.anggasastra.keuanganku://auth-callback`)
- Pengaturan Server Supabase (opsional di layar login jika belum diisi via GitHub Secrets)
- Sinkronisasi ke tabel yang sama dengan versi Web Vercel: `public.user_workspaces.payload`
  - Key lain dari Web (`budgets`, `recurring`, `debts`, `debtPayments`, `savingsGoals`, `assets`, `cashBooks`) **tetap dipertahankan** saat menyimpan dari Android.
- **Beranda (Dashboard):** Total saldo, pemasukan & pengeluaran bulan ini, pratinjau dompet, 5 transaksi terbaru
- **Transaksi:** Filter (Semua/Pemasukan/Pengeluaran/Transfer), pencarian, pengelompokan tanggal, tambah transaksi (Bottom Sheet), hapus transaksi dengan konfirmasi
- **Dompet:** Saldo live per dompet + tambah dompet baru
- **Offline Cache:** DataStore Preferences menyimpan snapshot workspace terakhir
- **CI Build APK:** `.github/workflows/build-android.yml` (Gradle 8.11.1 + `apksigner verify`)

## Setup Supabase Redirect URL
Di Supabase Dashboard → **Authentication → URL Configuration**:
- **Site URL:** `https://keuanganku-alpha-dusky.vercel.app/`
- **Redirect URLs:**
  - `https://keuanganku-alpha-dusky.vercel.app/`
  - `com.anggasastra.keuanganku://auth-callback`

## GitHub Secrets (Opsional, disarankan)
- `SUPABASE_URL` (atau `VITE_SUPABASE_URL`)
- `SUPABASE_ANON_KEY` (atau `VITE_SUPABASE_ANON_KEY`)
- `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` (agar tanda tangan APK tetap sama di setiap rilis)

## Tahap Berikutnya
- **Tahap 2:** Kategori, Anggaran, Hutang/Piutang, Tabungan, Laporan
- **Tahap 3:** Auto-Catat Notifikasi Bank (`NotificationListenerService`), Biometric Lock, Export PDF/Excel, AI Insight
