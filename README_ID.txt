PROYEK ANDROID SPENSAKA - VERSI DIPERBARUI

Nama aplikasi : SPENSAKA
Website CBT   : https://cbt-spensaka.pages.dev/
Versi         : 1.2
Jenis build   : APK debug untuk uji coba/pemasangan

CARA MEMBUAT APK TANPA ANDROID STUDIO
APK dibangun secara online memakai GitHub Actions. Cukup gunakan browser dan internet.

A. Unggah proyek ke GitHub
1. Buka https://github.com dan masuk ke akun.
2. Buka repository SPENSAKA-Android yang sudah digunakan.
3. Ekstrak ZIP ini.
4. Buka folder SPENSAKA-Android-main hasil ekstrak.
5. Unggah SEMUA ISI folder SPENSAKA-Android-main ke halaman utama repository GitHub.
   Pastikan folder .github ikut terunggah bersama folder SPENSAKA_Android_Project.
6. Jika GitHub menanyakan konfirmasi, klik Commit changes.

B. Jalankan proses build APK
1. Di repository GitHub, buka tab Actions.
2. Pilih workflow Build APK SPENSAKA.
3. Klik Run workflow, lalu klik tombol hijau Run workflow.
4. Tunggu sampai proses selesai dan muncul tanda centang hijau.

C. Unduh APK
1. Buka proses build yang bertanda centang hijau.
2. Cari bagian Artifacts.
3. Klik SPENSAKA-APK untuk mengunduh ZIP berisi APK.
4. Ekstrak ZIP hasil unduhan.
5. Pasang file app-debug.apk di HP Android.

CATATAN PENTING
- Aplikasi menggunakan WebView dan membuka https://cbt-spensaka.pages.dev/.
- Perubahan pada website CBT akan tampil di aplikasi saat HP terhubung internet; perubahan website tidak perlu membangun APK ulang.
- APK ini adalah build debug untuk uji coba, bukan paket rilis Play Store.
- Jika HP menolak memasang APK sebagai pembaruan karena tanda tangan berbeda dari APK sebelumnya, hapus aplikasi SPENSAKA lama terlebih dahulu, lalu pasang APK baru. Perhatikan bahwa menghapus aplikasi dapat menghapus data lokal aplikasi.
- Login, soal, dan data CBT yang tersimpan di server Supabase tidak diubah oleh pembaruan ZIP Android ini.

PERBAIKAN VERSI 1.2
- Pemilih dokumen menggunakan ACTION_OPEN_DOCUMENT + CATEGORY_OPENABLE.
- Mendukung gambar, DOC/DOCX, XLS/XLSX, dan PDF.
- Mendukung pemilihan beberapa file bila input HTML meminta multiple.
- Callback WebView menerima Uri[] dari dokumen/kamera dan diselesaikan saat batal.
- Opsi kamera disediakan untuk input gambar; galeri/dokumen tetap melalui pemilih Android.
- Tidak menambahkan izin penyimpanan. Izin kamera/mikrofon lama tetap dipakai untuk fitur WebView.
