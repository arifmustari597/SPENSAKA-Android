CBT SPENSAKA — IMPOR SOAL WORD DENGAN AI

Format AI:
1. Pilihan Ganda: tepat 4 pilihan A, B, C, D dan satu kunci jawaban.
2. Pilihan Ganda Kompleks: tepat 4 pilihan A, B, C, D dan minimal dua kunci jawaban benar.
3. Benar/Salah: tepat 3 pernyataan, masing-masing memiliki kunci Benar atau Salah.

Tidak ada pembahasan. Hasil AI ditampilkan untuk diperiksa guru sebelum disimpan.

Pemasangan:
1. Cadangkan halaman guru lama, lalu ganti dengan guru.html dari paket ini.
2. Deploy Supabase Edge Function import-questions-ai menggunakan file supabase/functions/import-questions-ai/index.ts.
3. Tambahkan secret GEMINI_API_KEY pada Supabase Edge Functions.
4. Deploy: supabase functions deploy import-questions-ai
5. Pastikan Supabase memiliki tabel profiles dengan kolom role dan role guru bernilai teacher.

Penggunaan:
1. Login guru dan buka menu Bank Soal & Editor Soal / Kelola Soal.
2. Pilih ujian.
3. Unggah file Word (.docx) di bagian Impor Word dengan AI.
4. Klik Baca Word dengan AI, periksa hasil dan kunci jawaban.
5. Klik Simpan hasil AI ke bank soal.

Catatan:
- Impor Word lama tetap tersedia.
- API key Gemini disimpan sebagai secret server, bukan di browser.
- Guru wajib memeriksa pratinjau karena AI dapat salah membaca soal/kunci.
- Versi ini membaca teks Word; gambar/diagram tertanam belum dikirim sebagai gambar ke AI.

Fitur kartu login kelas: setiap kartu mencetak QR sekolah yang membuka https://cbt-smpn1-kasiman.pages.dev/siswa.html. QR hanya membuka halaman login; siswa tetap memasukkan username dan password masing-masing.
