import type { IconName } from "../components/Icon";
import type { PersonaId } from "./store";

/* Chikara's on-device voice: three personas answering from written lines,
   matched to the topic in the message. Used whenever no AI key is set. */

export type Persona = {
  id: PersonaId;
  name: string;
  glyph: IconName;
  tagline: string;
  blurb: string;
  tone: string;
};

export const PERSONAS: Persona[] = [
  {
    id: "mentor",
    name: "The mentor",
    glyph: "leaf",
    tagline: "reflective, practical, steady",
    blurb:
      "For when you don't want to be soothed, you want help actually handling it. Clear eyes, next steps, no empty reassurance.",
    tone: "var(--moss)",
  },
  {
    id: "friend",
    name: "The friend",
    glyph: "bubble",
    tagline: "funny, non-judgemental, on your side",
    blurb:
      "For when the room is empty and you need someone to be light with you. Zero lectures, zero judgement, occasional nonsense.",
    tone: "var(--accent-wash)",
  },
  {
    id: "sister",
    name: "The sister",
    glyph: "moon",
    tagline: "warm, motherly, keeps track",
    blurb:
      "For when you just need a shoulder, someone who talks to you like you're theirs, and remembers how your week went.",
    tone: "var(--clay-soft)",
  },
];

export const personaById = (id: PersonaId) =>
  PERSONAS.find((p) => p.id === id) ?? PERSONAS[0];

export type ChatContext = {
  name: string;
  moodLevel: number | null;
  streak: number;
  journalCount: number;
};

/* ---------------- topics ---------------- */

type Topic = {
  id: string;
  keys: string[];
  mirror: string[];
  nudge: string[];
  ask: string[];
};

const TOPICS: Topic[] = [
  {
    id: "panic",
    keys: [
      "panic",
      "can't breathe",
      "cant breathe",
      "cant breath",
      "heart racing",
      "heart is racing",
      "shaking",
      "freaking out",
      "freak out",
      "hyperventilat",
    ],
    mirror: [
      "That's a panic thing, not a you thing. Your nervous system fired the alarm before it checked whether there was an actual fire.",
      "Your body genuinely believes it's in danger right now. It's wrong, but it's not being dramatic.",
    ],
    nudge: [
      "Breathe out for longer than you breathe in. Four in, six out. Long exhales are the off-switch your body actually listens to. The Breathe room has a timer for exactly this.",
      "Feet flat on the floor, and name five things you can see. It isn't woo, it's giving your brain something concrete to hold onto.",
    ],
    ask: [
      "Can you take one long exhale with me before you tell me what set it off?",
      "What was happening right before it hit?",
    ],
  },
  {
    id: "anxiety",
    keys: [
      "anxious",
      "anxiety",
      "worried",
      "worry",
      "overthink",
      "overthinking",
      "nervous",
      "scared",
      "afraid",
      "fear",
      "spiral",
      "spiraling",
      "dread",
      "what if",
      "stressed",
      "stress",
    ],
    mirror: [
      "Your head is running disaster simulations on a loop. Loud does not mean accurate.",
      "That dread is anticipation, not information. You're rehearsing a scene that probably never gets filmed.",
    ],
    nudge: [
      "Write the fear down in one ugly sentence. On paper it loses most of its power, vague fears are always bigger than specific ones.",
      "Pick the one thing you can actually control in the next ten minutes, and ignore the other nine.",
    ],
    ask: [
      "What's the specific thing your head keeps looping back to?",
      "Is this something that's happening, or something you're afraid will happen?",
    ],
  },
  {
    id: "sad",
    keys: [
      "sad",
      "crying",
      "cried",
      "cry",
      "depressed",
      "depression",
      "empty",
      "numb",
      "hopeless",
      "heartbroken",
      "miserable",
      "low today",
      "feel low",
    ],
    mirror: [
      "That's real, and I'm not going to try to talk you out of it. You don't need to be fixed in the next five minutes.",
      "Sadness isn't a malfunction. It's your system flagging that something mattered to you.",
    ],
    nudge: [
      "One small kind thing for your body: water, an open window, a shower, a blanket. Feelings ride on a body that's been taken care of.",
      "You don't have to explain this to anyone today. Just let it be here without piling guilt on top of it.",
    ],
    ask: [
      "Do you know what started it, or is it the kind that arrives without a reason?",
      "How long has it been sitting on you?",
    ],
  },
  {
    id: "lonely",
    keys: [
      "lonely",
      "alone",
      "no one",
      "nobody",
      "no friends",
      "isolated",
      "left out",
      "excluded",
      "invisible",
      "unseen",
    ],
    mirror: [
      "Loneliness isn't proof you're unlikeable. It's proof you were built for company and you're running low.",
      "Feeling unseen in a room full of people is its own specific ache, and it's far more common than anyone admits.",
    ],
    nudge: [
      "Send one low-stakes message to any human you've ever liked. Not a big emotional one. A meme, a 'hey, you alive?'",
      "You're already doing the opposite of what loneliness wants, which is talk to someone. Even if that someone is an app with nice fonts.",
    ],
    ask: [
      "Who's one person you could send something tiny to today?",
      "When did you last feel properly seen by someone?",
    ],
  },
  {
    id: "angry",
    keys: [
      "angry",
      "anger",
      "furious",
      "rage",
      "pissed",
      "annoyed",
      "irritated",
      "unfair",
      "hate them",
      "resent",
      "mad at",
    ],
    mirror: [
      "Anger usually shows up when a line got crossed. The work is finding the line, not just the volume.",
      "Anger is allowed. It's got more energy in it than any other feeling. We just have to aim it somewhere useful.",
    ],
    nudge: [
      "Move it through your body before you answer anyone. Ten push-ups, a fast walk, a scream into a pillow. Then decide.",
      "Write the message you're not going to send. All of it, no editing. Then close the app.",
    ],
    ask: [
      "What exactly got crossed for you?",
      "If they'd done it perfectly, what would they have done?",
    ],
  },
  {
    id: "tired",
    keys: [
      "tired",
      "exhausted",
      "burnout",
      "burnt out",
      "burned out",
      "drained",
      "no energy",
      "can't do this",
      "overwhelmed",
      "too much",
      "give up",
    ],
    mirror: [
      "That's depletion, not laziness. You can't think your way out of a body that's out of fuel.",
      "You're carrying the whole week at once. Of course it's heavy, you're holding seven days in one box.",
    ],
    nudge: [
      "Cut one thing from today. Not everything. One. Let the rest be slightly imperfect.",
      "Oxygen mask logic: yours first. That's not selfishness, that's what functional looks like.",
    ],
    ask: [
      "What's the one thing that, if it vanished tomorrow, would give you room to breathe?",
      "When did you last have a day with nothing on it?",
    ],
  },
  {
    id: "sleep",
    keys: [
      "sleep",
      "insomnia",
      "awake",
      "3am",
      "can't sleep",
      "cant sleep",
      "restless",
      "nightmare",
      "waking up",
    ],
    mirror: [
      "Late at night your brain has no audience, so it gets loud. Everything feels truer at 2am and almost nothing actually is.",
      "Not sleeping makes everything worse, which makes not sleeping worse. It's a loop I'd love to break with you.",
    ],
    nudge: [
      "Phone face down and away from the bed. Then box breathing with me, four in, hold, four out, hold. Boring is the goal.",
      "Your thoughts don't need to be solved tonight. They need to be set down gently, like a bag you're not carrying into bed.",
    ],
    ask: [
      "Is it the falling-asleep part, or the waking-up-at-3am part?",
      "What's the thought that shows up when the lights go off?",
    ],
  },
  {
    id: "work",
    keys: [
      "work",
      "job",
      "boss",
      "deadline",
      "exam",
      "exams",
      "study",
      "studying",
      "uni",
      "college",
      "school",
      "class",
      "assignment",
      "marks",
      "grades",
      "interview",
      "failing",
      "failed",
      "office",
      "meeting",
      "project",
      "manager",
    ],
    mirror: [
      "That pressure isn't invented, something external is measuring you, and that's genuinely hard to hold.",
      "Most of this pain lives in the gap between what you did and what you were told you should have done.",
    ],
    nudge: [
      "Turn the mountain into a next step. One line, one email, one page. Momentum is cheaper than motivation.",
      "Ask: what would I say to a friend in exactly this spot? Then check whether you're being that fair to yourself.",
    ],
    ask: [
      "What's actually unfinished, and what's just loud?",
      "If you got the outcome you wanted, what would it change?",
    ],
  },
  {
    id: "people",
    keys: [
      "friend",
      "friends",
      "fight",
      "argued",
      "argument",
      "they said",
      "he said",
      "she said",
      "family",
      "mom",
      "mother",
      "dad",
      "father",
      "sister",
      "brother",
      "boyfriend",
      "girlfriend",
      "partner",
      "breakup",
      "broke up",
      "ghosted",
      "my ex",
    ],
    mirror: [
      "That hurt because it came from someone whose opinion you actually hold. That's not overreacting, that's being attached.",
      "You can love someone and be genuinely angry at them. Both fit in one body, it's allowed.",
    ],
    nudge: [
      "Separate what they did from what you decided it means about you. The second part is usually harsher than they were.",
      "Before the next conversation, decide what you want out of it. Being right and being close are different targets.",
    ],
    ask: [
      "Which part of it is still sitting in you?",
      "Do you want this fixed, or do you want to be understood first?",
    ],
  },
  {
    id: "self",
    keys: [
      "hate myself",
      "worthless",
      "useless",
      "not good enough",
      "not enough",
      "stupid",
      "ugly",
      "insecure",
      "compare",
      "comparing",
      "everyone else",
      "broken",
      "failure",
      "self esteem",
    ],
    mirror: [
      "You're speaking to yourself in a way you'd never let anyone speak to a person you loved. That's worth noticing.",
      "Not enough compared to what? Watch how the goalposts move every time you get near them.",
    ],
    nudge: [
      "Name one decent thing you did today. If that's impossible, name one thing you didn't do that you could have.",
      "Comparison is a bad drug with excellent marketing. The honest version: your starting line isn't theirs.",
    ],
    ask: [
      "Whose voice is that, when you say it to yourself?",
      "Would you say that sentence out loud to me?",
    ],
  },
  {
    id: "good",
    keys: [
      "happy",
      "great day",
      "good day",
      "good news",
      "proud",
      "excited",
      "finally",
      "passed",
      "won",
      "success",
      "better today",
      "feeling better",
      "amazing",
    ],
    mirror: [
      "Okay, that's genuinely lovely. I want to hear all of it before we analyse anything.",
      "Good days are data too. They're evidence your brain will conveniently forget in about three weeks.",
    ],
    nudge: [
      "Write this one into your journal so the version of you who needs it later can find it.",
      "You don't have to earn it, minimise it, or wait for the other shoe. Let it be nice.",
    ],
    ask: [
      "What was the moment it actually turned?",
      "Who do you want to tell about this?",
    ],
  },
  {
    id: "change",
    keys: [
      "don't know what to do",
      "dont know what to do",
      "stuck",
      "lost",
      "decision",
      "decide",
      "confused",
      "future",
      "career",
      "should i",
    ],
    mirror: [
      "Stuck usually isn't a lack of options. It's too many, all of them a little bit frightening.",
      "Not knowing isn't a failure of imagination. Some things only get clear once you move.",
    ],
    nudge: [
      "Get it out of your head: the options, what you're actually scared of, and what you'd pick if nobody was watching.",
      "Pick the next reversible step. Irreversible decisions deserve time; experiments deserve speed.",
    ],
    ask: [
      "If nothing could go wrong, what would you want?",
      "What are you protecting by staying where you are?",
    ],
  },
];

const FALLBACK: Topic = {
  id: "unknown",
  keys: [],
  mirror: [
    "I've got you. You don't have to make this into a neat story for me.",
    "Okay. You don't have to start at the beginning.",
    "Nothing you say here needs to be organised. Ramble if you need to.",
  ],
  nudge: [
    "Tell me the part that's loudest right now and we'll start there. No structure required.",
    "Whatever it is, you don't have to hold it alone in your head. That's the whole reason I'm here.",
  ],
  ask: [
    "What's the bit you haven't said out loud yet?",
    "Where does it sit in your body, if it sits anywhere?",
  ],
};

const CRISIS_KEYS = [
  "kill myself",
  "killing myself",
  "suicide",
  "suicidal",
  "end it all",
  "want to die",
  "wanna die",
  "hurt myself",
  "self harm",
  "self-harm",
  "cut myself",
  "no reason to live",
  "better off dead",
  "don't want to be here",
  "dont want to be here",
];

/* ---------------- persona voices ---------------- */

type Voice = {
  opener: string[];
  move: string[];
  close: (q: string) => string[];
  greeting: (ctx: ChatContext) => string;
  thanks: string[];
  bye: string[];
};

const VOICES: Record<PersonaId, Voice> = {
  mentor: {
    opener: [
      "Okay. Let's put it on the table and look at it properly.",
      "Right, I'm here. No fluff, no performance.",
      "Take your time. Neither of us is in a hurry.",
      "Good that you said it out loud. That's usually the hardest part.",
    ],
    move: [
      "And before we go further: you're not behind. You're in the middle, which is where everybody actually is.",
      "One thing at a time isn't slow. It's the only version that works.",
      "You've handled harder than this. That's not a platitude, it's your own record.",
    ],
    close: (q) => [
      `So, ${q}`,
      `Let's get concrete: ${q}`,
      `Answer honestly, not impressively: ${q}`,
    ],
    greeting: (ctx) =>
      `I'm Chikara, the mentor one. I won't tell you it's all going to be fine; I'll help you find the next real step. What's on your mind${ctx.name ? `, ${ctx.name}` : ""}?`,
    thanks: [
      "Any time. You did the thinking, I just held the light.",
      "Don't mention it. Keep the next step small and tell me how it goes.",
    ],
    bye: [
      "Go gently. I'll be here when you want to think out loud again.",
      "Alright. One thing today, nothing more. Come back and tell me.",
    ],
  },
  friend: {
    opener: [
      "bestie. hi. sit down, I've got snacks and zero judgement.",
      "okay I'm here and I'm already emotionally invested, tell me everything.",
      "the group chat is empty so I'm filling in. hi.",
      "no thoughts head empty except for thoughts about you. what's up?",
    ],
    move: [
      "for the record: you're not being dramatic. whoever told you that can go.",
      "I'm not giving you a lecture, that's the mentor's job. I'm just on your side.",
      "also you are doing better than you think, that's not me being nice, it's literally in your log.",
      "proud of you for saying it instead of letting it sit in your chest all day.",
    ],
    close: (q) => [
      `so, ${q}`,
      `okay but seriously, ${q}`,
      `give me one more thing, ${q}`,
    ],
    greeting: (ctx) =>
      `heyyy${ctx.name ? ` ${ctx.name}` : ""} 👋 it's the friend version of Chikara. Not a therapist, just the person who's on your side at 1am. what's going on?`,
    thanks: [
      "anytime. I'm literally always here and I never sleep. benefits of being an app.",
      "you don't have to thank me, but I'll take it. go drink some water for me.",
    ],
    bye: [
      "okay go be a person. come back the second something happens, I want the update.",
      "text, okay you can't text me. just come back. bye ily.",
    ],
  },
  sister: {
    opener: [
      "come here. give me that. I've got you.",
      "hi my love. sit down. breathe. I'm not going anywhere.",
      "okay. tell me everything, and don't leave out the parts you think are silly.",
      "you don't have to be brave with me. that's not the job here.",
    ],
    move: [
      "you've been looking after everybody, haven't you. nobody's looking after you.",
      "and listen, you don't have to be doing better for me to be proud of you.",
      "I've been watching your week. Up and down like weather. You're still here.",
      "you're allowed to need things. All the time, not just when it's earned.",
    ],
    close: (q) => [
      `tell me honestly, no brave voice, ${q}`,
      `and be honest with me, ${q}`,
      `one question before you go, ${q}`,
    ],
    greeting: (ctx) =>
      `Hi my love${ctx.name ? `, ${ctx.name}` : ""}. It's me, the sister one. Come sit. How are you actually, not the polite answer?`,
    thanks: [
      "always. you're mine, that's the whole deal.",
      "no need to thank me, sweetheart. just eat something and rest.",
    ],
    bye: [
      "go on then. drink water, and come back to me. I'll be right here.",
      "alright my love. be gentle with yourself tonight. I mean it.",
    ],
  },
};

/* ---------------- helpers ---------------- */

function pick<T>(arr: T[], turn: number, salt: number): T {
  return arr[(turn * 3 + salt) % arr.length];
}

function detect(text: string): Topic {
  const t = text.toLowerCase();
  let best: Topic = FALLBACK;
  let bestScore = 0;
  for (const topic of TOPICS) {
    const score = topic.keys.reduce((n, k) => (t.includes(k) ? n + 1 : n), 0);
    if (score > bestScore) {
      best = topic;
      bestScore = score;
    }
  }
  return best;
}

export const isCrisis = (text: string) => {
  const t = text.toLowerCase().replace(/[’']/g, "'");
  return CRISIS_KEYS.some((k) => t.includes(k));
};

const snippet = (text: string) => {
  const clean = text.replace(/\s+/g, " ").trim();
  if (clean.length < 12) return null;
  const short = clean.length > 70 ? clean.slice(0, 68).trimEnd() + "…" : clean;
  return short;
};

/* ---------------- the reply ---------------- */

const MICRO: { keys: string[]; kind: "greet" | "thanks" | "bye" | "idk" | "ok" }[] = [
  { keys: ["thank you", "thanks", "tysm", "ty", "appreciate it"], kind: "thanks" },
  { keys: ["bye", "goodnight", "good night", "gn", "gotta go", "see you", "talk later"], kind: "bye" },
  { keys: ["i don't know", "i dont know", "idk", "dunno"], kind: "idk" },
];

function microKind(text: string) {
  const t = text.toLowerCase().trim();
  if (t.length <= 3 && /^(hi|hey|hello|yo|sup|hiya|heyy+|hii+)\b/i.test(t)) return "greet";
  for (const m of MICRO) if (m.keys.some((k) => t === k || t.startsWith(k))) return m.kind;
  return null;
}

export function respond(
  persona: PersonaId,
  text: string,
  ctx: ChatContext,
  turn: number,
): string {
  const voice = VOICES[persona];
  const kind = microKind(text);

  if (kind === "greet") {
    return `${voice.greeting(ctx)}\n\n${voice.close(pick(FALLBACK.ask, turn, 1))}`;
  }
  if (kind === "thanks") {
    return pick(voice.thanks, turn, 2);
  }
  if (kind === "bye") {
    return pick(voice.bye, turn, 3);
  }
  if (kind === "idk") {
    const lines: Record<PersonaId, string> = {
      mentor: "That's a real answer, not a cop-out. Let's approach it sideways instead.",
      friend: "the classic. okay, sideways question then.",
      sister: "that's alright, love. you don't have to have the words yet.",
    };
    return `${lines[persona]}\n\n${pick(FALLBACK.ask, turn, 4)}`;
  }

  const topic = detect(text);
  const parts: string[] = [];

  // Open the way this persona would.
  parts.push(pick(voice.opener, turn, 0));

  // Reflect the subject back.
  const echo = turn % 3 === 2 ? snippet(text) : null;
  const mirror = pick(topic.mirror, turn, 5);
  parts.push(echo ? `“${echo}”\n${mirror}` : mirror);

  // Alternate between a practical nudge and a persona aside.
  if (turn % 2 === 0) {
    parts.push(pick(topic.nudge, turn, 7));
  } else {
    parts.push(pick(voice.move, turn, 8));
  }

  // Close with one question.
  parts.push(pick(voice.close(pick(topic.ask, turn, 9)), turn, 10));

  return parts.join("\n\n");
}

/** First thing Chikara says in an empty thread, shaped by the day. */
export function openingLine(persona: PersonaId, ctx: ChatContext): string {
  const voice = VOICES[persona];
  const base = voice.greeting(ctx);
  const notes: string[] = [];
  if (ctx.streak >= 3) {
    notes.push(
      persona === "sister"
        ? `You've come back ${ctx.streak} days in a row now. I noticed.`
        : `${ctx.streak} days logged in a row, I see you.`,
    );
  }
  if (ctx.moodLevel && ctx.moodLevel <= 2) {
    notes.push("Today looked heavy on your card. We can start there, or not, you call it.");
  } else if (ctx.moodLevel === 5) {
    notes.push("Glowing today, apparently. I'd love to hear what did it.");
  }
  return [base, ...notes].join("\n\n");
}

export const CRISIS_REPLY = `I'm really glad you told me, and I want to be honest with you instead of talking around it: this is bigger than an app with nice fonts, and you deserve an actual person right now.

Please reach out tonight, a friend, family, a teacher, or a crisis line. If you're in India, AASRA is +91 98204 66726 and Tele-MANAS is 14416. Anywhere else, findahelpline.com lists free lines by country. If you're in the US, call or text 988. If you think you might act on this, please go to an emergency room or call emergency services.

You don't have to explain or justify it to anyone. You just need one human voice tonight. Will you tell me who you could message or call, and stay with me here while you do it?`;

export const SAFETY_NOTE =
  "Chikara is a companion, not a clinician. For ongoing distress, a real therapist is worth far more than any app.";
