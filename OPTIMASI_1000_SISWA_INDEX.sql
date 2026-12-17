-- Indeks ringan untuk lookup profil siswa dan relasi ujian.
-- Jalankan di Supabase SQL Editor setelah backup.
CREATE INDEX IF NOT EXISTS profiles_role_id_idx ON public.profiles (role, id);
CREATE INDEX IF NOT EXISTS attempts_student_started_idx ON public.attempts (student_id, started_at DESC);
CREATE INDEX IF NOT EXISTS attempts_exam_started_idx ON public.attempts (exam_id, started_at DESC);
CREATE INDEX IF NOT EXISTS questions_exam_id_idx ON public.questions (exam_id);
