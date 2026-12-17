-- Tambahkan jenjang pada ujian CBT SPENSAKA. Jalankan sekali di Supabase SQL Editor.
-- Nilai yang diizinkan: 7, 8, atau 9. Ujian lama tetap NULL dan tetap terlihat untuk semua jenjang sampai diedit guru.
ALTER TABLE public.exams ADD COLUMN IF NOT EXISTS grade_level smallint;
ALTER TABLE public.exams DROP CONSTRAINT IF EXISTS exams_grade_level_check;
ALTER TABLE public.exams ADD CONSTRAINT exams_grade_level_check CHECK (grade_level IS NULL OR grade_level IN (7,8,9));
