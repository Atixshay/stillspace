import { useState } from "react";
import { Icon, MoodFace, type IconName } from "../components/Icon";
import { MoodEditor } from "../components/MoodEditor";
import { aiAffirmation, useAiConfig } from "../lib/ai";
import { randomAffirmation } from "../lib/affirmations";
import { lastNDays, timeOfDay, today, weekdayShort, type DayPart } from "../lib/date";
import { moodOf, type MoodLevel } from "../lib/moods";
import { navigate } from "../lib/router";
import { actions, bestStreak, currentStreak, useStore } from "../lib/store";

const GREETING: Record<DayPart, { hi: string; note: string }> = {
  early: { hi: "Early start", note: "Have some water before the day asks anything of you." },
  morning: { hi: "Good morning", note: "Start with the smallest thing. The rest can wait." },
  afternoon: { hi: "Good afternoon", note: "Halfway through. Put one thing down before evening." },
  night: { hi: "Good evening", note: "The day is done. Take a minute to sit." },
  late: { hi: "Still up", note: "Nothing needs solving at this hour. It will keep until morning." },
};

const QUICK: { id: string; icon: IconName; title: string; note: string }[] = [
  { id: "chikara", icon: "spark", title: "Chikara", note: "Mentor, friend or sister" },
  { id: "journal", icon: "book", title: "Journal", note: "Write with soft sound" },
  { id: "breathe", icon: "breath", title: "Breathe", note: "Paced breathing and grounding" },
  { id: "comfort", icon: "heart", title: "Comfort", note: "Gratitude jar and self-care" },
];

export function Home() {
  const { state } = useStore();
  const t = today();
  const entry = state.moods[t];
  const level: MoodLevel = entry?.level ?? 3;
  const streak = currentStreak(state.moods);
  const best = bestStreak(state.moods);
  const { key } = useAiConfig();
  const useAi = Boolean(key) && state.settings.useAi;

  const [aff, setAff] = useState(() => randomAffirmation(entry?.level ?? null));
  const [generating, setGenerating] = useState(false);
  const [intent, setIntent] = useState(state.intentions[t] ?? "");

  const another = () => {
    const local = randomAffirmation(entry?.level ?? null, aff);
    setAff(local);
    if (!useAi) return;
    setGenerating(true);
    void aiAffirmation(level, local).then((line) => {
      setGenerating(false);
      if (line) setAff(line);
    });
  };

  const week = lastNDays(7);
  const mood = moodOf(entry?.level ?? null);
  const greet = GREETING[timeOfDay()];
  const pretty = new Date().toLocaleDateString(undefined, {
    weekday: "long",
    day: "numeric",
    month: "long",
  });

  return (
    <div className="stack" style={{ gap: 22 }}>
      <header className="greet">
        <div className="between" style={{ alignItems: "flex-end" }}>
          <div>
            <p className="tiny">{pretty}</p>
            <h1 className="greet-name">
              {greet.hi}, <em>{state.name || "friend"}</em>
            </h1>
            <p className="greet-note">{greet.note}</p>
          </div>
          <div className="streak-badge" title={`Best run: ${best} days`}>
            <Icon name="flame" className="flame" />
            {streak} day{streak === 1 ? "" : "s"}
          </div>
        </div>
        <p className="lead" style={{ marginTop: 12 }}>
          {mood
            ? `Today is logged as ${mood.word.toLowerCase()}: ${mood.blurb}.`
            : "Nothing logged today yet. One tap is enough."}
        </p>
      </header>

      <section className="card" aria-label="Today's mood">
        <MoodEditor date={t} />
      </section>

      <section className="card card--tight" aria-label="Today's intention">
        <label className="tiny" htmlFor="intent">
          Today's intention
        </label>
        <input
          id="intent"
          className="note-input intent"
          placeholder="Today I'll be gentle by…"
          value={intent}
          maxLength={140}
          onChange={(e) => setIntent(e.target.value)}
          onBlur={() => actions.setIntention(t, intent)}
          onKeyDown={(e) => {
            if (e.key === "Enter") (e.target as HTMLInputElement).blur();
          }}
        />
      </section>

      <section className="card aff-card">
        <div className="between" style={{ alignItems: "baseline" }}>
          <p className="tiny">A line for today</p>
          {generating && <span className="tiny">Writing…</span>}
        </div>
        <p className="hand">“{aff}”</p>
        <div className="row" style={{ marginTop: 16, justifyContent: "space-between" }}>
          <button className="btn btn--sm" onClick={another} disabled={generating}>
            <Icon name="spark" className="btn-icon" />
            Another
          </button>
          <button className="btn btn--quiet btn--sm" onClick={() => navigate("affirmations")}>
            More
            <Icon name="arrow" className="btn-icon" />
          </button>
        </div>
      </section>

      <section aria-label="Where to go">
        <div className="between" style={{ marginBottom: 12 }}>
          <h2 className="h2">Jump to</h2>
        </div>
        <div className="quickgrid">
          {QUICK.map((q) => (
            <button key={q.id} className="quick" onClick={() => navigate(q.id)}>
              <span className="quick-icon">
                <Icon name={q.icon} />
              </span>
              <span className="quick-title">{q.title}</span>
              <span className="quick-note">{q.note}</span>
            </button>
          ))}
        </div>
      </section>

      <section className="card card--tight" aria-label="This week">
        <div className="between" style={{ marginBottom: 10 }}>
          <h2 className="h2">This week</h2>
          <button className="btn btn--quiet btn--sm" onClick={() => navigate("mood")}>
            Full view
            <Icon name="arrow" className="btn-icon" />
          </button>
        </div>
        <div className="row" style={{ gap: 6, justifyContent: "space-between" }}>
          {week.map((d) => {
            const e = state.moods[d];
            const m = moodOf(e?.level ?? null);
            return (
              <button
                key={d}
                className="stack-sm"
                style={{ gap: 6, alignItems: "center", flex: 1, minWidth: 0 }}
                onClick={() => navigate("mood")}
                title={`${weekdayShort(d)}: ${m ? m.word : "not logged"}`}
              >
                <span
                  className="daydot"
                  style={{ background: m ? m.tone : undefined }}
                  aria-hidden="true"
                >
                  {m && <MoodFace level={m.level} />}
                </span>
                <span className="tiny" style={{ fontSize: "0.62rem" }}>
                  {weekdayShort(d).slice(0, 2)}
                </span>
              </button>
            );
          })}
        </div>
      </section>
    </div>
  );
}
