import { useState } from "react";
import { aiAffirmation } from "../lib/ai";
import { affirmationFor, dailyAffirmation, toneLabel } from "../lib/affirmations";
import { today } from "../lib/date";
import { Icon, MoodFace } from "../components/Icon";
import { MOODS, type MoodLevel } from "../lib/moods";
import { speak, speechAvailable } from "../lib/audio";
import { useStore } from "../lib/store";
import { useAiConfig } from "../lib/ai";
import { toast } from "../lib/toast";

export function Affirmations() {
  const { state } = useStore();
  const t = today();
  const level = (state.moods[t]?.level ?? 3) as MoodLevel;
  const [forLevel, setForLevel] = useState<MoodLevel>(level);
  const [line, setLine] = useState(() => dailyAffirmation(t, level));
  const [busy, setBusy] = useState(false);
  const { key } = useAiConfig();
  const useAi = Boolean(key) && state.settings.useAi;

  const generate = (nextLevel: MoodLevel, avoid?: string) => {
    const local = affirmationFor(nextLevel, avoid);
    setLine(local);
    if (!useAi) return;

    setBusy(true);
    void aiAffirmation(nextLevel, local).then((fresh) => {
      setBusy(false);
      if (fresh) setLine(fresh);
    });
  };

  const next = () => generate(forLevel, line);

  const say = () => {
    if (!speechAvailable()) {
      toast("This device has no speech voice.");
      return;
    }
    speak(line);
  };

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Affirmations</p>
        <h1 className="h1">Lines for the day you're having</h1>
        <p className="lead">
          Matched to your mood, so they fit the day instead of glossing over it.
        </p>
      </header>

      <div className="chips" role="group" aria-label="Pick a mood">
        {MOODS.map((m) => (
          <button
            key={m.level}
            className={`chip ${forLevel === m.level ? "chip--on" : ""}`}
            onClick={() => {
              setForLevel(m.level);
              generate(m.level, line);
            }}
            aria-pressed={forLevel === m.level}
          >
            <MoodFace level={m.level} className="chip-face" />
            {m.word}
          </button>
        ))}
      </div>

      <div className="aff-stage">
        <div>
          <p className="aff-quote" key={line}>
            “{line}”
          </p>
          <div className="aff-meta">
            <span className="chip chip--on">{toneLabel(forLevel)}</span>
            {busy && <span className="chip">Writing…</span>}
          </div>
        </div>
      </div>

      <div className="row" style={{ justifyContent: "center" }}>
        <button className="btn btn--primary" onClick={next} disabled={busy}>
          <Icon name="spark" className="btn-icon" />
          Another
        </button>
        <button className="btn" onClick={say}>
          <Icon name="volume" className="btn-icon" />
          Read aloud
        </button>
      </div>

      <p className="muted" style={{ textAlign: "center", fontSize: "0.86rem" }}>
        {useAi
          ? "Written by the model you connected in Settings."
          : "Reading aloud uses your device's own voice. Nothing is uploaded."}
      </p>
    </div>
  );
}
