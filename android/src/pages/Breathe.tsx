import { useEffect, useState } from "react";
import { Icon } from "../components/Icon";
import { navigate } from "../lib/router";

type Phase = { label: string; secs: number; scale: number };
type Tech = { id: string; name: string; meta: string; blurb: string; phases: Phase[] };

const TECHNIQUES: Tech[] = [
  {
    id: "box",
    name: "Box breathing",
    meta: "4 · 4 · 4 · 4",
    blurb: "Steady and even. Good for a racing head.",
    phases: [
      { label: "Breathe in", secs: 4, scale: 1.16 },
      { label: "Hold", secs: 4, scale: 1.16 },
      { label: "Breathe out", secs: 4, scale: 0.74 },
      { label: "Hold", secs: 4, scale: 0.74 },
    ],
  },
  {
    id: "478",
    name: "4-7-8",
    meta: "in 4 · hold 7 · out 8",
    blurb: "A long exhale. Good for lying awake.",
    phases: [
      { label: "Breathe in", secs: 4, scale: 1.16 },
      { label: "Hold", secs: 7, scale: 1.16 },
      { label: "Breathe out", secs: 8, scale: 0.72 },
    ],
  },
  {
    id: "coherent",
    name: "Coherent",
    meta: "5 in · 5 out",
    blurb: "Slow and even. Settles things in about a minute.",
    phases: [
      { label: "Breathe in", secs: 5, scale: 1.16 },
      { label: "Breathe out", secs: 5, scale: 0.74 },
    ],
  },
  {
    id: "sigh",
    name: "Long sigh",
    meta: "4 in · 6 out",
    blurb: "Short in, long out. Quick to feel.",
    phases: [
      { label: "Breathe in", secs: 4, scale: 1.1 },
      { label: "Breathe out", secs: 6, scale: 0.7 },
    ],
  },
];

const GROUND = [
  { n: 5, sense: "see", hint: "Look around and name five things you can see." },
  { n: 4, sense: "feel", hint: "Notice four things you can touch or feel against your skin." },
  { n: 3, sense: "hear", hint: "Listen for three sounds, near or far." },
  { n: 2, sense: "smell", hint: "Find two things you can smell, or recall two you like." },
  { n: 1, sense: "taste", hint: "Notice one thing you can taste." },
];

function Grounding() {
  const [step, setStep] = useState(0);
  const done = step >= GROUND.length;
  const current = GROUND[Math.min(step, GROUND.length - 1)];

  return (
    <section className="card grounding" aria-label="Grounding">
      {done ? (
        <div className="stack-sm" style={{ alignItems: "center", textAlign: "center" }}>
          <h2 className="h2">That's the five senses</h2>
          <p className="muted">Take one slow breath out. Notice how your feet feel on the floor.</p>
          <button className="btn" onClick={() => setStep(0)}>
            Go again
          </button>
        </div>
      ) : (
        <div className="stack-sm" style={{ alignItems: "center", textAlign: "center" }}>
          <p className="tiny">
            Step {step + 1} of {GROUND.length}
          </p>
          <div className="ground-num">{current.n}</div>
          <h2 className="h2">Things you can {current.sense}</h2>
          <p className="muted">{current.hint}</p>
          <div className="row" style={{ justifyContent: "center", marginTop: 6 }}>
            {step > 0 && (
              <button className="btn btn--quiet" onClick={() => setStep(step - 1)}>
                Back
              </button>
            )}
            <button className="btn btn--primary" onClick={() => setStep(step + 1)}>
              {step === GROUND.length - 1 ? "Finish" : "Next"}
            </button>
          </div>
        </div>
      )}
    </section>
  );
}

export function Breathe() {
  const [mode, setMode] = useState<"breathe" | "ground">("breathe");
  const [techId, setTechId] = useState("box");
  const [running, setRunning] = useState(false);
  const [elapsed, setElapsed] = useState(0);

  const tech = TECHNIQUES.find((t) => t.id === techId) ?? TECHNIQUES[0];
  const total = tech.phases.reduce((s, p) => s + p.secs, 0);

  useEffect(() => {
    setRunning(false);
    setElapsed(0);
  }, [techId]);

  useEffect(() => {
    if (!running) return;
    const id = window.setInterval(() => setElapsed((e) => e + 1), 1000);
    return () => window.clearInterval(id);
  }, [running]);

  const cycle = Math.floor(elapsed / total);
  const pos = elapsed % total;

  let acc = 0;
  let active = tech.phases[0];
  for (const phase of tech.phases) {
    if (pos < acc + phase.secs) {
      active = phase;
      break;
    }
    acc += phase.secs;
  }
  const remaining = Math.max(1, acc + active.secs - pos);

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Calm down</p>
        <h1 className="h1">Slow things down</h1>
        <p className="lead">Breathe with the orb, or ground yourself through your senses.</p>
      </header>

      <div className="seg" role="tablist" aria-label="Exercise">
        <button
          role="tab"
          aria-selected={mode === "breathe"}
          className={mode === "breathe" ? "on" : ""}
          onClick={() => setMode("breathe")}
        >
          Breathing
        </button>
        <button
          role="tab"
          aria-selected={mode === "ground"}
          className={mode === "ground" ? "on" : ""}
          onClick={() => setMode("ground")}
        >
          5-4-3-2-1
        </button>
      </div>

      {mode === "ground" && <Grounding />}
      {mode === "breathe" && <>
      <section className="card" style={{ paddingTop: 26 }}>
        <div className="breathe">
          <div className="orb-wrap">
            <span className="orb-ring" aria-hidden="true" />
            <span className="orb-ring orb-ring--2" aria-hidden="true" />
            <div
              className="breath-orb"
              style={{
                transform: `scale(${active.scale})`,
                transitionDuration: `${active.secs}s`,
              }}
              aria-hidden="true"
            >
              <span className="breathe-phase">{active.label}</span>
              <span className="breathe-count">{remaining}</span>
            </div>
          </div>
        </div>

        <p
          aria-live="polite"
          style={{
            textAlign: "center",
            margin: "20px 0 18px",
            fontSize: "0.92rem",
            color: "var(--ink-soft)",
          }}
        >
          {running
            ? `${active.label}, ${remaining}s. ${cycle} round${cycle === 1 ? "" : "s"} done.`
            : "Press start when you're ready."}
        </p>

        <div className="row" style={{ justifyContent: "center", gap: 10 }}>
          <button
            className="btn btn--primary"
            onClick={() => setRunning((r) => !r)}
          >
            {running ? "Pause" : elapsed > 0 ? "Resume" : "Start"}
          </button>
          <button
            className="btn"
            onClick={() => {
              setRunning(false);
              setElapsed(0);
            }}
          >
            Reset
          </button>
        </div>
      </section>

      <section aria-label="Techniques">
        <p className="tiny" style={{ marginBottom: 10 }}>
          Pace
        </p>
        <div className="tech-list">
          {TECHNIQUES.map((t) => (
            <button
              key={t.id}
              className={`tech ${techId === t.id ? "on" : ""}`}
              onClick={() => setTechId(t.id)}
              aria-pressed={techId === t.id}
            >
              <span className="tech-name">{t.name}</span>
              <span className="tech-meta">{t.meta}</span>
              <span style={{ fontSize: "0.78rem", color: "var(--ink-soft)", marginTop: 4 }}>
                {t.blurb}
              </span>
            </button>
          ))}
        </div>
      </section>

      </>}

      <section className="card card--flat">
        <div className="between">
          <div>
            <h2 className="h2">Still weighing on you?</h2>
            <p className="muted" style={{ marginTop: 6 }}>Talk it through with Chikara.</p>
          </div>
          <button className="btn" onClick={() => navigate("chikara")}>
            Open Chikara
            <Icon name="arrow" className="btn-icon" />
          </button>
        </div>
      </section>
    </div>
  );
}
