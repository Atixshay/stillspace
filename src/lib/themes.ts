import type { ThemeMode } from "./moodTheme";

export type Theme = {
  id: string;
  name: string;
  mode: ThemeMode;
  bg: string;
  ink: string;
  accent: string;
  accent2: string;
  /** Warm light bleeding in from the top and behind the glass. */
  glow: string;
};

/** Cozy palettes. Each one sets the page, text, accent and glow colours. */
export const THEMES: Theme[] = [
  // light
  { id: "oat-milk", name: "Oat Milk", mode: "light", bg: "#f6eddf", ink: "#2f2a22", accent: "#3f6b52", accent2: "#a8784f", glow: "#f3c98a" },
  { id: "chai", name: "Chai", mode: "light", bg: "#f3e2cf", ink: "#33261b", accent: "#9a5a32", accent2: "#c9884f", glow: "#e8a96a" },
  { id: "honey-toast", name: "Honey Toast", mode: "light", bg: "#f8ebc9", ink: "#3a2f17", accent: "#a06c14", accent2: "#d49a3c", glow: "#f2c261" },
  { id: "sage-garden", name: "Sage Garden", mode: "light", bg: "#e8eddb", ink: "#27311f", accent: "#52704b", accent2: "#97ad7a", glow: "#b9cf92" },
  { id: "matcha", name: "Matcha Latte", mode: "light", bg: "#e9edd0", ink: "#2c3317", accent: "#5f7a22", accent2: "#a1b45a", glow: "#c8d97c" },
  { id: "rose-quartz", name: "Rose Quartz", mode: "light", bg: "#f6e3e0", ink: "#3b2526", accent: "#a14d57", accent2: "#d98a8a", glow: "#f0a9a0" },
  { id: "peach", name: "Peach Cobbler", mode: "light", bg: "#fbe5d3", ink: "#3b2619", accent: "#b25a36", accent2: "#e59a6e", glow: "#f4b085" },
  { id: "sea-glass", name: "Sea Glass", mode: "light", bg: "#dfece7", ink: "#1f3331", accent: "#3b7a72", accent2: "#80b6ab", glow: "#9fd0c4" },
  { id: "lilac", name: "Lilac Hush", mode: "light", bg: "#eee7f1", ink: "#2f2638", accent: "#7a5a92", accent2: "#b48fc4", glow: "#d3b6e2" },
  { id: "almond", name: "Almond Butter", mode: "light", bg: "#efe3d2", ink: "#352c22", accent: "#6e5942", accent2: "#a98b68", glow: "#dcc29d" },
  { id: "cloud", name: "Cloud Day", mode: "light", bg: "#ecebe6", ink: "#2b2e2b", accent: "#5a6b60", accent2: "#9aa79c", glow: "#d6d9cc" },
  { id: "apricot", name: "Apricot Jam", mode: "light", bg: "#fae0c9", ink: "#3d2412", accent: "#b8561f", accent2: "#ec9a5a", glow: "#f6a766" },
  // dark
  { id: "candlelight", name: "Candlelight", mode: "dark", bg: "#17120e", ink: "#f4ebdc", accent: "#e8b878", accent2: "#d58f55", glow: "#c98a4a" },
  { id: "midnight-forest", name: "Midnight Forest", mode: "dark", bg: "#0f1713", ink: "#e8f0e6", accent: "#9ccfb0", accent2: "#6fa886", glow: "#3f7a5a" },
  { id: "cocoa", name: "Cocoa", mode: "dark", bg: "#1e1511", ink: "#f2e6da", accent: "#d9a98a", accent2: "#b57b5b", glow: "#9a6246" },
  { id: "plum-night", name: "Plum Night", mode: "dark", bg: "#1a1320", ink: "#f1e8f4", accent: "#cba0d9", accent2: "#a073b5", glow: "#7d4a95" },
  { id: "ember", name: "Ember", mode: "dark", bg: "#1c1210", ink: "#f6e9e2", accent: "#f09a74", accent2: "#d4684a", glow: "#c25a35" },
  { id: "deep-sea", name: "Deep Sea", mode: "dark", bg: "#0e1a1b", ink: "#e3f0ee", accent: "#86c5c0", accent2: "#5ea39d", glow: "#2f7b78" },
  { id: "rosewood", name: "Rosewood", mode: "dark", bg: "#211416", ink: "#f6e6e6", accent: "#e5a0a8", accent2: "#c4707b", glow: "#a24d5a" },
  { id: "moss-cabin", name: "Moss Cabin", mode: "dark", bg: "#141a12", ink: "#ecf0e0", accent: "#b6c97f", accent2: "#8aa656", glow: "#587a35" },
  { id: "dusk", name: "Dusk", mode: "dark", bg: "#16151e", ink: "#ece9f2", accent: "#bdb2e6", accent2: "#8f82c4", glow: "#6a5aa8" },
];

export const getTheme = (id: string): Theme | undefined => THEMES.find((t) => t.id === id);

function mix(a: string, b: string, t: number) {
  const pa = parseInt(a.slice(1), 16);
  const pb = parseInt(b.slice(1), 16);
  const ch = (shift: number) => {
    const x = (pa >> shift) & 255;
    const y = (pb >> shift) & 255;
    return Math.round(x + (y - x) * t);
  };
  return `#${((ch(16) << 16) | (ch(8) << 8) | ch(0)).toString(16).padStart(6, "0")}`;
}

/** Every surface and text colour the stylesheet needs, derived from the theme's few base colours. */
export function themeVars(t: Theme) {
  const light = t.mode === "light";
  return {
    "--bg": t.bg,
    "--bg-deep": mix(t.bg, "#000000", light ? 0.06 : 0.4),
    "--paper": mix(t.bg, "#ffffff", light ? 0.6 : 0.06),
    "--ink": t.ink,
    "--ink-soft": mix(t.ink, t.bg, light ? 0.34 : 0.3),
    "--ink-faint": mix(t.ink, t.bg, 0.55),
    "--accent": t.accent,
    "--accent-2": t.accent2,
    "--glow": t.glow,
  } as Record<string, string>;
}

/** Custom properties a theme sets, so they can be cleared again when switching back to Auto. */
export const THEME_PROPS = [
  "--bg",
  "--bg-deep",
  "--paper",
  "--ink",
  "--ink-soft",
  "--ink-faint",
  "--accent",
  "--accent-2",
  "--glow",
];
