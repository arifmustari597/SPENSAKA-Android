-- Tambahan jenis soal Benar/Salah Tabel untuk SPENSAKA CBT
-- Jalankan di Supabase SQL Editor setelah backup database.
ALTER TABLE public.questions DROP CONSTRAINT IF EXISTS questions_question_type_check;
ALTER TABLE public.questions ADD CONSTRAINT questions_question_type_check
 CHECK (question_type IN ('single','multiple','true_false','true_false_table'));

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
