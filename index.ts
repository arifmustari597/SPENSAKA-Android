// Supabase Edge Function: import-google-form
// Secrets required: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, CBT_IMPORT_TOKEN
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-import-token", "Access-Control-Allow-Methods": "POST, OPTIONS" };
Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return new Response(JSON.stringify({ error: "Gunakan POST" }), { status: 405, headers: { ...cors, "Content-Type": "application/json" } });
  try {
    const token = Deno.env.get("CBT_IMPORT_TOKEN");
    if (!token || req.headers.get("x-import-token") !== token) throw new Error("Token impor tidak cocok. Periksa CBT_IMPORT_TOKEN di Supabase dan Apps Script.");
    const body = await req.json();
    if (!body.exam_id || !Array.isArray(body.questions) || !body.questions.length) throw new Error("exam_id atau daftar soal kosong.");
    if (body.questions.length > 300) throw new Error("Maksimal 300 soal per sekali impor.");
    const supabase = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
    const { data: exam, error: examErr } = await supabase.from("exams").select("id,title").eq("id", body.exam_id).maybeSingle();
    if (examErr) throw examErr;
    if (!exam) throw new Error("Ujian tujuan tidak ditemukan.");
    let imported = 0, skipped = 0;
    for (const q of body.questions) {
      const text = String(q.question_text || "").trim();
      const options = Array.isArray(q.options) ? q.options.map((x: unknown) => String(x).trim()) : [];
      const keys = Array.isArray(q.correct_options) ? [...new Set(q.correct_options.map((x: unknown) => Number(x)).filter((x: number) => Number.isInteger(x) && x >= 0 && x < options.length))] : [];
      if (!text || options.length < 2 || !keys.length) { skipped++; continue; }
      const type = q.question_type === "multiple" ? "multiple" : "single";
      const points = Math.max(0, Number(q.points) || 1);
      const { data: inserted, error: qErr } = await supabase.from("questions").insert({ exam_id: body.exam_id, question_text: text, options, points, question_type: type, option_image_urls: [] }).select("id").single();
      if (qErr) throw qErr;
      const keyPayload = type === "multiple" ? { question_id: inserted.id, correct_option: keys[0], correct_options: keys } : { question_id: inserted.id, correct_option: keys[0], correct_options: [keys[0]] };
      const { error: keyErr } = await supabase.from("answer_keys").insert(keyPayload);
      if (keyErr) {
        await supabase.from("questions").delete().eq("id", inserted.id);
        throw keyErr;
      }
      imported++;
    }
    return new Response(JSON.stringify({ ok: true, exam: exam.title, imported, skipped, message: `Impor selesai: ${imported} soal masuk, ${skipped} dilewati.` }), { headers: { ...cors, "Content-Type": "application/json" } });
  } catch (e) {
    return new Response(JSON.stringify({ ok: false, error: e?.message || String(e) }), { status: 400, headers: { ...cors, "Content-Type": "application/json" } });
  }
});
