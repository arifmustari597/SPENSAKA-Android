-- MIGRASI CBT SMPN 1 KASIMAN: tiga jenis soal, koreksi otomatis, dan nilai guru-only.
-- Jalankan di Supabase SQL Editor setelah backup database.

ALTER TABLE public.questions
  ADD COLUMN IF NOT EXISTS question_type text NOT NULL DEFAULT 'single';
ALTER TABLE public.questions DROP CONSTRAINT IF EXISTS questions_question_type_check;
ALTER TABLE public.questions ADD CONSTRAINT questions_question_type_check
  CHECK (question_type IN ('single','multiple','true_false','true_false_table'));

ALTER TABLE public.answer_keys
  ADD COLUMN IF NOT EXISTS correct_options integer[];
UPDATE public.answer_keys
SET correct_options = ARRAY[correct_option]
WHERE correct_options IS NULL AND correct_option IS NOT NULL;

ALTER TABLE public.attempts
  ADD COLUMN IF NOT EXISTS responses jsonb NOT NULL DEFAULT '{}'::jsonb;

-- Waktu mulai attempt ditetapkan oleh server Supabase.
CREATE OR REPLACE FUNCTION public.cbt_set_attempt_server_time()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  NEW.started_at := now();
  NEW.submitted_at := NULL;
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS cbt_attempt_server_time ON public.attempts;
CREATE TRIGGER cbt_attempt_server_time
BEFORE INSERT ON public.attempts
FOR EACH ROW
EXECUTE FUNCTION public.cbt_set_attempt_server_time();

-- Fungsi tidak mengembalikan nilai kepada siswa. Nilai disimpan di attempts.score.
CREATE OR REPLACE FUNCTION public.cbt_submit_exam(p_attempt_id uuid,p_responses jsonb)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=public AS $$
DECLARE
 v_attempt public.attempts%ROWTYPE; v_total numeric:=0; v_earned numeric:=0;
 v_q record; v_given jsonb; v_correct integer[]; v_given_arr integer[];
 v_is_correct boolean; v_score numeric; i integer; v_row_points numeric;
BEGIN
 SELECT * INTO v_attempt FROM public.attempts WHERE id=p_attempt_id FOR UPDATE;
 IF NOT FOUND THEN RAISE EXCEPTION 'Data ujian tidak ditemukan'; END IF;
 IF auth.uid() IS NULL OR auth.uid()<>v_attempt.student_id THEN RAISE EXCEPTION 'Tidak memiliki akses ke ujian ini'; END IF;
 IF v_attempt.submitted_at IS NOT NULL THEN RETURN; END IF;
 IF now()<v_attempt.started_at+make_interval(mins=>GREATEST(COALESCE((SELECT e.duration_minutes FROM public.exams e WHERE e.id=v_attempt.exam_id),60)-5,0))
 THEN RAISE EXCEPTION 'Pengumpulan baru dapat dilakukan pada 5 menit terakhir ujian.'; END IF;
 FOR v_q IN SELECT q.id,q.points,COALESCE(q.question_type,'single') question_type,ak.correct_option,ak.correct_options
 FROM public.questions q LEFT JOIN public.answer_keys ak ON ak.question_id=q.id WHERE q.exam_id=v_attempt.exam_id
 LOOP
  v_given:=COALESCE(p_responses,'{}'::jsonb)->v_q.id::text;
  v_correct:=COALESCE(v_q.correct_options,ARRAY[v_q.correct_option]);
  IF v_q.question_type='true_false_table' THEN
   v_total:=v_total+GREATEST(COALESCE(v_q.points,0),0);
   v_given_arr:=ARRAY[]::integer[];
   IF jsonb_typeof(v_given)='array' THEN
    SELECT COALESCE(array_agg(value::integer ORDER BY ord),ARRAY[]::integer[]) INTO v_given_arr
    FROM jsonb_array_elements_text(v_given) WITH ORDINALITY AS x(value,ord);
   END IF;
   v_row_points:=CASE WHEN COALESCE(cardinality(v_correct),0)>0 THEN GREATEST(COALESCE(v_q.points,0),0)::numeric/cardinality(v_correct) ELSE 0 END;
   FOR i IN 1..COALESCE(cardinality(v_correct),0) LOOP
    IF i<=COALESCE(cardinality(v_given_arr),0) AND v_given_arr[i]=v_correct[i] THEN v_earned:=v_earned+v_row_points; END IF;
   END LOOP;
  ELSE
   v_total:=v_total+GREATEST(COALESCE(v_q.points,0),0);
   v_given_arr:=ARRAY[]::integer[];
   IF jsonb_typeof(v_given)='array' THEN
    SELECT COALESCE(array_agg(value::integer ORDER BY value::integer),ARRAY[]::integer[]) INTO v_given_arr FROM jsonb_array_elements_text(v_given);
   ELSIF jsonb_typeof(v_given)='number' THEN v_given_arr:=ARRAY[(v_given #>> '{}')::integer]; END IF;
   IF v_q.question_type='multiple' THEN
    SELECT COALESCE(array_agg(x ORDER BY x),ARRAY[]::integer[]) INTO v_correct FROM (SELECT DISTINCT unnest(v_correct) x)t;
    SELECT COALESCE(array_agg(x ORDER BY x),ARRAY[]::integer[]) INTO v_given_arr FROM (SELECT DISTINCT unnest(v_given_arr) x)t;
    v_is_correct:=cardinality(v_correct)>0 AND v_given_arr=v_correct;
   ELSE v_is_correct:=cardinality(v_correct)>0 AND cardinality(v_given_arr)=1 AND v_given_arr[1]=v_correct[1]; END IF;
   IF v_is_correct THEN v_earned:=v_earned+GREATEST(COALESCE(v_q.points,0),0); END IF;
  END IF;
 END LOOP;
 v_score:=CASE WHEN v_total>0 THEN ROUND((v_earned/v_total)*100,2) ELSE 0 END;
 UPDATE public.attempts SET responses=COALESCE(p_responses,'{}'::jsonb),submitted_at=now(),score=v_score WHERE id=p_attempt_id;
END; $$;
REVOKE ALL ON FUNCTION public.cbt_submit_exam(uuid,jsonb) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_submit_exam(uuid,jsonb) TO authenticated;

-- RLS tetap harus memastikan siswa hanya dapat membaca/mengubah attempt miliknya
-- dan hanya guru pemilik ujian dapat mengelola soal. Hak kolom di bawah ini
-- mencegah pembacaan score dan kunci jawaban secara langsung melalui PostgREST.


-- RPC hasil ujian: hanya pemilik ujian (guru pembuat) yang dapat membaca nilai.
CREATE OR REPLACE FUNCTION public.cbt_teacher_results(p_exam_id uuid DEFAULT NULL)
RETURNS TABLE(
  id uuid, exam_id uuid, student_id uuid,
  started_at timestamptz, submitted_at timestamptz, score numeric
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  IF auth.uid() IS NULL THEN RAISE EXCEPTION 'Harus login'; END IF;
  RETURN QUERY
  SELECT a.id,a.exam_id,a.student_id,a.started_at,a.submitted_at,a.score
  FROM public.attempts a
  JOIN public.exams e ON e.id=a.exam_id
  WHERE e.created_by=auth.uid()
    AND (p_exam_id IS NULL OR a.exam_id=p_exam_id)
  ORDER BY a.started_at DESC;
END;
$$;
REVOKE ALL ON FUNCTION public.cbt_teacher_results(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_teacher_results(uuid) TO authenticated;

-- Batasi hak akses tabel attempts: siswa hanya dapat membaca kolom non-nilai
-- dan menyimpan responses. Nilai hanya keluar melalui RPC guru di atas.
REVOKE SELECT, INSERT, UPDATE ON TABLE public.attempts FROM PUBLIC, anon, authenticated;
GRANT SELECT (id, exam_id, student_id, started_at, submitted_at, responses)
  ON TABLE public.attempts TO authenticated;
GRANT INSERT (exam_id, student_id, started_at)
  ON TABLE public.attempts TO authenticated;
GRANT UPDATE (responses)
  ON TABLE public.attempts TO authenticated;


-- Kunci jawaban hanya dapat dibaca guru pemilik ujian melalui RPC.
CREATE OR REPLACE FUNCTION public.cbt_teacher_answer_key(p_question_id uuid)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE v_result jsonb;
BEGIN
  IF auth.uid() IS NULL THEN RAISE EXCEPTION 'Harus login'; END IF;
  SELECT jsonb_build_object(
    'question_id', ak.question_id,
    'correct_option', ak.correct_option,
    'correct_options', ak.correct_options
  ) INTO v_result
  FROM public.answer_keys ak
  JOIN public.questions q ON q.id=ak.question_id
  JOIN public.exams e ON e.id=q.exam_id
  WHERE ak.question_id=p_question_id AND e.created_by=auth.uid();
  RETURN v_result;
END;
$$;
REVOKE ALL ON FUNCTION public.cbt_teacher_answer_key(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_teacher_answer_key(uuid) TO authenticated;

REVOKE SELECT ON TABLE public.answer_keys FROM PUBLIC, anon, authenticated;


-- HAPUS UJIAN DARI DASHBOARD GURU SECARA AMAN.
-- Menghapus data turunan ujian dalam satu transaksi, hanya untuk pemilik ujian.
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

  -- Hapus tabel anak yang memiliki exam_id jika tabel tersebut tersedia.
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

  -- Kunci jawaban terkait soal harus dihapus sebelum soal.
  DELETE FROM public.answer_keys ak
  USING public.questions q
  WHERE ak.question_id=q.id AND q.exam_id=p_exam_id;

  DELETE FROM public.questions WHERE exam_id=p_exam_id;
  DELETE FROM public.exams WHERE id=p_exam_id;
END;
$$;

REVOKE ALL ON FUNCTION public.cbt_delete_exam(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.cbt_delete_exam(uuid) TO authenticated;
