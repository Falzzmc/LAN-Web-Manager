# LAN Web Manager v2.1 — Native Android dashboard + Termux runtime

## Apa yang baru
- APK dashboard native Kotlin.
- HTTP server lokal pada port pilihan.
- Proxy file `.php` ke PHP built-in server Termux pada `127.0.0.1:8001`.
- Tombol kirim perintah install PHP/MariaDB, start/stop PHP, start/stop MariaDB.
- File manager dan QR code dari versi awal.

## Arsitektur dan prasyarat
Dashboard dan web server utama berada di APK. PHP dan MariaDB **tidak dipaketkan ke APK**: keduanya berjalan melalui Termux karena runtime native Android perlu disediakan sesuai ABI dan pembaruan paket. Install Termux dari F-Droid/GitHub resmi, buka sekali, lalu aktifkan izin menjalankan perintah eksternal pada pengaturan Termux (RUN_COMMAND). APK meminta permission `com.termux.permission.RUN_COMMAND`.

## Setup Termux satu kali
1. Install Termux dari sumber resmi dan buka.
2. Di Termux jalankan:
   ```sh
   mkdir -p ~/lanweb
   ```
3. Salin `termux/control.sh` dari ZIP ke `~/lanweb/control.sh` (misalnya melalui Download), lalu:
   ```sh
   cp /sdcard/Download/control.sh ~/lanweb/control.sh
   chmod +x ~/lanweb/control.sh
   ```
4. Di Termux, uji instalasi:
   ```sh
   bash ~/lanweb/control.sh install
   ```
5. Pastikan Termux mengizinkan aplikasi eksternal menjalankan command. Nama menu dapat berbeda antar versi Termux.
6. Di APK tekan INSTALL RUNTIME jika ingin mengirim ulang perintah instalasi.

## Build APK
- Android Studio, JDK 17, Android SDK Platform 35.
- Buka proyek dan Sync Gradle.
- Build > Build APK(s).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions workflow berada di `.github/workflows/android.yml`.

## Cara kerja
- Web server utama melayani file statis dan menerima request PHP.
- Request `.php` diteruskan ke PHP built-in server pada localhost port 8001.
- MariaDB mendengarkan hanya pada 127.0.0.1:3306; contoh koneksi PHP: `mysqli("127.0.0.1","root","","database")`.
- Document root PHP berada di `~/lanweb/website` milik Termux.

## Batasan yang harus diketahui
- Ini adalah integrasi melalui Termux, bukan PHP/MariaDB yang tertanam di APK. Termux harus terpasang dan diizinkan.
- File website yang digunakan PHP berada di `~/lanweb/website` dalam home Termux. File manager bawaan APK versi ini mengelola direktori aplikasi APK yang terpisah. Untuk menjalankan PHP, salin website ke folder Termux tersebut. (Sinkronisasi file manager lintas sandbox belum disediakan.)
- Status tombol menunjukkan perintah telah dikirim, bukan verifikasi proses runtime berhasil. Periksa `~/lanweb/runtime.log` di Termux bila PHP/DB gagal.
- Implementasi proxy PHP awal ditujukan untuk GET/POST sederhana; aplikasi web dengan upload multipart, streaming, header/cookie kompleks, rewrite URL, atau HTTPS perlu pengembangan lanjutan.
- HTTP LAN tidak memiliki autentikasi. Gunakan hanya jaringan Wi-Fi tepercaya. MariaDB hanya bind ke loopback.
- Pengujian fisik pada POCO M3 belum dilakukan.

## Keamanan database
Jangan membuka MariaDB ke jaringan Wi-Fi. Ganti kredensial root/default dan buat user/database khusus sebelum menyimpan data penting.
