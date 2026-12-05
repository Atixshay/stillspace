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
    "Let the day be small. Tea, a blanket and one breath at a time is a full plan.",
    "You've carried this before and you're still here. The weight is real and so is your strength.",
    "It's okay to cancel things that were only ever making you tired.",
    "Nobody is keeping score of how fast you recover.",
    "Crying is just the body doing laundry. Let it run its cycle.",
    "You don't have to explain your sadness to be allowed to have it.",
    "This feeling is a visitor. Be polite, but you don't have to cook for it.",
    "Rest is not a reward you earn after being useful.",
  ],
  2: [
    "Fog isn't failure. You're allowed to move slow when you can't see the road.",
    "Low battery still runs the essentials. Do yours and skip the rest.",
    "You don't need a reason to feel off. Feelings don't file paperwork.",
    "Nothing is wrong with you for having a flat day. Flat days are weather, not identity.",
    "Drink some water, open a window, call it a win. That's the whole assignment.",
    "You're not lazy, you're depleted. There's a difference and it matters.",
    "Half-functioning is still functioning. Nobody's grading the curve of it.",
    "Slow mornings count. So do slow afternoons.",
    "You can be a work in progress and a comfort to someone at the same time.",
    "Not every day needs a point. Some are just here to be got through softly.",
    "If your mind is cloudy, start with your hands. Wash a cup, fold a shirt, feel a little steadier.",
    "You're allowed to take the easy route today.",
    "Dimly lit days still get you somewhere. Keep one small lamp on.",
    "Your pace is not a problem to be solved.",
  ],
  3: [
    "Okay is a whole mood, not a placeholder. You're allowed to just be fine.",
    "No crisis, no fireworks. Some days need to be survived gently.",
    "You're not behind. There is no race. Whoever told you there was, was selling something.",
    "Neutral days are where recovery actually happens. Quiet counts as living.",
    "Nothing dramatic happened today and that's not a wasted day, that's a soft landing.",
    "You showed up for yourself today. That's the unglamorous, unposted part everyone skips.",
    "A calm day is a gift most people forget to open.",
    "You don't need a big feeling to have a good day. Warm socks are enough.",
    "Ordinary is underrated. Look at how much of your life happens here.",
    "You can just be. Nothing needs improving this minute.",
    "Steady is a kind of success nobody throws a party for.",
    "The quiet middle of the week is where you quietly become who you're becoming.",
  ],
  4: [
    "Look at you having a decent day. Keep it, you don't have to earn it first.",
    "Good days are also data. Remember this one exists next time your brain lies to you.",
    "Something small went right today. Let it be bigger than the noise.",
    "You're allowed to enjoy this before you've fixed everything. Actually, that's the only way it works.",
    "Light days are proof the heavy ones aren't the whole story. Save the receipt.",
    "Let yourself enjoy it without checking for the catch.",
    "Notice what's working today and say thank you to whoever helped it work, including you.",
    "A good day is allowed to be uneventful and still count.",
    "You've earned a soft, sunny stretch. Sit in it for a while.",
    "Take this lighter mood with you. It's a good travelling companion.",
    "You laughed at something today, or nearly did. That counts.",
  ],
  5: [
    "Save this feeling somewhere safe. Future you will want the receipt.",
    "You're not too much. You were just surrounded by people built for less, for a while.",
    "This is what you look like when the weight lifts. Notice it, don't rush past it.",
    "Glowing looks good on you, and it's yours, not a reward for being productive.",
    "Take a photo of today in your head. Genuinely. You'll want to come back to it.",
    "Today is a good one. Eat the nice thing, text the person, take the long way home.",
    "You get to feel this good without bracing for what comes next.",
    "This is you at ease. It suits you.",
    "Let the happy be loud today. It's not showing off, it's sharing.",
    "Joy is a skill you keep practising, and today it shows.",
    "Everything doesn't have to be fixed for you to feel glad. Be glad anyway.",
  ],
};

/** Lines that suit any mood. */
const ANYTIME = [
  "You're doing better than you think, and worse than your anxiety claims.",
  "Progress is quiet. Mostly it looks like getting up anyway.",
  "You are allowed to want things. Even the big, inconvenient, unpolished things.",
  "Be as kind to yourself as you'd be to a friend who sat down next to you right now.",
  "Hot drink, soft light, one deep breath. Start there.",
  "Everything you are feeling has a reason, even when you can't find it yet.",
  "You don't have to figure it all out tonight.",
  "There's room for you here exactly as you are.",
  "Small kindnesses to yourself add up faster than big resolutions.",
  "You've handled every hard day so far. That's a perfect record.",
  "It's fine to start again as many times as you need to.",
  "Soften your jaw. Drop your shoulders. You're safe in this minute.",
  "Your needs are not an inconvenience.",
  "Today's only job is to be gentle with the person you live with: you.",
  "Somewhere, someone is glad you exist, and one of them is future you.",
  "You can do hard things slowly.",
  "Let the dishes wait. Let the inbox wait. Let yourself breathe.",
  "Comfort is not laziness. It's maintenance.",
  "You are more than your worst afternoon.",
  "A little light still gets through the curtains.",
];

/* Random with memory: lines shown recently are skipped until the pool runs low,
   so a tap on "Another" never repeats and reopening the app rarely does either. */
const RECENT_KEY = "stillspace.recent";
const MAX_RECENT = 24;

function loadRecent(): string[] {
  try {
    const parsed = JSON.parse(sessionStorage.getItem(RECENT_KEY) ?? localStorage.getItem(RECENT_KEY) ?? "[]");
    return Array.isArray(parsed) ? parsed.filter((x): x is string => typeof x === "string") : [];
  } catch {
    return [];
  }
}

function remember(line: string) {
  const next = [line, ...loadRecent().filter((l) => l !== line)].slice(0, MAX_RECENT);
  try {
    localStorage.setItem(RECENT_KEY, JSON.stringify(next));
  } catch {
    /* ignore */
  }
}

/** A random line for the mood. Most come from the matching bank, some from the any-day set. */
export function randomAffirmation(level: number | null, avoid?: string): string {
  const own = (level && BANK[level]) || [];
  // Mood-matched lines are weighted three to one against the any-day ones.
  const pool = [...own, ...own, ...own, ...ANYTIME];
  const unique = [...new Set(pool)];
  const recent = new Set(loadRecent());
  if (avoid) recent.add(avoid);

  let candidates = unique.filter((l) => !recent.has(l));
  if (candidates.length < 4) candidates = unique.filter((l) => l !== avoid);

  // Weight again after filtering so mood-matched lines stay favoured.
  const weighted = candidates.flatMap((l) => (own.includes(l) ? [l, l, l] : [l]));
  const pick = weighted[Math.floor(Math.random() * weighted.length)] ?? ANYTIME[0];
  remember(pick);
  return pick;
}

export const toneLabel = (level: number | null) =>
  level ? `for the ${MOODS[level - 1].word.toLowerCase()} days` : "for any day, really";
