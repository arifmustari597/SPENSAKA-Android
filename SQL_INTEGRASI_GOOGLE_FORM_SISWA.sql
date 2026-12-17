-- Jalankan sekali di Supabase SQL Editor.
-- Tidak menghapus atau mengganti tabel/data CBT yang sudah ada.
CREATE TABLE IF NOT EXISTS public.google_form_integrations (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  teacher_id uuid REFERENCES auth.users(id) ON DELETE CASCADE,
  exam_id uuid NOT NULL UNIQUE REFERENCES public.exams(id) ON DELETE CASCADE,
  form_title text NOT NULL DEFAULT 'Google Form Ujian',
  form_url text NOT NULL,
  sheet_url text,
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Melengkapi kolom jika tabel integrasi pernah dibuat dengan versi lebih lama.
ALTER TABLE public.google_form_integrations
  ADD COLUMN IF NOT EXISTS teacher_id uuid REFERENCES auth.users(id) ON DELETE CASCADE,
  ADD COLUMN IF NOT EXISTS exam_id uuid,
  ADD COLUMN IF NOT EXISTS form_title text DEFAULT 'Google Form Ujian',
  ADD COLUMN IF NOT EXISTS form_url text,
  ADD COLUMN IF NOT EXISTS sheet_url text,
  ADD COLUMN IF NOT EXISTS updated_at timestamptz DEFAULT now();

CREATE UNIQUE INDEX IF NOT EXISTS google_form_integrations_exam_id_uidx
  ON public.google_form_integrations(exam_id);
ALTER TABLE public.google_form_integrations ENABLE ROW LEVEL SECURITY;

GRANT SELECT, INSERT, UPDATE, DELETE ON public.google_form_integrations TO authenticated;

DROP POLICY IF EXISTS "Teachers manage own Google Form links" ON public.google_form_integrations;
CREATE POLICY "Teachers manage own Google Form links"
ON public.google_form_integrations
FOR ALL TO authenticated
USING (
  EXISTS (
    SELECT 1 FROM public.exams e
    WHERE e.id = google_form_integrations.exam_id
      AND e.created_by = auth.uid()
  )
)
WITH CHECK (
  EXISTS (
    SELECT 1 FROM public.exams e
    WHERE e.id = google_form_integrations.exam_id
      AND e.created_by = auth.uid()
  )
);

DROP POLICY IF EXISTS "Students read published Google Form links" ON public.google_form_integrations;
CREATE POLICY "Students read published Google Form links"
ON public.google_form_integrations
FOR SELECT TO authenticated
USING (
  EXISTS (
    SELECT 1 FROM public.exams e
    WHERE e.id = google_form_integrations.exam_id
      AND e.is_published = true
      AND (e.starts_at IS NULL OR e.starts_at <= now())
      AND (e.ends_at IS NULL OR e.ends_at >= now())
  )
);

COMMENT ON TABLE public.google_form_integrations IS
'Link Google Form per ujian; siswa terautentikasi hanya dapat membaca link untuk ujian yang dipublikasikan dan sedang dalam jadwal.';
