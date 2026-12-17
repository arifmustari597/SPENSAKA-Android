-- MONITORING REAL-TIME CBT SMPN 1 KASIMAN
-- Jalankan sekali di Supabase SQL Editor setelah backup.
CREATE TABLE IF NOT EXISTS public.student_presence (
  student_id uuid PRIMARY KEY REFERENCES public.profiles(id) ON DELETE CASCADE,
  exam_id uuid NULL REFERENCES public.exams(id) ON DELETE SET NULL,
  attempt_id uuid NULL REFERENCES public.attempts(id) ON DELETE SET NULL,
  status text NOT NULL DEFAULT 'logged_in' CHECK (status IN ('logged_in','working')),
  last_seen timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS student_presence_exam_idx ON public.student_presence(exam_id);
CREATE INDEX IF NOT EXISTS student_presence_last_seen_idx ON public.student_presence(last_seen DESC);
ALTER TABLE public.student_presence ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Student manage own presence" ON public.student_presence;
CREATE POLICY "Student manage own presence" ON public.student_presence
 FOR ALL TO authenticated USING (student_id=auth.uid()) WITH CHECK (student_id=auth.uid());
DROP POLICY IF EXISTS "Teacher read student presence" ON public.student_presence;
CREATE POLICY "Teacher read student presence" ON public.student_presence
 FOR SELECT TO authenticated USING (public.is_teacher());
GRANT SELECT, INSERT, UPDATE ON public.student_presence TO authenticated;
-- Aktifkan Realtime untuk tabel ini. Jika sudah terdaftar, abaikan pesan duplicate_object.
DO $$ BEGIN
  ALTER PUBLICATION supabase_realtime ADD TABLE public.student_presence;
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;
