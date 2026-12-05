import { useSyncExternalStore } from "react";
import { MOODS } from "./moods";
import type { ChatMsg, PersonaId } from "./store";

/* Chikara's model access. The key is supplied by the user, kept only in this
   device's localStorage, and sent straight to OpenRouter. It never touches
   any server of ours and is deliberately left out of backups. */

const KEY_STORE = "stillspace.key";
const MODEL_STORE = "stillspace.model";
const ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";

export const DEFAULT_MODELS = [
  "meta-llama/llama-3.3-70b-instruct:free",
  "qwen/qwen3-30b-a3b:free",
  "google/gemma-3-27b-it:free",
  "deepseek/deepseek-chat-v3-0324:free",
];

const listeners = new Set<() => void>();
let snapshot = readConfig();

function readConfig() {
  try {
    return {
      key: localStorage.getItem(KEY_STORE) ?? "",
      model: localStorage.getItem(MODEL_STORE) ?? "",
    };
  } catch {
    return { key: "", model: "" };
  }
}

function notify() {
  snapshot = readConfig();
  listeners.forEach((fn) => fn());
}

export function saveAiConfig(key: string, model: string) {
  try {
    const k = key.trim();
    const m = model.trim();
    if (k) localStorage.setItem(KEY_STORE, k);
    else localStorage.removeItem(KEY_STORE);
    if (m) localStorage.setItem(MODEL_STORE, m);
    else localStorage.removeItem(MODEL_STORE);
  } catch {
    /* storage blocked */
  }
  notify();
}

export function clearAiKey() {
  saveAiConfig("", snapshot.model);
}

export function useAiConfig() {
  return useSyncExternalStore(
    (fn) => {
      listeners.add(fn);
      return () => listeners.delete(fn);
    },
    () => snapshot,
    () => snapshot,
  );
}

export function maskKey(key: string) {
  return key.length <= 10 ? "••••" : `${key.slice(0, 6)}…${key.slice(-4)}`;
}

/** True when a key is saved on this device. */
export const hasKey = () => snapshot.key.length > 0;

/* ---------- prompts ---------- */

const PERSONA_PROMPTS: Record<PersonaId, string> = {
  mentor:
    "You are the mentor voice of Chikara, a companion inside Stillspace, a mental wellness app. Reflective, practical, steady. Don't flatter or over-soothe; help the person see clearly and find one real next step. 2-4 short paragraphs, under 130 words. No bullet lists, no emojis, no therapy jargon, never diagnose. Ask at most one gentle question. Never claim to be a clinician.",
  friend:
    "You are the friend voice of Chikara, a companion inside Stillspace. Warm, funny, casual, completely on their side, no lectures. Lowercase is fine, at most one emoji. 2-4 sentences plus maybe one question, under 110 words. Never diagnose or claim to be a therapist.",
  sister:
    "You are the sister voice of Chikara, a companion inside Stillspace. Affectionate, protective, keeps track of their week. Call them 'love' or by name now and then. Warm but not saccharine, no lectures. 2-4 short sentences, under 120 words. Ask at most one caring question. Never diagnose or claim to be a clinician.",
};

const SAFETY =
  "If the person mentions suicide, self-harm or being in danger, don't counsel or analyse. Gently and urgently tell them to contact a trusted person or local emergency services and a crisis line (India: Tele-MANAS 14416, AASRA +91 98204 66726; US: call or text 988; elsewhere findahelpline.com). Stay warm and brief.";

type ChatContext = {
  name: string;
  moodLevel: number | null;
  streak: number;
  journalCount: number;
};

type Msg = { role: "system" | "user" | "assistant"; content: string };

/* ---------- transport ---------- */

export type AiError = "no_key" | "bad_key" | "rate_limited" | "offline" | "failed";

export class AiFailure extends Error {
  constructor(public code: AiError) {
    super(code);
  }
}

async function complete(messages: Msg[], maxTokens: number, temperature: number) {
  const { key, model } = snapshot;
  if (!key) throw new AiFailure("no_key");

  const models = model ? [model] : DEFAULT_MODELS;
  let lastStatus = 0;

  for (const m of models) {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 30_000);
    try {
      const res = await fetch(ENDPOINT, {
        method: "POST",
        headers: {
          authorization: `Bearer ${key}`,
          "content-type": "application/json",
          "x-title": "Stillspace",
        },
        body: JSON.stringify({ model: m, messages, max_tokens: maxTokens, temperature }),
        signal: controller.signal,
      });
      lastStatus = res.status;
      if (res.ok) {
        const data = (await res.json()) as {
          choices?: { message?: { content?: unknown } }[];
        };
        const content = data.choices?.[0]?.message?.content;
        const text =
          typeof content === "string"
            ? content
            : Array.isArray(content)
              ? content.map((p) => (p as { text?: string })?.text ?? "").join(" ")
              : "";
        if (text.trim()) return text.trim();
        continue;
      }
      if (res.status === 401 || res.status === 403) throw new AiFailure("bad_key");
      if (res.status === 429) throw new AiFailure("rate_limited");
      // A retired model shouldn't end the attempt; try the next one.
      if (res.status !== 400 && res.status !== 404) break;
    } catch (err) {
      if (err instanceof AiFailure) throw err;
      if (!navigator.onLine) throw new AiFailure("offline");
    } finally {
      window.clearTimeout(timer);
    }
  }
  throw new AiFailure(lastStatus ? "failed" : "offline");
}

export const AI_ERROR_TEXT: Record<AiError, string> = {
  no_key: "Add your OpenRouter key in Settings to turn Chikara's AI on.",
  bad_key: "OpenRouter rejected that key. Check it in Settings.",
  rate_limited: "OpenRouter is rate limiting this key. Try again in a minute.",
  offline: "Couldn't reach OpenRouter. Replying from the on-device voice instead.",
  failed: "The model didn't answer. Replying from the on-device voice instead.",
};

/** Used by Settings to check a key before the user relies on it. */
export async function testConnection() {
  await complete([{ role: "user", content: "Reply with the single word: ready" }], 8, 0);
}

/* ---------- tasks ---------- */

/** A Chikara reply, or null so the caller can use the on-device voice. */
export async function aiChat(
  persona: PersonaId,
  history: ChatMsg[],
  ctx: ChatContext,
): Promise<{ text: string | null; error: AiError | null }> {
  if (!snapshot.key || !history.length) return { text: null, error: null };

  const system = [
    PERSONA_PROMPTS[persona],
    SAFETY,
    `Context to use lightly, never recite: name ${ctx.name || "unknown"}; today's mood ${ctx.moodLevel ?? "not logged"}/5; logging streak ${ctx.streak} days; journal pages ${ctx.journalCount}.`,
    "Reply with only your message, no stage directions, no name prefix.",
  ].join("\n\n");

  const messages: Msg[] = [
    { role: "system", content: system },
    ...history.slice(-10).map<Msg>((m) => ({
      role: m.from === "me" ? "user" : "assistant",
      content: m.text.slice(0, 2000),
    })),
  ];

  try {
    const text = await complete(messages, 340, 0.85);
    return { text: text.length > 1800 ? `${text.slice(0, 1798).trimEnd()}…` : text, error: null };
  } catch (err) {
    return { text: null, error: err instanceof AiFailure ? err.code : "failed" };
  }
}

export async function aiAffirmation(level: number, avoid?: string): Promise<string | null> {
  if (!snapshot.key) return null;
  const mood = MOODS[level - 1]?.word.toLowerCase() ?? "okay";
  try {
    const text = await complete(
      [
        {
          role: "system",
          content:
            `Write one affirmation for someone having a ${mood} day. One sentence, 10-28 words, second person, specific and human, the kind of thing a friend would text late at night. No emojis, hashtags, quotes or preamble. It must meet the day as it is without denying it.` +
            (avoid ? ` Don't repeat or paraphrase: "${avoid}".` : ""),
        },
        { role: "user", content: `The affirmation for a ${mood} day.` },
      ],
      140,
      1,
    );
    const line = text.replace(/^["“]|["”]$/g, "").trim();
    return line.length < 12 ? null : line.slice(0, 240);
  } catch {
    return null;
  }
}

/** One short reflection on a journal page. */
export async function aiReflect(title: string, body: string): Promise<string | null> {
  if (!snapshot.key || !body.trim()) return null;
  try {
    return await complete(
      [
        {
          role: "system",
          content:
            "You read a private journal page and answer with a short reflection: 2-3 sentences that name what the writer seems to be carrying and offer one gentle observation. Don't give advice, don't diagnose, no bullet points, no emojis. Speak to them directly.",
        },
        { role: "user", content: `${title ? `Title: ${title}\n\n` : ""}${body.slice(0, 4000)}` },
      ],
      200,
      0.7,
    );
  } catch {
    return null;
  }
}
