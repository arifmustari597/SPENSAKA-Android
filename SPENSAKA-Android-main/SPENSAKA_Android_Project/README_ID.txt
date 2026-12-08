PROYEK ANDROID SPENSAKA

Nama aplikasi : SPENSAKA
Website CBT   : https://small-sound-82d0.arifmustari597.workers.dev/
Ikon          : Logo SPENSAKA dari ZIP CBT yang diberikan.

CARA MEMBUAT APK TANPA MENGINSTAL ANDROID STUDIO DI LAPTOP
APK dibangun secara online memakai GitHub Actions. Laptop hanya perlu browser dan internet.

A. Unggah proyek ke GitHub
1. Buka https://github.com dan masuk/daftar akun.
2. Klik tombol + lalu New repository.
3. Isi nama repository: SPENSAKA-Android
4. Pilih Private (disarankan), lalu klik Create repository.
5. Pada halaman repository, pilih Add file > Upload files.
6. Buka folder SPENSAKA_Android_Project hasil ekstrak ZIP ini.
7. Pilih SEMUA ISI folder tersebut, termasuk folder tersembunyi .github. Seret ke halaman Upload files GitHub.
   PENTING: unggah isi folder proyek, bukan folder induk SPENSAKA_Android_Project sebagai satu folder.
8. Tunggu unggahan selesai, lalu klik Commit changes.

B. Jalankan proses build online
1. Di repository GitHub, klik tab Actions.
2. Jika diminta, klik I understand my workflows, go ahead and enable them.
3. Pilih workflow Build APK SPENSAKA di sisi kiri.
4. Klik Run workflow, lalu klik tombol hijau Run workflow.
5. Tunggu sampai proses selesai dan tanda centang hijau muncul.

C. Unduh APK
1. Buka hasil proses build yang bertanda centang hijau.
2. Turun ke bagian Artifacts.
3. Klik SPENSAKA-APK untuk mengunduh ZIP berisi APK.
4. Ekstrak ZIP hasil unduhan. Di dalamnya ada app-debug.apk.
5. Kirim app-debug.apk ke HP Android dan pasang. Jika diminta, izinkan pemasangan aplikasi dari sumber tersebut.

CATATAN
- Ini aplikasi WebView: saat dibuka langsung menuju portal CBT di atas.
- Perubahan isi website CBT akan tampil melalui aplikasi selama HP terhubung internet.
- APK debug cocok untuk uji coba/pemasangan terbatas. Untuk distribusi resmi jangka panjang, sebaiknya dibuat APK release yang ditandatangani.
- Jika unggahan GitHub tidak menampilkan folder .github, aktifkan tampilan file tersembunyi di File Explorer atau unggah folder .github beserta file proyek.


PERBAIKAN UNGGAH FILE GURU
- Varian Guru sekarang menangani pemilih file Android melalui WebView onShowFileChooser.
- Pemilihan file menggunakan pemilih dokumen sistem Android; izin penyimpanan luas tidak diperlukan.
- Varian Siswa tetap menggunakan WebChromeClient standar dan URL siswa yang sama.
- Setelah APK baru dibangun, uji tombol Unggah File di aplikasi Guru dengan dokumen .docx.
