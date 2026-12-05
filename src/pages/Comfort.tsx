import { useState } from "react";
import { Icon, type IconName } from "../components/Icon";
import { lastNDays, today, weekdayShort } from "../lib/date";
import { navigate } from "../lib/router";
import { actions, useStore } from "../lib/store";
import { toast } from "../lib/toast";

const CARE: { id: string; label: string; icon: IconName }[] = [
  { id: "water", label: "Water", icon: "drop" },
  { id: "meal", label: "A real meal", icon: "cup" },
  { id: "move", label: "Moved a little", icon: "walk" },
  { id: "air", label: "Fresh air", icon: "wind" },
  { id: "reach", label: "Reached out", icon: "bubble" },
  { id: "sleep", label: "Early wind-down", icon: "moon" },
];

const MARBLES = ["#f2cf7e", "#eba383", "#a9cda3", "#e8b77a", "#d9a0a6", "#9fc2c0"];

function Jar({ count }: { count: number }) {
  const shown = Math.min(count, 28);
  return (
    <svg className="jar" viewBox="0 0 120 140" role="img" aria-label={`Jar with ${count} notes`}>
      <path className="jar-glass" d="M32 22h56v10c14 6 20 16 20 30v54a12 12 0 0 1-12 12H24a12 12 0 0 1-12-12V62c0-14 6-24 20-30z" />
      <rect className="jar-lid" x="30" y="10" width="60" height="14" rx="6" />
      {Array.from({ length: shown }, (_, i) => {
        const row = Math.floor(i / 7);
        const col = i % 7;
        return (
          <circle
            key={i}
            cx={25 + col * 11.8 + (row % 2) * 5.5}
            cy={122 - row * 11.5}
            r="6.2"
            fill={MARBLES[i % MARBLES.length]}
            className="marble"
            style={{ animationDelay: `${(i % 7) * 40}ms` }}
          />
        );
      })}
      <path className="jar-shine" d="M24 52c0-8 4-13 10-17" />
    </svg>
  );
}

export function Comfort() {
  const { state } = useStore();
  const t = today();
  const [text, setText] = useState("");
  const [pulled, setPulled] = useState<string | null>(null);
  const [showAll, setShowAll] = useState(false);

  const done = state.care[t] ?? [];
  const list = showAll ? state.gratitude : state.gratitude.slice(0, 5);

  const add = () => {
    if (!text.trim()) return;
    actions.addGratitude(text);
    setText("");
    setPulled(null);
    toast("Added to the jar.");
  };

  const pull = () => {
    if (!state.gratitude.length) return;
    const pick = state.gratitude[Math.floor(Math.random() * state.gratitude.length)];
    setPulled(pick.text);
  };

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Comfort</p>
        <h1 className="h1">Small things that help</h1>
        <p className="lead">Keep a jar of good moments and tick off the basics of looking after yourself.</p>
      </header>

      <section className="card" aria-label="Gratitude jar">
        <div className="jar-row">
          <Jar count={state.gratitude.length} />
          <div className="stack-sm" style={{ flex: 1, minWidth: 0 }}>
            <h2 className="h2">Gratitude jar</h2>
            <p className="muted" style={{ fontSize: "0.9rem" }}>
              {state.gratitude.length === 0
                ? "Drop in one small good thing. On a hard day, pull one out."
                : `${state.gratitude.length} good thing${state.gratitude.length === 1 ? "" : "s"} saved.`}
            </p>
            <button className="btn btn--sm" onClick={pull} disabled={!state.gratitude.length}>
              <Icon name="heart" className="btn-icon" />
              Pull one out
            </button>
          </div>
        </div>

        {pulled && (
          <div className="reflection pulled" key={pulled}>
            <p className="tiny">From your jar</p>
            <p className="hand">“{pulled}”</p>
          </div>
        )}

        <div className="row" style={{ marginTop: 16, flexWrap: "nowrap" }}>
          <input
            className="note-input"
            style={{ flex: 1, minWidth: 0, minHeight: 46 }}
            placeholder="A small good thing"
            value={text}
            maxLength={160}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") add();
            }}
            aria-label="A good thing"
          />
          <button className="btn btn--primary" onClick={add} disabled={!text.trim()}>
            Add
          </button>
        </div>

        {list.length > 0 && (
          <div className="stack-sm" style={{ marginTop: 14 }}>
            {list.map((g) => (
              <div className="gratitude-item" key={g.id}>
                <span>{g.text}</span>
                <button
                  className="icon-btn icon-btn--sm"
                  onClick={() => actions.removeGratitude(g.id)}
                  aria-label="Remove from jar"
                >
                  <Icon name="x" />
                </button>
              </div>
            ))}
            {state.gratitude.length > 5 && (
              <button className="btn btn--quiet btn--sm" onClick={() => setShowAll((v) => !v)}>
                {showAll ? "Show fewer" : `Show all ${state.gratitude.length}`}
              </button>
            )}
          </div>
        )}
      </section>

      <section className="card" aria-label="Self-care">
        <div className="between" style={{ marginBottom: 12 }}>
          <div>
            <p className="tiny">Today</p>
            <h2 className="h2">Self-care</h2>
          </div>
          <span className="chip">
            {done.length} of {CARE.length}
          </span>
        </div>
        <div className="caregrid">
          {CARE.map((c) => {
            const on = done.includes(c.id);
            return (
              <button
                key={c.id}
                className={`care ${on ? "on" : ""}`}
                onClick={() => actions.toggleCare(t, c.id)}
                aria-pressed={on}
              >
                <Icon name={c.icon} className="care-icon" />
                <span>{c.label}</span>
                {on && <Icon name="check" className="care-check" />}
              </button>
            );
          })}
        </div>

        <div className="row" style={{ marginTop: 16, justifyContent: "space-between", gap: 4 }}>
          {lastNDays(7).map((d) => {
            const n = (state.care[d] ?? []).length;
            return (
              <div key={d} className="stack-sm" style={{ alignItems: "center", gap: 6, flex: 1 }}>
                <span
                  className="daydot"
                  style={{
                    width: 30,
                    height: 30,
                    background: n ? `color-mix(in srgb, var(--accent) ${Math.min(80, 15 + n * 13)}%, transparent)` : undefined,
                    color: n > 3 ? "var(--on-accent)" : undefined,
                    fontSize: "0.78rem",
                    fontWeight: 700,
                  }}
                >
                  {n || ""}
                </span>
                <span className="tiny" style={{ fontSize: "0.62rem" }}>
                  {weekdayShort(d).slice(0, 2)}
                </span>
              </div>
            );
          })}
        </div>
      </section>

      <button className="quick quick--wide" onClick={() => navigate("affirmations")}>
        <span className="quick-icon">
          <Icon name="stars" />
        </span>
        <span>
          <span className="quick-title">Affirmations</span>
          <span className="quick-note" style={{ display: "block" }}>
            A fresh line for the day you're having
          </span>
        </span>
        <Icon name="arrow" className="btn-icon" />
      </button>
    </div>
  );
}
