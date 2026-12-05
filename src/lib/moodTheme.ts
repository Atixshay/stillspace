import { MOODS, type MoodLevel } from "./moods";
import type { MoodEntry } from "./store";
import { THEME_PROPS, getTheme, themeVars } from "./themes";

/** The accent follows the last two weeks of logged moods, applied as CSS variables. */
type Pair = { accent: string; accent2: string };

const PALETTES: Record<MoodLevel, { light: Pair; dark: Pair }> = {
  1: {
    light: { accent: "#5b5346", accent2: "#a08e78" },
    dark: { accent: "#d3c7b4", accent2: "#a89478" },
  },
  2: {
    light: { accent: "#44635c", accent2: "#94a89e" },
    dark: { accent: "#a7c4bb", accent2: "#7e9a90" },
  },
  3: {
    light: { accent: "#3f6b52", accent2: "#a8784f" },
    dark: { accent: "#a3ceb4", accent2: "#d9a67f" },
  },
  4: {
    light: { accent: "#6b5a22", accent2: "#b07a34" },
    dark: { accent: "#e0c98a", accent2: "#d7a468" },
  },
  5: {
    light: { accent: "#8a4a2f", accent2: "#b0703f" },
    dark: { accent: "#eab69a", accent2: "#d99a72" },
  },
};

export type ThemeMode = "light" | "dark";

function channel(v: number) {
  const c = v / 255;
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
}

export function luminance(hex: string) {
  const n = parseInt(hex.slice(1), 16);
  const r = channel((n >> 16) & 255);
  const g = channel((n >> 8) & 255);
  const b = channel(n & 255);
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/** Readable label colour for a filled accent. */
export function labelOn(hex: string) {
  return luminance(hex) > 0.44 ? "#102019" : "#fdfcf7";
}

export function localPalette(level: MoodLevel, theme: ThemeMode): Pair {
  return PALETTES[level][theme];
}

export function dominantMood(moods: Record<string, MoodEntry>): MoodLevel {
  const today = new Date();
  const counts: Record<number, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  let total = 0;
  let sum = 0;
  for (let i = 0; i < 14; i++) {
    const d = new Date(today);
    d.setDate(d.getDate() - i);
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    const entry = moods[key];
    if (!entry) continue;
    counts[entry.level] = (counts[entry.level] ?? 0) + 1;
    total += 1;
    sum += entry.level;
  }
  if (!total) return 3;
  const top = Math.max(...Object.values(counts));
  const tied = (Object.keys(counts) as unknown as string[])
    .map(Number)
    .filter((k) => counts[k] === top);
  if (tied.length === 1) return tied[0] as MoodLevel;
  // On a tie, pick the level closest to the average.
  const avg = sum / total;
  return (tied.reduce(
    (best, k) => (Math.abs(k - avg) < Math.abs(best - avg) ? k : best),
    tied[0],
  ) as MoodLevel);
}

export function applyPalette(level: MoodLevel, theme: ThemeMode) {
  const { accent, accent2 } = localPalette(level, theme);
  const root = document.documentElement;
  root.style.setProperty("--accent", accent);
  root.style.setProperty("--accent-2", accent2);
  root.style.setProperty("--on-accent", labelOn(accent));
}

/** Apply a named theme, or the mood-driven accent when the id is "auto". Returns the page colour. */
export function applyTheme(themeId: string, mode: ThemeMode, level: MoodLevel) {
  const root = document.documentElement;
  const named = getTheme(themeId);
  if (!named) {
    THEME_PROPS.forEach((p) => root.style.removeProperty(p));
    applyPalette(level, mode);
    return mode === "dark" ? "#17120e" : "#f6eddf";
  }
  const vars = themeVars(named);
  for (const [k, v] of Object.entries(vars)) root.style.setProperty(k, v);
  root.style.setProperty("--on-accent", labelOn(named.accent));
  return named.bg;
}

export const moodWord = (level: MoodLevel) => MOODS[level - 1].word;
