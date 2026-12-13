PEMBUATAN DUA APK SPENSAKA SMART CBT

Isi:
- APK Guru membuka https://cbt-spensaka.pages.dev/guru.html dan memakai ikon baru SPENSAKA SMART CBT.
- APK Siswa membuka https://cbt-spensaka.pages.dev/siswa.html dan memakai logo sekolah lama.
- Keduanya memakai aplikasi web yang sama dan konfigurasi Supabase yang sudah ada pada website.
- APK memuat website dari internet; perubahan pada website akan tampil saat aplikasi dibuka ulang/muat ulang. APK bukan salinan offline website.

BUILD:
GitHub Actions akan membangun dua APK debug yang dapat dipasang:
app-guru-debug.apk
app-siswa-debug.apk

Upload seluruh isi folder cbt_hybrid_work ke repositori GitHub (gabungkan dengan file lama, jangan hapus file proyek).
Workflow ada di .github/workflows/build-apk.yml.
Setelah push, buka GitHub > Actions > Build SPENSAKA CBT APKs > pilih run terbaru > Artifacts untuk mengunduh kedua APK.

PENTING:
- URL website saat ini ditetapkan ke https://cbt-spensaka.pages.dev.
- Jika alamat website berubah, edit START_URL di app/build.gradle lalu push ulang.
- Jangan mengubah URL Supabase atau anon/publishable key pada guru.html/siswa.html.
- Uji login Guru dan Siswa pada masing-masing APK sebelum dibagikan.
- APK debug ditandatangani dengan debug key otomatis oleh Android Gradle; cocok untuk instalasi/pengujian internal.
