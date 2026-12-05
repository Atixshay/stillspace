export type MoodLevel = 1 | 2 | 3 | 4 | 5;

export type MoodDef = {
  level: MoodLevel;
  word: string;
  /** CSS variable holding the tone colour for this level. */
  tone: string;
  blurb: string;
};

export const MOODS: MoodDef[] = [
  {
    level: 1,
    word: "Heavy",
    tone: "var(--m1)",
    blurb: "everything feels like a lot",
  },
  {
    level: 2,
    word: "Foggy",
    tone: "var(--m2)",
    blurb: "flat, tired, a bit lost",
  },
  {
    level: 3,
    word: "Okay",
    tone: "var(--m3)",
    blurb: "just fine, nothing loud",
  },
  {
    level: 4,
    word: "Light",
    tone: "var(--m4)",
    blurb: "a decent little day",
  },
  {
    level: 5,
    word: "Glowing",
    tone: "var(--m5)",
    blurb: "genuinely good, hold onto it",
  },
];

export const moodOf = (level: number | null | undefined): MoodDef | null =>
  MOODS.find((m) => m.level === level) ?? null;

export const MOOD_TAGS = [
  "school",
  "work",
  "family",
  "friends",
  "sleep",
  "body",
  "money",
  "alone time",
  "social media",
  "no idea",
];
