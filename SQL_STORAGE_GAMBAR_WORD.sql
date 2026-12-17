-- SUPABASE STORAGE UNTUK GAMBAR SOAL WORD DAN FORM GURU
-- Jalankan hanya jika bucket question-images belum ada atau upload gambar ditolak.
-- Bucket dibuat public agar gambar soal dapat dibaca oleh perangkat siswa.
-- Upload tetap dibatasi untuk akun guru yang lolos fungsi public.is_teacher().

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'question-images',
  'question-images',
  true,
  5242880,
  ARRAY['image/png','image/jpeg','image/webp','image/gif']
)
ON CONFLICT (id) DO UPDATE
SET public = true,
    file_size_limit = 5242880,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS "SPENSAKA teachers upload question images" ON storage.objects;
CREATE POLICY "SPENSAKA teachers upload question images"
ON storage.objects
FOR INSERT
TO authenticated
WITH CHECK (
  bucket_id = 'question-images'
  AND (storage.foldername(name))[1] = auth.uid()::text
  AND public.is_teacher()
);
