# RedmiNav — Google Maps Turn-by-Turn untuk Redmi Watch 5 Active

Aplikasi pendamping Android ringan & gratis (tanpa API key) yang menyadap arah navigasi **Google Maps** secara *real-time*, merapikannya dengan ikon panah besar + filter anti-spam, lalu meneruskannya ke **Redmi Watch 5 Active** lewat **Mi Fitness**.

## Fitur Utama
- **Langsung pakai Google Maps asli** di HP (rute motor/mobil, info macet, dan pencarian POI lengkap).
- **Format khusus layar 2 inci Redmi Watch 5 Active:** judul panah + jarak (`⬅️ 150 m`, `➡️ 300 m`, `🔄 100 m`, `🏁 Tiba`) dan nama jalan + ETA di isi notifikasi.
- **Anti-Spam / Smart Throttle:** jam hanya bergetar saat instruksi belokan berubah atau melewati ambang jarak (`Hemat`: 200m & 40m • `Normal`: 300m, 100m, 30m • `Detail`: 500m..20m).
- **Reset-before-post:** membatalkan notifikasi lama sebelum mengirim yang baru agar **Mi Fitness** selalu memicu getaran baru di jam.
- **Tombol Tes Kirim ke Jam** untuk memastikan koneksi Mi Fitness → Redmi Watch 5 Active langsung berjalan.

## Cara Build APK

### Opsi 1 — Otomatis lewat GitHub Actions (Tanpa Android Studio)
1. Upload folder proyek ini ke repository GitHub baru (branch `main`).
2. Buka tab **Actions** → workflow **Build RedmiNav APK** akan otomatis berjalan.
3. Unduh file **`redmi-watch5-nav-apk`** dari bagian *Artifacts*, ekstrak, lalu install `redmi-watch5-nav.apk` di HP Android Anda.

### Opsi 2 — Android Studio / Gradle Lokal
1. Buka folder `redmi-watch5-nav` di **Android Studio** (JDK 17, Gradle 8.8).
2. Klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** (atau jalankan `gradle assembleDebug`).
3. File APK ada di `app/build/outputs/apk/debug/redmi-watch5-nav.apk`.

## Cara Pakai di HP + Redmi Watch 5 Active
1. Buka **RedmiNav** di HP Android.
2. Tekan **Aktifkan** pada **Langkah 1 (Akses Notifikasi)** dan izinkan **RedmiNav**.
3. Tekan **Izinkan** pada **Langkah 2 (Izin Kirim Notifikasi)**.
4. Tekan **Buka Mi Fitness** → masuk ke **Perangkat (Redmi Watch 5 Active) → Notifikasi Aplikasi**:
   - **Aktifkan** `RedmiNav`.
   - **Matikan** `Google Maps` di Mi Fitness agar tidak menerima notifikasi dobel.
5. Tekan **Tes Kirim ke Jam** untuk memastikan notifikasi muncul & bergetar di jam.
6. Buka **Google Maps**, mulai navigasi seperti biasa — arah belokan akan langsung tampil di Redmi Watch 5 Active!
