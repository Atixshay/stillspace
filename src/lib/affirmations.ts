import { MOODS } from "./moods";

/** Affirmations grouped by how the day feels, so each line fits the mood it is shown for. */
const BANK: Record<number, string[]> = {
  1: [
    "You don't have to be okay today. You just have to get to tomorrow, and you're already doing that.",
    "Nothing about this is your fault, and nothing about it is permanent. Both can be true.",
    "Being this tired is not a personality flaw. It's a receipt for how much you've been carrying.",
    "If all you did today was breathe and exist, that counts. Genuinely, not as a consolation prize.",
    "You're allowed to put the whole thing down for a minute. It'll still be there, that's the annoying part.",
    "Some days the bar is the floor, and you're still standing on it. That's strength too.",
    "You are not too much. You're just louder than the people who were never taught to hold you.",
    "The version of you that got here survived every single worst day so far. Give them some credit.",
  ],
  2: [
    "Fog isn't failure. You're allowed to move slow when you can't see the road.",
    "Low battery still runs the essentials. Do yours and skip the rest.",
    "You don't need a reason to feel off. Feelings don't file paperwork.",
    "Nothing is wrong with you for having a flat day. Flat days are weather, not identity.",
    "Drink some water, open a window, call it a win. That's the whole assignment.",
    "You're not lazy, you're depleted. There's a difference and it matters.",
    "Half-functioning is still functioning. Nobody's grading the curve of it.",
  ],
  3: [
    "Okay is a whole mood, not a placeholder. You're allowed to just be fine.",
    "No crisis, no fireworks. Some days need to be survived gently.",
    "You're not behind. There is no race. Whoever told you there was, was selling something.",
    "Neutral days are where recovery actually happens. Quiet counts as living.",
    "Nothing dramatic happened today and that's not a wasted day, that's a soft landing.",
    "You showed up for yourself today. That's the unglamorous, unposted part everyone skips.",
  ],
  4: [
    "Look at you having a decent day. Keep it, you don't have to earn it first.",
    "Good days are also data. Remember this one exists next time your brain lies to you.",
    "Something small went right today. Let it be bigger than the noise.",
    "You're allowed to enjoy this before you've fixed everything. Actually, that's the only way it works.",
    "Light days are proof the heavy ones aren't the whole story. Save the receipt.",
  ],
  5: [
    "Save this feeling somewhere safe. Future you will want the receipt.",
    "You're not too much. You were just surrounded by people built for less, for a while.",
    "This is what you look like when the weight lifts. Notice it, don't rush past it.",
    "Glowing looks good on you, and it's yours, not a reward for being productive.",
    "Take a photo of today in your head. Genuinely. You'll want to come back to it.",
  ],
};

const ANYTIME = [
  "You're doing better than you think, and worse than your anxiety claims.",
  "Progress is quiet. Mostly it looks like getting up anyway.",
  "You are allowed to want things. Even the big, inconvenient, unpolished things.",
  "You've been surviving on your own tools for years. Soon you'll have better ones.",
];

/** Stable pick for a given day + mood, so it doesn't reshuffle on re-render. */
function seed(str: string) {
  let h = 0;
  for (let i = 0; i < str.length; i++) h = (h * 31 + str.charCodeAt(i)) | 0;
  return Math.abs(h);
}

export function dailyAffirmation(date: string, level: number | null): string {
  const key = level ?? 0;
  const pool = BANK[key] ?? ANYTIME;
  const combined = [...pool, ...ANYTIME];
  return combined[seed(date + "|" + key) % combined.length];
}

export function affirmationFor(level: number, avoid?: string): string {
  const pool = BANK[level] ?? ANYTIME;
  if (pool.length <= 1) return pool[0];
  let pick = pool[Math.floor(Math.random() * pool.length)];
  let guard = 0;
  while (pick === avoid && guard++ < 8) {
    pick = pool[Math.floor(Math.random() * pool.length)];
  }
  return pick;
}

export const toneLabel = (level: number | null) =>
  level ? `for the ${MOODS[level - 1].word.toLowerCase()} days` : "for any day, really";
