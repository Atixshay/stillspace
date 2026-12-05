import { useSyncExternalStore } from "react";
import { addDays, iso, monthKey, today } from "./date";
import type { MoodLevel } from "./moods";
import type { ThemeMode } from "./moodTheme";

export type PersonaId = "mentor" | "friend" | "sister";

export type MoodEntry = {
  level: MoodLevel;
  note: string;
  tags: string[];
  at: number;
};

export type JournalEntry = {
  id: string;
  at: number;
  title: string;
  body: string;
  mood: MoodLevel | null;
};

export type ChatMsg = {
  id: string;
  from: "ai" | "me";
  text: string;
  at: number;
};

export type Settings = {
  sound: boolean;
  volume: number;
  scene: string;
  voice: boolean;
  reduceMotion: boolean;
  theme: ThemeMode;
  useAi: boolean;
};

export type AiMemory = {
  quotes: Record<string, string>;
};

export type State = {
  v: 1;
  onboarded: boolean;
  name: string;
  pin: string | null;
  salt: string;
  moods: Record<string, MoodEntry>;
  journal: JournalEntry[];
  chats: Record<PersonaId, ChatMsg[]>;
  persona: PersonaId;
  settings: Settings;
  ai: AiMemory;
};

const KEY = "stillspace.v1";

export const defaultState = (): State => ({
  v: 1,
  onboarded: false,
  name: "",
  pin: null,
  salt: Math.random().toString(36).slice(2),
  moods: {},
  journal: [],
  chats: { mentor: [], friend: [], sister: [] },
  persona: "mentor",
  settings: {
    sound: true,
    volume: 0.32,
    scene: "lofi",
    voice: false,
    reduceMotion: false,
    theme: "light",
    useAi: true,
  },
  ai: { quotes: {} },
});

function load(): State {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return defaultState();
    const parsed = JSON.parse(raw) as Partial<State>;
    const base = defaultState();
    return {
      ...base,
      ...parsed,
      settings: { ...base.settings, ...(parsed.settings ?? {}) },
      chats: { ...base.chats, ...(parsed.chats ?? {}) },
      moods: parsed.moods ?? {},
      journal: parsed.journal ?? [],
      ai: { quotes: parsed.ai?.quotes ?? {} },
    };
  } catch {
    return defaultState();
  }
}

let state: State = load();
/** Volatile: the lock lasts for the session and is never written to disk. */
let unlocked = state.pin === null;
let listeners = new Set<() => void>();
let snap = { state, unlocked };

function emit() {
  snap = { state, unlocked };
  for (const fn of listeners) fn();
}

function save() {
  try {
    localStorage.setItem(KEY, JSON.stringify(state));
  } catch {
    /* storage full or blocked; the session still works */
  }
}

function commit(next: State) {
  state = next;
  save();
  emit();
}

export function subscribe(fn: () => void) {
  listeners.add(fn);
  return () => {
    listeners.delete(fn);
  };
}

const getSnapshot = () => snap;

export function useStore() {
  return useSyncExternalStore(subscribe, getSnapshot, getSnapshot);
}

export const actions = {
  completeOnboarding(name: string) {
    commit({ ...state, name: name.trim(), onboarded: true });
  },

  setName(name: string) {
    commit({ ...state, name: name.trim() });
  },

  setMood(date: string, level: MoodLevel, note: string, tags: string[]) {
    commit({
      ...state,
      moods: {
        ...state.moods,
        [date]: { level, note: note.trim(), tags, at: Date.now() },
      },
    });
  },

  clearMood(date: string) {
    const moods = { ...state.moods };
    delete moods[date];
    commit({ ...state, moods });
  },

  addJournal(entry: Omit<JournalEntry, "id" | "at">) {
    const newEntry: JournalEntry = {
      ...entry,
      id: `j_${Date.now().toString(36)}`,
      at: Date.now(),
    };
    commit({ ...state, journal: [newEntry, ...state.journal] });
    return newEntry.id;
  },

  updateJournal(id: string, patch: Partial<Omit<JournalEntry, "id">>) {
    commit({
      ...state,
      journal: state.journal.map((e) => (e.id === id ? { ...e, ...patch } : e)),
    });
  },

  deleteJournal(id: string) {
    commit({ ...state, journal: state.journal.filter((e) => e.id !== id) });
  },

  setPersona(persona: PersonaId) {
    commit({ ...state, persona });
  },

  pushMsg(persona: PersonaId, msg: Omit<ChatMsg, "id" | "at">) {
    const full: ChatMsg = {
      ...msg,
      id: `m_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`,
      at: Date.now(),
    };
    commit({
      ...state,
      chats: { ...state.chats, [persona]: [...state.chats[persona], full] },
    });
    return full;
  },

  clearChat(persona: PersonaId) {
    commit({ ...state, chats: { ...state.chats, [persona]: [] } });
  },

  setSettings(patch: Partial<Settings>) {
    commit({ ...state, settings: { ...state.settings, ...patch } });
  },

  toggleTheme() {
    commit({
      ...state,
      settings: {
        ...state.settings,
        theme: state.settings.theme === "dark" ? "light" : "dark",
      },
    });
  },

  cacheQuote(key: string, text: string) {
    const quotes = { ...state.ai.quotes, [key]: text };
    const keys = Object.keys(quotes).slice(-120);
    const trimmed = Object.fromEntries(keys.map((k) => [k, quotes[k]]));
    commit({ ...state, ai: { ...state.ai, quotes: trimmed } });
  },

  setPin(pin: string | null) {
    commit({ ...state, pin });
  },

  unlock() {
    unlocked = true;
    emit();
  },

  lock() {
    unlocked = state.pin === null;
    emit();
  },

  /** Replace everything with a backup file's contents. Returns false if it isn't one. */
  restore(raw: string) {
    try {
      const parsed = JSON.parse(raw) as Partial<State>;
      if (parsed.v !== 1 || typeof parsed.moods !== "object" || !Array.isArray(parsed.journal)) {
        return false;
      }
      const base = defaultState();
      commit({
        ...base,
        ...parsed,
        onboarded: true,
        settings: { ...base.settings, ...(parsed.settings ?? {}) },
        chats: { ...base.chats, ...(parsed.chats ?? {}) },
        ai: { quotes: parsed.ai?.quotes ?? {} },
      });
      return true;
    } catch {
      return false;
    }
  },

  wipe() {
    const fresh = defaultState();
    unlocked = true;
    localStorage.removeItem(KEY);
    commit(fresh);
  },
};

export async function hashPin(pin: string, salt: string) {
  const raw = `${salt}::stillspace::${pin}`;
  if (globalThis.crypto?.subtle) {
    const data = new TextEncoder().encode(raw);
    const buf = await crypto.subtle.digest("SHA-256", data);
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }
  // Non-secure context fallback. Still only a local check.
  let h1 = 0x811c9dc5;
  let h2 = 0x01000193;
  for (let i = 0; i < raw.length; i++) {
    h1 = Math.imul(h1 ^ raw.charCodeAt(i), 16777619) >>> 0;
    h2 = Math.imul(h2 + raw.charCodeAt(i), 2246822519) >>> 0;
  }
  return `${h1.toString(16)}${h2.toString(16)}`;
}

/** Consecutive days logged, ending today or yesterday. */
export function currentStreak(moods: Record<string, MoodEntry>) {
  let cursor = today();
  if (!moods[cursor]) cursor = addDays(cursor, -1);
  let n = 0;
  while (moods[cursor]) {
    n += 1;
    cursor = addDays(cursor, -1);
  }
  return n;
}

export function bestStreak(moods: Record<string, MoodEntry>) {
  const days = Object.keys(moods).sort();
  let best = 0;
  let run = 0;
  let prev: string | null = null;
  for (const d of days) {
    run = prev && addDays(prev, 1) === d ? run + 1 : 1;
    if (run > best) best = run;
    prev = d;
  }
  return best;
}

export type MonthStats = {
  logged: number;
  days: number;
  average: number | null;
  dominant: MoodLevel | null;
  counts: Record<number, number>;
  best: string | null;
  hardest: string | null;
  journalCount: number;
};

export function monthStats(
  moods: Record<string, MoodEntry>,
  journal: JournalEntry[],
  yyyymm: string,
): MonthStats {
  const entries = Object.entries(moods).filter(([d]) => monthKey(d) === yyyymm);
  const counts: Record<number, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  let sum = 0;
  let best: string | null = null;
  let hardest: string | null = null;
  for (const [d, e] of entries) {
    counts[e.level] = (counts[e.level] ?? 0) + 1;
    sum += e.level;
    if (!best || e.level > (moods[best]?.level ?? 0)) best = d;
    if (!hardest || e.level < (moods[hardest]?.level ?? 6)) hardest = d;
  }
  const dominant =
    entries.length === 0
      ? null
      : (Number(
          Object.entries(counts).sort((a, b) => b[1] - a[1])[0][0],
        ) as MoodLevel);

  const [y, m] = yyyymm.split("-").map(Number);
  const days = new Date(y, m, 0).getDate();

  return {
    logged: entries.length,
    days,
    average: entries.length ? sum / entries.length : null,
    dominant,
    counts,
    best,
    hardest,
    journalCount: journal.filter((e) => monthKey(iso(new Date(e.at))) === yyyymm)
      .length,
  };
}

export type Insights = {
  logged: number;
  average: number;
  best: number;
  bestDay: string | null;
  hardestDay: string | null;
  weekdays: { name: string; avg: number }[];
  tags: { tag: string; avg: number; n: number }[];
};

const DAY_NAMES = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

/** Weekday and tag patterns across everything logged. */
export function insights(moods: Record<string, MoodEntry>): Insights {
  const entries = Object.entries(moods);
  const sums = Array.from({ length: 7 }, () => ({ sum: 0, n: 0 }));
  const tagMap = new Map<string, { sum: number; n: number }>();
  let total = 0;

  for (const [date, e] of entries) {
    const [y, m, d] = date.split("-").map(Number);
    const wd = (new Date(y, m - 1, d).getDay() + 6) % 7;
    sums[wd].sum += e.level;
    sums[wd].n += 1;
    total += e.level;
    for (const tag of e.tags) {
      const cur = tagMap.get(tag) ?? { sum: 0, n: 0 };
      cur.sum += e.level;
      cur.n += 1;
      tagMap.set(tag, cur);
    }
  }

  const weekdays = sums.map((x, i) => ({
    name: DAY_NAMES[i],
    avg: x.n ? x.sum / x.n : 0,
  }));
  const seen = weekdays.filter((w) => w.avg > 0);
  const bestDay = seen.length ? seen.reduce((a, b) => (b.avg > a.avg ? b : a)).name : null;
  const hardestDay = seen.length ? seen.reduce((a, b) => (b.avg < a.avg ? b : a)).name : null;

  const tags = [...tagMap.entries()]
    .filter(([, v]) => v.n >= 2)
    .map(([tag, v]) => ({ tag, avg: v.sum / v.n, n: v.n }))
    .sort((a, b) => a.avg - b.avg);

  return {
    logged: entries.length,
    average: entries.length ? total / entries.length : 0,
    best: bestStreak(moods),
    bestDay,
    hardestDay: bestDay === hardestDay ? null : hardestDay,
    weekdays,
    tags,
  };
}
