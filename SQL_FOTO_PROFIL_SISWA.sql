-- AKTIVASI FOTO PROFIL SISWA - BUCKET Avatar
-- Jalankan SATU KALI di Supabase SQL Editor.
-- Tidak mengubah tabel akun, password, role, ujian, soal, atau nilai.

ALTER TABLE public.profiles
  ADD COLUMN IF NOT EXISTS avatar_url text;

-- Bucket harus bernama persis: Avatar
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'avatar',
  'avatar',
  true,
  2097152,
  ARRAY['image/jpeg','image/png','image/webp']
)
ON CONFLICT (id) DO UPDATE SET
  public = EXCLUDED.public,
  file_size_limit = EXCLUDED.file_size_limit,
  allowed_mime_types = EXCLUDED.allowed_mime_types;

-- Foto dapat dibaca untuk ditampilkan pada halaman profil.
DROP POLICY IF EXISTS "Avatar photos are publicly viewable" ON storage.objects;
CREATE POLICY "Avatar photos are publicly viewable"
ON storage.objects FOR SELECT
USING (bucket_id = 'avatar');

-- Siswa hanya dapat mengunggah/mengganti/menghapus file di folder UID sendiri.
DROP POLICY IF EXISTS "Students upload own Avatar" ON storage.objects;
CREATE POLICY "Students upload own Avatar"
ON storage.objects FOR INSERT TO authenticated
WITH CHECK (
  bucket_id = 'avatar'
  AND (storage.foldername(name))[1] = auth.uid()::text
);

DROP POLICY IF EXISTS "Students update own Avatar" ON storage.objects;
CREATE POLICY "Students update own Avatar"
ON storage.objects FOR UPDATE TO authenticated
USING (
  bucket_id = 'avatar'
  AND (storage.foldername(name))[1] = auth.uid()::text
)
WITH CHECK (
  bucket_id = 'avatar'
  AND (storage.foldername(name))[1] = auth.uid()::text
);

DROP POLICY IF EXISTS "Students delete own Avatar" ON storage.objects;
CREATE POLICY "Students delete own Avatar"
ON storage.objects FOR DELETE TO authenticated
USING (
  bucket_id = 'avatar'
  AND (storage.foldername(name))[1] = auth.uid()::text
);

-- RPC khusus: siswa hanya dapat mengubah avatar_url milik profilnya sendiri.
-- Ini menghindari kebutuhan memberi hak UPDATE umum pada tabel profiles.
CREATE OR REPLACE FUNCTION public.set_student_avatar_url(p_avatar_url text)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  IF auth.uid() IS NULL THEN
    RAISE EXCEPTION 'Silakan login terlebih dahulu.';
  END IF;

  IF p_avatar_url IS NULL OR length(trim(p_avatar_url)) = 0 THEN
    RAISE EXCEPTION 'URL foto profil tidak valid.';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM public.profiles
    WHERE id = auth.uid()
      AND role = 'student'
  ) THEN
    RAISE EXCEPTION 'Profil siswa tidak ditemukan atau bukan akun siswa.';
  END IF;

  UPDATE public.profiles
  SET avatar_url = p_avatar_url
  WHERE id = auth.uid();
END;
$$;

REVOKE ALL ON FUNCTION public.set_student_avatar_url(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.set_student_avatar_url(text) TO authenticated;
