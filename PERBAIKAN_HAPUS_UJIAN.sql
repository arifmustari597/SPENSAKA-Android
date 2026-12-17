-- Jalankan sekali di Supabase > SQL Editor > New query.
-- Fungsi ini hanya mengizinkan pemilik ujian yang sedang login menghapus ujian miliknya.
CREATE OR REPLACE FUNCTION public.cbt_delete_exam(p_exam_id uuid)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_owner uuid;
  v_table text;
  v_tables text[] := ARRAY[
    'exam_violations',
    'google_form_scores',
    'google_form_integrations',
    'attempts'
  ];
BEGIN
  IF auth.uid() IS NULL THEN
    RAISE EXCEPTION 'Harus login sebagai guru';
  END IF;

  SELECT created_by INTO v_owner
  FROM public.exams
  WHERE id = p_exam_id
  FOR UPDATE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Ujian tidak ditemukan';
  END IF;
  IF v_owner IS DISTINCT FROM auth.uid() THEN
    RAISE EXCEPTION 'Tidak memiliki akses untuk menghapus ujian ini';
  END IF;

  FOREACH v_table IN ARRAY v_tables LOOP
    IF to_regclass(format('public.%I', v_table)) IS NOT NULL
       AND EXISTS (
         SELECT 1 FROM information_schema.columns
         WHERE table_schema='public' AND table_name=v_table AND column_name='exam_id'
       ) THEN
      EXECUTE format('DELETE FROM public.%I WHERE exam_id = $1', v_table)
        USING p_exam_id;
    END IF;
  END LOOP;

  DELETE FROM public.answer_keys ak
  USING public.questions q
  WHERE ak.question_id=q.id AND q.exam_id=p_exam_id;

  DELETE FROM public.questions WHERE exam_id=p_exam_id;
  DELETE FROM public.exams WHERE id=p_exam_id;
END;
$$;

REVOKE ALL ON FUNCTION public.cbt_delete_exam(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_delete_exam(uuid) TO authenticated;
