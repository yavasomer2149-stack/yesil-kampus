/**
 * Yeşil Kampüs API — Cloudflare Workers + D1.
 * Android uygulamasının kullandığı uç noktaların birebir aynısı (bkz. ../server, Ktor sürümü).
 */
import webApp from "./web.html";

export interface Env {
  DB: D1Database;
  JWT_SECRET: string;
  ADMIN_EMAIL?: string;
  ADMIN_PASSWORD?: string;
}

// ---------------------------------------------------------------- yardımcılar

class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}
const badRequest = (m: string) => new ApiError(400, m);
const forbidden = (m = "Bu alan yalnızca yöneticiler içindir") => new ApiError(403, m);

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
  "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
};

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", ...CORS },
  });
}

const round3 = (v: number) => Math.round(v * 1000) / 1000;

/** Türkiye saatine göre bugünün tarihi (YYYY-MM-DD). */
function today(): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Europe/Istanbul" }).format(new Date());
}
function addDays(date: string, n: number): string {
  const d = new Date(date + "T00:00:00Z");
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
}
function isValidDate(s: unknown): s is string {
  if (typeof s !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(s)) return false;
  const d = new Date(s + "T00:00:00Z");
  return !isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
}

async function body<T>(req: Request): Promise<T> {
  try {
    const b = await req.json();
    if (b === null || typeof b !== "object") throw new Error();
    return b as T;
  } catch {
    throw badRequest("Geçersiz istek");
  }
}
const str = (v: unknown) => (typeof v === "string" ? v : "");
const num = (v: unknown) => (typeof v === "number" ? v : NaN);

// ---------------------------------------------------------------- şifre ve JWT

const enc = new TextEncoder();
const b64url = (buf: ArrayBuffer | Uint8Array) =>
  btoa(String.fromCharCode(...new Uint8Array(buf))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const fromB64url = (s: string) =>
  Uint8Array.from(atob(s.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((s.length + 3) % 4)), (c) => c.charCodeAt(0));
const hex = (buf: ArrayBuffer | Uint8Array) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
const fromHex = (h: string) => new Uint8Array(h.match(/../g)!.map((x) => parseInt(x, 16)));

const PBKDF2_ITER = 30000;

async function pbkdf2(password: string, salt: Uint8Array, iter: number): Promise<ArrayBuffer> {
  const key = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveBits"]);
  return crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: iter }, key, 256);
}
async function hashPassword(password: string): Promise<string> {
  const salt = crypto.getRandomValues(new Uint8Array(16));
  return `pbkdf2$${PBKDF2_ITER}$${hex(salt)}$${hex(await pbkdf2(password, salt, PBKDF2_ITER))}`;
}
async function checkPassword(password: string, stored: string): Promise<boolean> {
  const [kind, iter, salt, hash] = stored.split("$");
  if (kind !== "pbkdf2") return false;
  const got = new Uint8Array(await pbkdf2(password, fromHex(salt), Number(iter)));
  const want = fromHex(hash);
  if (got.length !== want.length) return false;
  let diff = 0;
  for (let i = 0; i < got.length; i++) diff |= got[i] ^ want[i];
  return diff === 0;
}

const JWT_DAYS = 30;
async function hmacKey(secret: string) {
  return crypto.subtle.importKey("raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign", "verify"]);
}
async function signToken(env: Env, uid: number, role: string): Promise<string> {
  const head = b64url(enc.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const payload = b64url(enc.encode(JSON.stringify({
    iss: "yesilkampus", uid, role, exp: Math.floor(Date.now() / 1000) + JWT_DAYS * 86400,
  })));
  const sig = await crypto.subtle.sign("HMAC", await hmacKey(env.JWT_SECRET), enc.encode(`${head}.${payload}`));
  return `${head}.${payload}.${b64url(sig)}`;
}
async function verifyToken(env: Env, req: Request): Promise<number> {
  const expired = new ApiError(401, "Oturum süresi doldu, lütfen tekrar giriş yapın");
  const auth = req.headers.get("Authorization") ?? "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  const parts = token.split(".");
  if (parts.length !== 3) throw expired;
  try {
    const ok = await crypto.subtle.verify("HMAC", await hmacKey(env.JWT_SECRET), fromB64url(parts[2]), enc.encode(`${parts[0]}.${parts[1]}`));
    if (!ok) throw expired;
    const p = JSON.parse(new TextDecoder().decode(fromB64url(parts[1])));
    if (p.iss !== "yesilkampus" || typeof p.uid !== "number" || p.exp < Date.now() / 1000) throw expired;
    return p.uid;
  } catch {
    throw expired;
  }
}

// ---------------------------------------------------------------- veritabanı

let seeded = false;
/** İlk istekte ana yönetici hesabını (yoksa) gizli değişkenlerden oluşturur. */
async function ensureAdmin(env: Env) {
  if (seeded || !env.ADMIN_EMAIL || !env.ADMIN_PASSWORD) return;
  const email = env.ADMIN_EMAIL.trim().toLowerCase();
  const exists = await env.DB.prepare("SELECT 1 FROM users WHERE email = ?").bind(email).first();
  if (!exists) {
    await env.DB.prepare(
      "INSERT OR IGNORE INTO users (email, password_hash, full_name, role, habits, created_at) VALUES (?, ?, 'Sistem Yöneticisi', 'ADMIN', '{}', ?)",
    ).bind(email, await hashPassword(env.ADMIN_PASSWORD), new Date().toISOString()).run();
  }
  seeded = true;
}

function parseHabits(raw: string | null): Record<string, string> {
  try {
    const h = JSON.parse(raw ?? "{}");
    return h && typeof h === "object" ? h : {};
  } catch {
    return {};
  }
}

type UserRow = {
  id: number; email: string; full_name: string; university_id: number | null; university_name: string | null;
  faculty: string | null; role: string; habits: string; password_hash?: string;
};

async function loadUser(env: Env, uid: number) {
  const r = await env.DB.prepare(
    `SELECT u.*, un.name AS university_name FROM users u LEFT JOIN universities un ON un.id = u.university_id WHERE u.id = ?`,
  ).bind(uid).first<UserRow>();
  if (!r) return null;
  const habits = parseHabits(r.habits);
  return {
    id: r.id,
    email: r.email,
    fullName: r.full_name,
    universityId: r.university_id,
    universityName: r.university_name,
    faculty: r.faculty,
    role: r.role,
    habits,
    onboarded: Object.keys(habits).length > 0,
  };
}

type ActivityRow = {
  id: number; code: string; category: string; name: string; unit: string; factor_kg: number; emoji: string;
  step: number; habit_key: string | null; habit_values: string | null;
};
const toActivity = (a: ActivityRow) => ({
  code: a.code,
  category: a.category,
  name: a.name,
  unit: a.unit,
  factorKg: a.factor_kg,
  emoji: a.emoji,
  step: a.step,
  habitKey: a.habit_key,
  habitValues: (a.habit_values ?? "").split(",").map((s) => s.trim()).filter(Boolean),
});

const trCompare = (a: string, b: string) => a.localeCompare(b, "tr");

// ---------------------------------------------------------------- herkese açık

const EMAIL_RE = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

async function universities(env: Env) {
  const { results } = await env.DB.prepare("SELECT id, name, city FROM universities").all<{ id: number; name: string; city: string }>();
  return results.sort((a, b) => trCompare(a.name, b.name));
}

async function activities(env: Env) {
  const { results } = await env.DB.prepare("SELECT * FROM activities ORDER BY sort_order").all<ActivityRow>();
  return results.map(toActivity);
}

async function register(env: Env, req: Request) {
  const b = await body<Record<string, unknown>>(req);
  const email = str(b.email).trim().toLowerCase();
  const fullName = str(b.fullName).trim();
  const password = str(b.password);
  const universityId = num(b.universityId);
  if (!EMAIL_RE.test(email)) throw badRequest("Geçerli bir e-posta adresi girin");
  if (password.length < 6) throw badRequest("Şifre en az 6 karakter olmalı");
  if (fullName.length < 2) throw badRequest("Ad soyad gerekli");
  if (!(await env.DB.prepare("SELECT 1 FROM universities WHERE id = ?").bind(universityId).first())) {
    throw badRequest("Üniversite bulunamadı");
  }
  if (await env.DB.prepare("SELECT 1 FROM users WHERE email = ?").bind(email).first()) {
    throw new ApiError(409, "Bu e-posta ile zaten bir hesap var");
  }
  const faculty = str(b.faculty).trim() || null;
  const res = await env.DB.prepare(
    "INSERT INTO users (email, password_hash, full_name, university_id, faculty, role, habits, created_at) VALUES (?, ?, ?, ?, ?, 'USER', '{}', ?)",
  ).bind(email, await hashPassword(password), fullName, universityId, faculty, new Date().toISOString()).run();
  const user = (await loadUser(env, Number(res.meta.last_row_id)))!;
  return json({ token: await signToken(env, user.id, user.role), user }, 201);
}

async function login(env: Env, req: Request) {
  const b = await body<Record<string, unknown>>(req);
  const email = str(b.email).trim().toLowerCase();
  const row = await env.DB.prepare("SELECT id, password_hash FROM users WHERE email = ?").bind(email).first<{ id: number; password_hash: string }>();
  if (!row || !(await checkPassword(str(b.password), row.password_hash))) {
    throw new ApiError(401, "E-posta veya şifre hatalı");
  }
  const user = (await loadUser(env, row.id))!;
  return json({ token: await signToken(env, user.id, user.role), user });
}

// ---------------------------------------------------------------- kullanıcı

async function me(env: Env, uid: number) {
  const user = await loadUser(env, uid);
  if (!user) throw new ApiError(401, "Kullanıcı bulunamadı");
  return user;
}

async function putHabits(env: Env, uid: number, req: Request) {
  const b = await body<{ habits?: Record<string, unknown> }>(req);
  const habits = b.habits && typeof b.habits === "object" ? b.habits : {};
  if (Object.keys(habits).length === 0) throw badRequest("En az bir soruyu cevaplayın");
  const cleaned: Record<string, string> = {};
  for (const [k, v] of Object.entries(habits)) if (k.length <= 40) cleaned[k] = String(v).slice(0, 40);
  await env.DB.prepare("UPDATE users SET habits = ? WHERE id = ?").bind(JSON.stringify(cleaned), uid).run();
  return me(env, uid);
}

const periodDays = (url: URL, def: number) => {
  const n = parseInt(url.searchParams.get("days") ?? "", 10);
  return Math.min(365, Math.max(1, isNaN(n) ? def : n));
};

function dailySeries(start: string, days: number, map: Map<string, number>) {
  return Array.from({ length: days }, (_, i) => {
    const d = addDays(start, i);
    return { date: d, kg: round3(map.get(d) ?? 0) };
  });
}

async function myStats(env: Env, uid: number, url: URL) {
  const days = periodDays(url, 7);
  const end = today();
  const start = addDays(end, -(days - 1));
  const daily = await env.DB.prepare(
    "SELECT entry_date AS d, SUM(co2_kg) AS kg FROM entries WHERE user_id = ? AND entry_date BETWEEN ? AND ? GROUP BY entry_date",
  ).bind(uid, start, end).all<{ d: string; kg: number }>();
  const dailyMap = new Map(daily.results.map((r) => [r.d, r.kg ?? 0]));
  const series = dailySeries(start, days, dailyMap);

  const cats = await env.DB.prepare(
    `SELECT a.category AS category, SUM(e.co2_kg) AS kg FROM entries e JOIN activities a ON a.id = e.activity_id
     WHERE e.user_id = ? AND e.entry_date BETWEEN ? AND ? GROUP BY a.category`,
  ).bind(uid, start, end).all<{ category: string; kg: number }>();
  const byCategory = cats.results.map((c) => ({ category: c.category, kg: round3(c.kg ?? 0) })).sort((a, b) => b.kg - a.kg);

  const u = await env.DB.prepare("SELECT university_id FROM users WHERE id = ?").bind(uid).first<{ university_id: number | null }>();
  let uniAvg: number | null = null;
  if (u?.university_id != null) {
    const r = await env.DB.prepare(
      `SELECT AVG(t) AS avg, COUNT(*) AS n FROM (
         SELECT SUM(e.co2_kg) AS t FROM entries e JOIN users u ON u.id = e.user_id
         WHERE u.university_id = ? AND e.entry_date BETWEEN ? AND ? GROUP BY e.user_id, e.entry_date)`,
    ).bind(u.university_id, start, end).first<{ avg: number | null; n: number }>();
    uniAvg = r && r.n > 0 && r.avg != null ? round3(r.avg) : null;
  }

  const periodKg = series.reduce((s, d) => s + d.kg, 0);
  const activeDays = series.filter((d) => dailyMap.has(d.date)).length;
  return {
    days,
    todayKg: round3(dailyMap.get(end) ?? 0),
    periodKg: round3(periodKg),
    dailyAvgKg: activeDays === 0 ? 0 : round3(periodKg / activeDays),
    daily: series,
    byCategory,
    universityDailyAvgKg: uniAvg,
  };
}

// ---------------------------------------------------------------- seri ve rozetler

type DayLog = { date: string; quantities: Record<string, number>; totalKg: number };
const PLASTIC = ["plastic_bottle", "plastic_bag", "paper_cup"];

class Tracker {
  best = 0;
  earnedOn: string | null = null;
  constructor(public target: number) {}
  update(v: number, date: string) {
    if (v > this.best) this.best = v;
    if (this.earnedOn === null && v >= this.target) this.earnedOn = date;
  }
}
const fmtNum = (v: number) => (v % 1 === 0 ? String(v) : v.toFixed(1));

function computeAchievements(days: DayLog[], habits: Record<string, string>, todayStr: string) {
  const sorted = [...days].sort((a, b) => (a.date < b.date ? -1 : 1));
  const t = {
    first: new Tracker(1), streak: new Tracker(7), streak30: new Tracker(30), smoke: new Tracker(7),
    plastic: new Tracker(7), green: new Tracker(50), recycle: new Tracker(50), low: new Tracker(5),
  };
  let prev: string | null = null;
  let run = 0, smokeRun = 0, plasticRun = 0, walk = 0, recycled = 0, low = 0;
  sorted.forEach((day, i) => {
    const consecutive = prev !== null && addDays(prev, 1) === day.date;
    run = consecutive ? run + 1 : 1;
    const q = (c: string) => day.quantities[c] ?? 0;
    smokeRun = q("cigarette") !== 0 ? 0 : consecutive ? smokeRun + 1 : 1;
    plasticRun = !PLASTIC.every((c) => q(c) === 0) ? 0 : consecutive ? plasticRun + 1 : 1;
    walk += q("walk_km");
    recycled += q("recycled_item");
    if (day.totalKg < 2) low++;
    t.first.update(i + 1, day.date);
    t.streak.update(run, day.date);
    t.streak30.update(run, day.date);
    t.smoke.update(smokeRun, day.date);
    t.plastic.update(plasticRun, day.date);
    t.green.update(walk, day.date);
    t.recycle.update(recycled, day.date);
    t.low.update(low, day.date);
    prev = day.date;
  });

  const dates = new Set(sorted.map((d) => d.date));
  const loggedToday = dates.has(todayStr);
  let cursor = loggedToday ? todayStr : addDays(todayStr, -1);
  let current = 0;
  while (dates.has(cursor)) {
    current++;
    cursor = addDays(cursor, -1);
  }

  const badge = (code: string, emoji: string, title: string, description: string, tr: Tracker, unit: string) => ({
    code, emoji, title, description,
    earned: tr.earnedOn !== null,
    earnedOn: tr.earnedOn,
    progress: Math.min(tr.best / tr.target, 1),
    progressText: `${fmtNum(Math.min(tr.best, tr.target))}/${fmtNum(tr.target)} ${unit}`,
  });
  const badges = [
    badge("first_step", "🌱", "İlk adım", "İlk kaydını gir", t.first, "gün"),
    badge("streak_7", "🔥", "Bir hafta seri", "7 gün üst üste kayıt gir", t.streak, "gün"),
    badge("streak_30", "🏆", "30 günlük seri", "30 gün üst üste kayıt gir", t.streak30, "gün"),
    ...(habits.smoking === "yes"
      ? [badge("smoke_free_7", "🚭", "Bir hafta sigarasız", "7 gün üst üste sigarasız gün kaydet", t.smoke, "gün")]
      : []),
    badge("plastic_free_7", "🌊", "Plastiksiz hafta", "7 gün üst üste pet şişe, poşet ve karton bardak kullanma", t.plastic, "gün"),
    badge("green_commuter", "🚲", "Yeşil ulaşım", "Toplam 50 km yürü ya da bisiklet sür", t.green, "km"),
    badge("recycler", "♻️", "Geri dönüşüm kahramanı", "50 atığı geri dönüşüme at", t.recycle, "adet"),
    badge("low_carbon_5", "🍃", "Düşük karbon", "5 gün 2 kg CO₂e'nin altında kal", t.low, "gün"),
  ];
  return { currentStreak: current, longestStreak: t.streak.best, loggedDays: sorted.length, loggedToday, badges };
}

async function achievements(env: Env, uid: number) {
  const u = await env.DB.prepare("SELECT habits FROM users WHERE id = ?").bind(uid).first<{ habits: string }>();
  if (!u) throw new ApiError(401, "Kullanıcı bulunamadı");
  const { results } = await env.DB.prepare(
    "SELECT e.entry_date AS d, a.code AS code, e.quantity AS q, e.co2_kg AS kg FROM entries e JOIN activities a ON a.id = e.activity_id WHERE e.user_id = ?",
  ).bind(uid).all<{ d: string; code: string; q: number; kg: number }>();
  const byDay = new Map<string, DayLog>();
  for (const r of results) {
    const day = byDay.get(r.d) ?? { date: r.d, quantities: {}, totalKg: 0 };
    day.quantities[r.code] = r.q;
    day.totalKg += r.kg;
    byDay.set(r.d, day);
  }
  return computeAchievements([...byDay.values()], parseHabits(u.habits), today());
}

// ---------------------------------------------------------------- günlük kayıtlar

const EDITABLE_DAYS = 30;
function checkDate(raw: unknown): string {
  if (!isValidDate(raw)) throw badRequest("Tarih YYYY-AA-GG biçiminde olmalı");
  const now = today();
  if (raw > now) throw badRequest("Gelecek bir tarihe kayıt girilemez");
  if (raw < addDays(now, -EDITABLE_DAYS)) throw badRequest(`En fazla ${EDITABLE_DAYS} gün öncesi düzenlenebilir`);
  return raw;
}

async function dayEntries(env: Env, uid: number, date: string) {
  const { results } = await env.DB.prepare(
    "SELECT a.code AS code, e.quantity AS q, e.co2_kg AS kg FROM entries e JOIN activities a ON a.id = e.activity_id WHERE e.user_id = ? AND e.entry_date = ? ORDER BY a.sort_order",
  ).bind(uid, date).all<{ code: string; q: number; kg: number }>();
  const entries = results.map((r) => ({ activityCode: r.code, quantity: r.q, co2Kg: round3(r.kg) }));
  return { date, entries, totalKg: round3(entries.reduce((s, e) => s + e.co2Kg, 0)) };
}

async function putEntry(env: Env, uid: number, req: Request) {
  const b = await body<Record<string, unknown>>(req);
  const date = checkDate(b.date);
  const quantity = num(b.quantity);
  if (isNaN(quantity) || quantity < 0 || quantity > 10000) throw badRequest("Miktar 0 ile 10.000 arasında olmalı");
  const code = str(b.activityCode);
  const act = await env.DB.prepare("SELECT id, factor_kg FROM activities WHERE code = ?").bind(code).first<{ id: number; factor_kg: number }>();
  if (!act) throw badRequest(`Bilinmeyen aktivite: ${code}`);
  if (quantity === 0) {
    await env.DB.prepare("DELETE FROM entries WHERE user_id = ? AND activity_id = ? AND entry_date = ?").bind(uid, act.id, date).run();
  } else {
    await env.DB.prepare(
      `INSERT INTO entries (user_id, activity_id, entry_date, quantity, co2_kg, updated_at) VALUES (?, ?, ?, ?, ?, ?)
       ON CONFLICT (user_id, activity_id, entry_date) DO UPDATE SET quantity = excluded.quantity, co2_kg = excluded.co2_kg, updated_at = excluded.updated_at`,
    ).bind(uid, act.id, date, quantity, quantity * act.factor_kg, new Date().toISOString()).run();
  }
  return dayEntries(env, uid, date);
}

// ---------------------------------------------------------------- yönetim

/** null = ana yönetici (tüm üniversiteler); sayı = yalnızca o üniversite. */
async function adminScope(env: Env, uid: number): Promise<number | null> {
  const u = await env.DB.prepare("SELECT role, university_id FROM users WHERE id = ?").bind(uid).first<{ role: string; university_id: number | null }>();
  if (!u) throw forbidden();
  if (u.role === "ADMIN") return null;
  if (u.role === "UNI_ADMIN" && u.university_id != null) return u.university_id;
  throw forbidden();
}
async function requireSuper(env: Env, uid: number) {
  if ((await adminScope(env, uid)) !== null) throw forbidden("Bu işlem yalnızca ana yönetici içindir");
}

async function universitySummaries(env: Env, start: string, end: string, onlyId: number | null) {
  const f = onlyId === null ? "" : " AND u.university_id = ?";
  const args = onlyId === null ? [] : [onlyId];
  const totals = await env.DB.prepare(
    `SELECT u.university_id AS id, SUM(e.co2_kg) AS kg, COUNT(DISTINCT e.user_id) AS active
     FROM entries e JOIN users u ON u.id = e.user_id WHERE e.entry_date BETWEEN ? AND ?${f} GROUP BY u.university_id`,
  ).bind(start, end, ...args).all<{ id: number; kg: number; active: number }>();
  const regs = await env.DB.prepare(
    `SELECT u.university_id AS id, COUNT(*) AS n FROM users u WHERE u.role IN ('USER', 'UNI_ADMIN')${f} GROUP BY u.university_id`,
  ).bind(...args).all<{ id: number; n: number }>();
  const unis = onlyId === null
    ? (await env.DB.prepare("SELECT id, name, city FROM universities").all<{ id: number; name: string; city: string }>()).results
    : (await env.DB.prepare("SELECT id, name, city FROM universities WHERE id = ?").bind(onlyId).all<{ id: number; name: string; city: string }>()).results;
  const tMap = new Map(totals.results.map((r) => [r.id, r]));
  const rMap = new Map(regs.results.map((r) => [r.id, r.n]));
  return unis.map((u) => {
    const t = tMap.get(u.id);
    const kg = t?.kg ?? 0;
    const active = t?.active ?? 0;
    return {
      id: u.id, name: u.name, city: u.city,
      userCount: rMap.get(u.id) ?? 0,
      activeUsers: active,
      totalKg: round3(kg),
      perUserKg: active === 0 ? 0 : round3(kg / active),
    };
  }).sort((a, b) => b.totalKg - a.totalKg || b.userCount - a.userCount || trCompare(a.name, b.name));
}

async function overview(env: Env, uid: number, url: URL) {
  const scope = await adminScope(env, uid);
  const days = periodDays(url, 30);
  const end = today();
  const start = addDays(end, -(days - 1));
  const unis = await universitySummaries(env, start, end, scope);
  const f = scope === null ? "" : " AND u.university_id = ?";
  const cats = await env.DB.prepare(
    `SELECT a.category AS category, SUM(e.co2_kg) AS kg FROM entries e JOIN users u ON u.id = e.user_id JOIN activities a ON a.id = e.activity_id
     WHERE e.entry_date BETWEEN ? AND ?${f} GROUP BY a.category`,
  ).bind(start, end, ...(scope === null ? [] : [scope])).all<{ category: string; kg: number }>();
  return {
    days,
    totalKg: round3(unis.reduce((s, u) => s + u.totalKg, 0)),
    totalUsers: unis.reduce((s, u) => s + u.userCount, 0),
    activeUsers: unis.reduce((s, u) => s + u.activeUsers, 0),
    universities: unis,
    byCategory: cats.results.map((c) => ({ category: c.category, kg: round3(c.kg ?? 0) })).sort((a, b) => b.kg - a.kg),
  };
}

async function universityDetail(env: Env, uid: number, idRaw: string, url: URL) {
  const scope = await adminScope(env, uid);
  const uniId = parseInt(idRaw, 10);
  if (isNaN(uniId)) throw badRequest("Geçersiz üniversite");
  if (scope !== null && scope !== uniId) throw forbidden("Yalnızca kendi üniversitenizin verisini görebilirsiniz");
  const days = periodDays(url, 30);
  const end = today();
  const start = addDays(end, -(days - 1));
  const summary = (await universitySummaries(env, start, end, uniId))[0];
  if (!summary) throw new ApiError(404, "Üniversite bulunamadı");

  const base = `FROM entries e JOIN users u ON u.id = e.user_id JOIN activities a ON a.id = e.activity_id
                WHERE e.entry_date BETWEEN ? AND ? AND u.university_id = ?`;
  const [daily, cats, top, fac] = await env.DB.batch([
    env.DB.prepare(`SELECT e.entry_date AS d, SUM(e.co2_kg) AS kg ${base} GROUP BY e.entry_date`).bind(start, end, uniId),
    env.DB.prepare(`SELECT a.category AS category, SUM(e.co2_kg) AS kg ${base} GROUP BY a.category`).bind(start, end, uniId),
    env.DB.prepare(
      `SELECT a.code AS code, a.name AS name, a.emoji AS emoji, a.unit AS unit, SUM(e.quantity) AS q, SUM(e.co2_kg) AS kg ${base}
       GROUP BY a.code, a.name, a.emoji, a.unit ORDER BY kg DESC LIMIT 10`,
    ).bind(start, end, uniId),
    env.DB.prepare(`SELECT u.faculty AS faculty, SUM(e.co2_kg) AS kg, COUNT(DISTINCT e.user_id) AS n ${base} GROUP BY u.faculty`).bind(start, end, uniId),
  ]);
  type R = Record<string, any>;
  const dailyMap = new Map((daily.results as R[]).map((r) => [r.d as string, (r.kg as number) ?? 0]));
  return {
    days,
    university: summary,
    daily: dailySeries(start, days, dailyMap),
    byCategory: (cats.results as R[]).map((c) => ({ category: c.category, kg: round3(c.kg ?? 0) })).sort((a, b) => b.kg - a.kg),
    topActivities: (top.results as R[]).map((t) => ({
      code: t.code, name: t.name, emoji: t.emoji, unit: t.unit, quantity: round3(t.q ?? 0), kg: round3(t.kg ?? 0),
    })),
    byFaculty: (fac.results as R[]).map((f) => ({ faculty: f.faculty ?? "Belirtilmemiş", userCount: f.n, kg: round3(f.kg ?? 0) }))
      .sort((a, b) => b.kg - a.kg),
  };
}

async function addUniversity(env: Env, uid: number, req: Request) {
  await requireSuper(env, uid);
  const b = await body<Record<string, unknown>>(req);
  const name = str(b.name).trim();
  const city = str(b.city).trim();
  if (name.length < 3 || !city) throw badRequest("Üniversite adı ve şehir gerekli");
  if (await env.DB.prepare("SELECT 1 FROM universities WHERE name = ?").bind(name).first()) {
    throw new ApiError(409, "Bu üniversite zaten kayıtlı");
  }
  const res = await env.DB.prepare("INSERT INTO universities (name, city) VALUES (?, ?)").bind(name, city).run();
  return json({ id: Number(res.meta.last_row_id), name, city }, 201);
}

async function updateFactor(env: Env, uid: number, code: string, req: Request) {
  await requireSuper(env, uid);
  const b = await body<Record<string, unknown>>(req);
  const f = num(b.factorKg);
  if (isNaN(f) || f < -10 || f > 100) throw badRequest("Katsayı -10 ile 100 arasında olmalı");
  const res = await env.DB.prepare("UPDATE activities SET factor_kg = ? WHERE code = ?").bind(f, code).run();
  if (!res.meta.changes) throw new ApiError(404, "Aktivite bulunamadı");
  return toActivity((await env.DB.prepare("SELECT * FROM activities WHERE code = ?").bind(code).first<ActivityRow>())!);
}

const UNI_ADMIN_SQL = `SELECT u.id AS userId, u.email AS email, u.full_name AS fullName, u.university_id AS universityId, un.name AS universityName
  FROM users u JOIN universities un ON un.id = u.university_id WHERE u.role = 'UNI_ADMIN'`;

async function listUniAdmins(env: Env, uid: number) {
  await requireSuper(env, uid);
  const { results } = await env.DB.prepare(UNI_ADMIN_SQL).all<{ universityName: string; fullName: string }>();
  return results.sort((a, b) => trCompare(a.universityName, b.universityName) || trCompare(a.fullName, b.fullName));
}

async function addUniAdmin(env: Env, uid: number, req: Request) {
  await requireSuper(env, uid);
  const b = await body<Record<string, unknown>>(req);
  const email = str(b.email).trim().toLowerCase();
  const universityId = num(b.universityId);
  if (!(await env.DB.prepare("SELECT 1 FROM universities WHERE id = ?").bind(universityId).first())) {
    throw badRequest("Üniversite bulunamadı");
  }
  const user = await env.DB.prepare("SELECT id, role FROM users WHERE email = ?").bind(email).first<{ id: number; role: string }>();
  if (!user) throw new ApiError(404, "Bu e-postayla kayıtlı kullanıcı yok. Önce uygulamadan kayıt olmalı.");
  if (user.role === "ADMIN") throw badRequest("Ana yönetici, üniversite yöneticisi yapılamaz");
  await env.DB.prepare("UPDATE users SET role = 'UNI_ADMIN', university_id = ? WHERE id = ?").bind(universityId, user.id).run();
  return json(await env.DB.prepare(UNI_ADMIN_SQL + " AND u.id = ?").bind(user.id).first(), 201);
}

async function removeUniAdmin(env: Env, uid: number, idRaw: string) {
  await requireSuper(env, uid);
  const target = parseInt(idRaw, 10);
  if (isNaN(target)) throw badRequest("Geçersiz kullanıcı");
  const res = await env.DB.prepare("UPDATE users SET role = 'USER' WHERE id = ? AND role = 'UNI_ADMIN'").bind(target).run();
  if (!res.meta.changes) throw new ApiError(404, "Üniversite yöneticisi bulunamadı");
  return new Response(null, { status: 204, headers: CORS });
}

// ---------------------------------------------------------------- yönlendirme

async function route(req: Request, env: Env): Promise<Response> {
  const url = new URL(req.url);
  const path = url.pathname.replace(/\/+$/, "") || "/";
  const m = req.method;

  if (m === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (m === "GET" && (path === "/" || path === "/app")) {
    return new Response(webApp, { headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-cache" } });
  }
  if (m === "GET" && path === "/health") return json({ ok: true, service: "Yeşil Kampüs API", date: today() });

  await ensureAdmin(env);

  if (m === "GET" && path === "/universities") return json(await universities(env));
  if (m === "GET" && path === "/activities") return json(await activities(env));
  if (m === "POST" && path === "/auth/register") return register(env, req);
  if (m === "POST" && path === "/auth/login") return login(env, req);

  const uid = await verifyToken(env, req);

  if (m === "GET" && path === "/me") return json(await me(env, uid));
  if (m === "PUT" && path === "/me/habits") return json(await putHabits(env, uid, req));
  if (m === "GET" && path === "/me/stats") return json(await myStats(env, uid, url));
  if (m === "GET" && path === "/me/achievements") return json(await achievements(env, uid));
  if (m === "GET" && path === "/entries") return json(await dayEntries(env, uid, checkDate(url.searchParams.get("date"))));
  if (m === "PUT" && path === "/entries") return json(await putEntry(env, uid, req));

  if (m === "GET" && path === "/admin/overview") return json(await overview(env, uid, url));
  if (m === "POST" && path === "/admin/universities") return addUniversity(env, uid, req);
  if (m === "GET" && path === "/admin/uni-admins") return json(await listUniAdmins(env, uid));
  if (m === "POST" && path === "/admin/uni-admins") return addUniAdmin(env, uid, req);
  let mm: RegExpMatchArray | null;
  if (m === "GET" && (mm = path.match(/^\/admin\/universities\/([^/]+)$/))) return json(await universityDetail(env, uid, mm[1], url));
  if (m === "PUT" && (mm = path.match(/^\/admin\/activities\/([^/]+)$/))) return json(await updateFactor(env, uid, decodeURIComponent(mm[1]), req));
  if (m === "DELETE" && (mm = path.match(/^\/admin\/uni-admins\/([^/]+)$/))) return removeUniAdmin(env, uid, mm[1]);

  throw new ApiError(404, "Bulunamadı");
}

export default {
  async fetch(req: Request, env: Env): Promise<Response> {
    try {
      return await route(req, env);
    } catch (e) {
      if (e instanceof ApiError) return json({ error: e.message }, e.status);
      console.error("Beklenmeyen hata", e);
      return json({ error: "Sunucu hatası" }, 500);
    }
  },
};
