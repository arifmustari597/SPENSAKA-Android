CBT SMP NEGERI 1 KASIMAN - PROYEK ANDROID

Isi:
- Aplikasi Android WebView yang memuat halaman CBT dari aset lokal.
- index.html, guru.html, siswa.html dan logo dibundel ke aplikasi.
- Dashboard guru tetap meminta login Supabase dan PIN 6 digit yang sudah ditambahkan.
- Halaman siswa tetap tersedia tanpa PIN guru.
- Mendukung koneksi internet untuk Supabase dan pustaka CDN.
- Mendukung pemilihan file dari halaman web (misalnya unggah CSV).

PENTING:
1. Paket ini adalah PROYEK SUMBER Android, belum berupa file APK yang sudah dikompilasi.
2. APK belum dapat dibuat di lingkungan ini karena Android SDK/Gradle build tools tidak tersedia.
3. Untuk menghasilkan APK, unggah seluruh isi folder proyek ini ke repository GitHub.
4. Buka tab Actions, jalankan workflow "Build APK Android" (atau workflow berjalan otomatis setelah push).
5. Setelah selesai, buka hasil workflow dan unduh artifact "CBT-SMPN1-Kasiman-APK". Di dalamnya ada app-debug.apk.
6. Pindahkan app-debug.apk ke HP Android, buka file tersebut, izinkan instalasi dari sumber yang digunakan, lalu instal.

Atau buka folder ini melalui Android Studio, tunggu Gradle sync, lalu pilih Build > Build Bundle(s) / APK(s) > Build APK(s).

CATATAN TEKNIS:
- Paket Android menggunakan WebViewAssetLoader agar halaman lokal mempunyai origin HTTPS appassets, sehingga permintaan HTTPS ke Supabase tidak memakai origin file://.
- Aplikasi memerlukan internet untuk login, data ujian, dan penyimpanan jawaban.
- Sebelum dipakai ujian resmi, uji login guru, PIN, login siswa, daftar ujian, penyimpanan jawaban, unggah gambar/CSV, pengumpulan, dan nilai.
- PIN lokal adalah lapisan tambahan pada perangkat; bukan pengganti autentikasi dan kebijakan akses Supabase.
- Untuk distribusi publik/Play Store, buat signing key rilis dan audit keamanan lebih lanjut. APK debug dari workflow cocok untuk uji instalasi, bukan distribusi resmi jangka panjang.
