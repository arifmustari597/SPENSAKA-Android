-- BATAS KESEMPATAN MASUK UJIAN SPENSAKA SMART CBT
-- Jalankan SATU KALI di Supabase SQL Editor setelah backup database.
-- Satu baris untuk setiap kombinasi akun siswa + ujian. Default 5 kali.

CREATE TABLE IF NOT EXISTS public.exam_entry_limits (
  exam_id uuid NOT NULL REFERENCES public.exams(id) ON DELETE CASCADE,
  student_id uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  used_entries integer NOT NULL DEFAULT 0 CHECK (used_entries >= 0),
  max_entries integer NOT NULL DEFAULT 5 CHECK (max_entries BETWEEN 1 AND 200),
  updated_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (exam_id, student_id)
);

ALTER TABLE public.exam_entry_limits ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Student read own exam entry limit" ON public.exam_entry_limits;
CREATE POLICY "Student read own exam entry limit" ON public.exam_entry_limits
  FOR SELECT TO authenticated USING (student_id = auth.uid());
DROP POLICY IF EXISTS "Teacher manage exam entry limits" ON public.exam_entry_limits;
CREATE POLICY "Teacher manage exam entry limits" ON public.exam_entry_limits
  FOR ALL TO authenticated USING (public.is_teacher()) WITH CHECK (public.is_teacher());

CREATE OR REPLACE FUNCTION public.cbt_register_exam_entry(p_exam_id uuid)
RETURNS TABLE(allowed boolean, used_entries integer, max_entries integer, remaining integer)
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE v_row public.exam_entry_limits%ROWTYPE;
BEGIN
  IF auth.uid() IS NULL THEN RAISE EXCEPTION 'Silakan login terlebih dahulu.'; END IF;
  IF NOT EXISTS (SELECT 1 FROM public.exams e WHERE e.id = p_exam_id AND e.is_published = true) THEN
    RAISE EXCEPTION 'Ujian tidak ditemukan atau belum dipublikasikan.';
  END IF;

  INSERT INTO public.exam_entry_limits AS lim (exam_id, student_id, used_entries, max_entries, updated_at)
  VALUES (p_exam_id, auth.uid(), 1, 5, now())
  ON CONFLICT (exam_id, student_id) DO UPDATE
    SET used_entries = lim.used_entries + 1,
        updated_at = now()
    WHERE lim.used_entries < lim.max_entries
  RETURNING * INTO v_row;

  IF NOT FOUND THEN
    SELECT * INTO v_row FROM public.exam_entry_limits
      WHERE exam_id = p_exam_id AND student_id = auth.uid();
    RETURN QUERY SELECT false, v_row.used_entries, v_row.max_entries,
                        GREATEST(v_row.max_entries - v_row.used_entries, 0);
  ELSE
    RETURN QUERY SELECT true, v_row.used_entries, v_row.max_entries,
                        GREATEST(v_row.max_entries - v_row.used_entries, 0);
  END IF;
END;
$$;

REVOKE ALL ON FUNCTION public.cbt_register_exam_entry(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_register_exam_entry(uuid) TO authenticated;
GRANT SELECT, INSERT, UPDATE ON public.exam_entry_limits TO authenticated;
