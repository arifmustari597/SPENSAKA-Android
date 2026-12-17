-- PEMBATASAN MAKSIMAL 3 PERCOBAAN UJIAN PER SISWA PER MATA PELAJARAN
-- Jalankan SEKALI di Supabase SQL Editor setelah backup database.
-- Penghitung dimulai sejak SQL ini dipasang; riwayat attempts lama tidak dihitung.
-- Reset penghitung tidak menghapus attempts, jawaban, atau nilai.

CREATE TABLE IF NOT EXISTS public.cbt_subject_login_counters (
  student_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  subject_key text NOT NULL,
  subject_label text NOT NULL,
  login_count integer NOT NULL DEFAULT 0 CHECK (login_count >= 0),
  updated_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (student_id, subject_key)
);
ALTER TABLE public.cbt_subject_login_counters ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.cbt_subject_login_counters FROM PUBLIC, anon, authenticated;

CREATE OR REPLACE FUNCTION public.cbt_enforce_three_attempts_per_subject()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_subject text;
  v_key text;
  v_count integer;
BEGIN
  IF auth.uid() IS NULL OR auth.uid() IS DISTINCT FROM NEW.student_id THEN
    RAISE EXCEPTION 'Tidak memiliki akses untuk memulai percobaan siswa lain.';
  END IF;

  SELECT COALESCE(NULLIF(btrim(e.subject), ''), NULLIF(btrim(e.title), ''), 'Tanpa Mata Pelajaran')
    INTO v_subject
  FROM public.exams e
  WHERE e.id = NEW.exam_id;

  IF v_subject IS NULL THEN
    RAISE EXCEPTION 'Data ujian tidak ditemukan.';
  END IF;

  v_key := lower(regexp_replace(btrim(v_subject), '\s+', ' ', 'g'));

  -- Kunci per siswa dan mata pelajaran agar dua permintaan bersamaan
  -- tidak dapat melewati batas tiga percobaan.
  PERFORM pg_advisory_xact_lock(hashtextextended(NEW.student_id::text || ':' || v_key, 0));

  INSERT INTO public.cbt_subject_login_counters(student_id, subject_key, subject_label, login_count, updated_at)
  VALUES (NEW.student_id, v_key, v_subject, 1, now())
  ON CONFLICT (student_id, subject_key)
  DO UPDATE SET login_count = public.cbt_subject_login_counters.login_count + 1,
                subject_label = EXCLUDED.subject_label,
                updated_at = now()
  RETURNING login_count INTO v_count;

  IF v_count > 3 THEN
    RAISE EXCEPTION 'Batas maksimal 3 kali untuk mata pelajaran % sudah tercapai. Silakan hubungi guru untuk membuka kembali akses.', v_subject;
  END IF;

  RETURN NEW;
END;
$$;
REVOKE ALL ON FUNCTION public.cbt_enforce_three_attempts_per_subject() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS cbt_limit_three_attempts_per_subject ON public.attempts;
CREATE TRIGGER cbt_limit_three_attempts_per_subject
BEFORE INSERT ON public.attempts
FOR EACH ROW
EXECUTE FUNCTION public.cbt_enforce_three_attempts_per_subject();

-- Guru hanya dapat mereset penghitung siswa untuk mata pelajaran dari ujian
-- yang dimilikinya. Data attempts/jawaban/nilai tidak disentuh.
CREATE OR REPLACE FUNCTION public.cbt_teacher_reset_subject_login(p_exam_id uuid, p_student_id uuid)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_owner uuid;
  v_subject text;
  v_key text;
BEGIN
  IF auth.uid() IS NULL THEN
    RAISE EXCEPTION 'Harus login sebagai guru.';
  END IF;

  SELECT e.created_by,
         COALESCE(NULLIF(btrim(e.subject), ''), NULLIF(btrim(e.title), ''), 'Tanpa Mata Pelajaran')
    INTO v_owner, v_subject
  FROM public.exams e
  WHERE e.id = p_exam_id;

  IF v_owner IS NULL THEN
    RAISE EXCEPTION 'Ujian tidak ditemukan.';
  END IF;
  IF v_owner IS DISTINCT FROM auth.uid() THEN
    RAISE EXCEPTION 'Tidak memiliki akses untuk mereset ujian ini.';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM public.profiles p WHERE p.id = p_student_id) THEN
    RAISE EXCEPTION 'Data siswa tidak ditemukan.';
  END IF;

  v_key := lower(regexp_replace(btrim(v_subject), '\s+', ' ', 'g'));
  PERFORM pg_advisory_xact_lock(hashtextextended(p_student_id::text || ':' || v_key, 0));
  DELETE FROM public.cbt_subject_login_counters
  WHERE student_id = p_student_id AND subject_key = v_key;
END;
$$;
REVOKE ALL ON FUNCTION public.cbt_teacher_reset_subject_login(uuid, uuid) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.cbt_teacher_reset_subject_login(uuid, uuid) TO authenticated;

-- Catatan: penghitung berlaku lintas semua ujian yang memiliki nama mata
-- pelajaran sama untuk siswa yang sama, bukan tiga kali per ID ujian.
