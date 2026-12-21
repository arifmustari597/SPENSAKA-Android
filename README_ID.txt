PROYEK ANDROID SPENSAKA - GURU DAN SISWA

URL CBT Guru  : https://cbt-smpn1-kasiman.pages.dev/guru.html
URL CBT Siswa : https://cbt-smpn1-kasiman.pages.dev/siswa.html

PERBAIKAN TERBARU
Varian Guru menggunakan ACTION_OPEN_DOCUMENT untuk membuka pemilih dokumen Android dari tombol Pilih File. MIME */* digunakan agar DOCX, PDF, JPG, PNG, dan tipe file lain dapat dipilih. Kamera tetap ditawarkan sebagai pilihan tambahan untuk input gambar/capture. Varian Siswa tidak diubah.

BUILD APK DENGAN ANDROID STUDIO
1. Ekstrak seluruh ZIP SPENSAKA-Android-main.
2. Di Android Studio pilih Open, lalu pilih folder SPENSAKA_Android_Project.
3. Tunggu Gradle Sync selesai. Proyek menggunakan Android Gradle Plugin 8.9.1, Gradle 8.11.1, dan JDK 17.
4. Dari terminal pada folder SPENSAKA_Android_Project jalankan:
   gradle --no-daemon assembleGuruDebug
5. APK Guru berada di app/build/outputs/apk/guru/debug/app-guru-debug.apk.

BUILD APK ONLINE DENGAN GITHUB ACTIONS
1. Buat repository GitHub baru.
2. Unggah seluruh isi folder SPENSAKA-Android-main, termasuk folder .github dan folder SPENSAKA_Android_Project. Jangan hanya mengunggah isi folder proyek Android, karena workflow berada di .github pada folder induk.
3. Buka tab Actions dan aktifkan workflow jika diminta.
4. Pilih workflow "Build SPENSAKA APK Guru dan Siswa", lalu tekan Run workflow.
5. Setelah proses selesai dengan tanda centang hijau, buka hasil workflow dan unduh artifact bernama SPENSAKA-CBT-APK.
6. Ekstrak artifact. APK Guru berada pada folder app/build/outputs/apk/guru/debug/ dengan nama app-guru-debug.apk.

PENGUJIAN
- Pasang APK Guru pada HP Android.
- Login sebagai guru dan buka menu unggah soal.
- Tekan Pilih File; pastikan pemilih dokumen Android muncul.
- Uji DOCX, PDF, JPG, PNG, dan satu jenis file lain.
- Untuk input gambar/capture, pastikan opsi kamera juga tersedia.
- Periksa login, navigasi, URL CBT, dan menu guru.

CATATAN
ZIP ini berisi source project, bukan APK jadi. Build harus dijalankan dengan Android Studio atau GitHub Actions. APK hasil build perlu diuji langsung di HP sebelum digunakan.
