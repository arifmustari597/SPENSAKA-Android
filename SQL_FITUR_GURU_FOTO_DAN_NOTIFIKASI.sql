-- FITUR FOTO PROFIL GURU + NOTIFIKASI KEJADIAN CBT REAL-TIME
-- Jalankan satu kali di Supabase SQL Editor setelah backup database.
-- Menggunakan bucket avatar yang sudah dipakai foto profil siswa.

ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS avatar_url text;

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES ('avatar','avatar',true,2097152,ARRAY['image/jpeg','image/png','image/webp'])
ON CONFLICT (id) DO UPDATE SET
  public=EXCLUDED.public,
  file_size_limit=EXCLUDED.file_size_limit,
  allowed_mime_types=EXCLUDED.allowed_mime_types;

-- Guru hanya boleh mengelola foto pada folder UID akunnya sendiri.
DROP POLICY IF EXISTS "Teachers upload own avatar" ON storage.objects;
CREATE POLICY "Teachers upload own avatar" ON storage.objects
 FOR INSERT TO authenticated WITH CHECK (
  bucket_id='avatar' AND (storage.foldername(name))[1]=auth.uid()::text
  AND public.is_teacher()
 );
DROP POLICY IF EXISTS "Teachers update own avatar" ON storage.objects;
CREATE POLICY "Teachers update own avatar" ON storage.objects
 FOR UPDATE TO authenticated USING (
  bucket_id='avatar' AND (storage.foldername(name))[1]=auth.uid()::text
  AND public.is_teacher()
 ) WITH CHECK (
  bucket_id='avatar' AND (storage.foldername(name))[1]=auth.uid()::text
  AND public.is_teacher()
 );
DROP POLICY IF EXISTS "Teachers delete own avatar" ON storage.objects;
CREATE POLICY "Teachers delete own avatar" ON storage.objects
 FOR DELETE TO authenticated USING (
  bucket_id='avatar' AND (storage.foldername(name))[1]=auth.uid()::text
  AND public.is_teacher()
 );

CREATE OR REPLACE FUNCTION public.set_teacher_avatar_url(p_avatar_url text)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=public AS $$
BEGIN
 IF auth.uid() IS NULL THEN RAISE EXCEPTION 'Silakan login terlebih dahulu.'; END IF;
 IF p_avatar_url IS NULL OR length(trim(p_avatar_url))=0 THEN RAISE EXCEPTION 'URL foto profil tidak valid.'; END IF;
 IF NOT EXISTS (SELECT 1 FROM public.profiles WHERE id=auth.uid() AND role='teacher') THEN
  RAISE EXCEPTION 'Profil guru tidak ditemukan atau bukan akun guru.';
 END IF;
 UPDATE public.profiles SET avatar_url=p_avatar_url WHERE id=auth.uid();
END; $$;
REVOKE ALL ON FUNCTION public.set_teacher_avatar_url(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.set_teacher_avatar_url(text) TO authenticated;

-- Log kejadian siswa untuk dashboard guru. Tabel dibuat jika belum ada.
CREATE TABLE IF NOT EXISTS public.exam_violations (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
 exam_id uuid NOT NULL REFERENCES public.exams(id) ON DELETE CASCADE,
 student_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
 event_type text NOT NULL,
 details text,
 occurred_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS exam_violations_occurred_idx ON public.exam_violations(occurred_at DESC);
CREATE INDEX IF NOT EXISTS exam_violations_exam_idx ON public.exam_violations(exam_id,occurred_at DESC);
CREATE INDEX IF NOT EXISTS exam_violations_student_idx ON public.exam_violations(student_id,occurred_at DESC);
ALTER TABLE public.exam_violations ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Students insert own exam events" ON public.exam_violations;
CREATE POLICY "Students insert own exam events" ON public.exam_violations
 FOR INSERT TO authenticated WITH CHECK (
  student_id=auth.uid()
  AND EXISTS (SELECT 1 FROM public.profiles p WHERE p.id=auth.uid() AND p.role='student')
  AND EXISTS (SELECT 1 FROM public.attempts a WHERE a.exam_id=exam_violations.exam_id AND a.student_id=auth.uid())
 );
DROP POLICY IF EXISTS "Teachers read exam events" ON public.exam_violations;
CREATE POLICY "Teachers read exam events" ON public.exam_violations
 FOR SELECT TO authenticated USING (public.is_teacher());
GRANT SELECT, INSERT ON public.exam_violations TO authenticated;
DO $$ BEGIN
 ALTER PUBLICATION supabase_realtime ADD TABLE public.exam_violations;
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

-- Catatan: kebijakan foto siswa yang sudah ada tetap berlaku. Jangan hapus bucket avatar.
