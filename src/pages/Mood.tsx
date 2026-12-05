import { useState } from "react";
import { Icon, MoodFace } from "../components/Icon";
import { MoodEditor } from "../components/MoodEditor";
import {
  addDays,
  dayNum,
  friendlyDate,
  lastNDays,
  monthGrid,
  monthKey,
  monthLabel,
  shiftMonth,
  today,
  weekdayShort,
} from "../lib/date";
import { MOODS, moodOf } from "../lib/moods";
import { insights, monthStats, useStore } from "../lib/store";

type Tab = "day" | "week" | "month" | "patterns";

const WEEK_HEAD = ["M", "T", "W", "T", "F", "S", "S"];

export function Mood() {
  const { state } = useStore();
  const [tab, setTab] = useState<Tab>("day");
  const [date, setDate] = useState(today());
  const [month, setMonth] = useState(monthKey(today()));

  const t = today();
  const week = lastNDays(7);
  const weekLogged = week.filter((d) => state.moods[d]).length;
  const weekAvg =
    week.reduce((sum, d) => sum + (state.moods[d]?.level ?? 0), 0) / (weekLogged || 1);

  const stats = monthStats(state.moods, state.journal, month);
  const found = insights(state.moods);
  const dom = moodOf(stats.dominant);

  const summary = (() => {
    if (!stats.logged || !stats.average) return "Nothing logged this month yet.";
    const a = stats.average;
    const feel = a < 2.4 ? "a heavy" : a < 3.2 ? "a middling" : "a lighter";
    return `${stats.logged} of ${stats.days} days logged, averaging ${a.toFixed(1)} out of 5. ${feel[0].toUpperCase()}${feel.slice(1)} month.`;
  })();

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Mood tracker</p>
        <h1 className="h1">How the days are going</h1>
        <p className="lead">One tap is a complete entry. Notes and tags are optional.</p>
      </header>

      <div className="seg" role="tablist" aria-label="Mood views">
        {(["day", "week", "month", "patterns"] as Tab[]).map((id) => (
          <button
            key={id}
            role="tab"
            aria-selected={tab === id}
            className={tab === id ? "on" : ""}
            onClick={() => setTab(id)}
          >
            {id === "day" ? "Day" : id === "week" ? "Week" : id === "month" ? "Month" : "Patterns"}
          </button>
        ))}
      </div>

      {tab === "day" && (
        <section className="card">
          <div className="row" style={{ justifyContent: "space-between", marginBottom: 14 }}>
            <button
              className="btn btn--quiet btn--sm"
              onClick={() => setDate(addDays(date, -1))}
              aria-label="Previous day"
            >
              <Icon name="back" className="btn-icon" />
              {friendlyDate(addDays(date, -1))}
            </button>
            <button
              className="btn btn--quiet btn--sm"
              disabled={date >= t}
              onClick={() => setDate(addDays(date, 1))}
              aria-label="Next day"
            >
              {date < t ? friendlyDate(addDays(date, 1)) : "Today"}
              <Icon name="arrow" className="btn-icon" />
            </button>
          </div>
          <MoodEditor date={date} />
        </section>
      )}

      {tab === "week" && (
        <section className="card">
          <div className="between">
            <div>
              <p className="tiny">Last seven days</p>
              <h2 className="h2">
                {weekLogged} of 7 days logged
              </h2>
            </div>
            <span className="chip">
              average {weekLogged ? weekAvg.toFixed(1) : "—"}/5
            </span>
          </div>

          <div className="weekchart">
            {week.map((d) => {
              const e = state.moods[d];
              const m = moodOf(e?.level ?? null);
              return (
                <button
                  key={d}
                  className="wcol"
                  onClick={() => {
                    setDate(d);
                    setTab("day");
                  }}
                  aria-label={`${friendlyDate(d)}: ${m ? m.word : "not logged"}`}
                >
                  <span className="wtrack">
                    <span
                      className={`wbar ${m ? "" : "wbar--empty"}`}
                      style={{
                        height: m ? `${(e!.level / 5) * 100}%` : "12%",
                        ["--tone" as string]: m?.tone ?? "transparent",
                      }}
                    />
                  </span>
                  <span className="wface" aria-hidden="true">
                    {m ? <MoodFace level={m.level} /> : null}
                  </span>
                  <span className={`wday ${d === t ? "wday--today" : ""}`}>
                    {weekdayShort(d).slice(0, 2)}
                  </span>
                </button>
              );
            })}
          </div>

          <p className="muted" style={{ marginTop: 16, fontSize: "0.9rem" }}>
            {weekLogged === 0
              ? "Nothing logged this week yet."
              : weekAvg >= 3.4
                ? "A lighter week than most."
                : weekAvg >= 2.4
                  ? "A mixed week."
                  : "A heavy week. Go easy on yourself."}
          </p>
        </section>
      )}

      {tab === "patterns" && (
        <section className="card" aria-label="Patterns">
          {found.logged < 7 ? (
            <div className="stack-sm">
              <h2 className="h2">Not enough data yet</h2>
              <p className="muted">
                Patterns show up after about a week of logging. You have {found.logged} so far.
              </p>
            </div>
          ) : (
            <div className="stack">
              <div>
                <p className="tiny">Across {found.logged} logged days</p>
                <h2 className="h2">What the numbers say</h2>
              </div>

              <div className="report">
                <div className="stat">
                  <div className="stat-value">{found.average.toFixed(1)}</div>
                  <div className="stat-label">Average</div>
                </div>
                <div className="stat">
                  <div className="stat-value">{found.bestDay ?? "—"}</div>
                  <div className="stat-label">Best weekday</div>
                </div>
                <div className="stat">
                  <div className="stat-value">{found.hardestDay ?? "—"}</div>
                  <div className="stat-label">Hardest weekday</div>
                </div>
                <div className="stat">
                  <div className="stat-value">{found.best}</div>
                  <div className="stat-label">Longest streak</div>
                </div>
                {found.energy !== null && (
                  <div className="stat">
                    <div className="stat-value">{Math.round(found.energy)}</div>
                    <div className="stat-label">Avg energy / 100</div>
                  </div>
                )}
              </div>

              <div className="stack-sm">
                <p className="tiny">Average mood by weekday</p>
                <div className="dist">
                  {found.weekdays.map((d) => (
                    <div className="dist-row" key={d.name}>
                      <span className="dist-label">{d.name}</span>
                      <span className="dist-track">
                        <span
                          className="dist-fill"
                          style={{
                            width: `${d.avg ? (d.avg / 5) * 100 : 0}%`,
                            display: "block",
                            ["--tone" as string]: "var(--accent)",
                          }}
                        />
                      </span>
                      <span style={{ textAlign: "right" }}>{d.avg ? d.avg.toFixed(1) : "—"}</span>
                    </div>
                  ))}
                </div>
              </div>

              {found.tags.length > 0 && (
                <div className="stack-sm">
                  <p className="tiny">Tags and how those days felt</p>
                  <div className="dist">
                    {found.tags.map((t) => (
                      <div className="dist-row" key={t.tag}>
                        <span className="dist-label">{t.tag}</span>
                        <span className="dist-track">
                          <span
                            className="dist-fill"
                            style={{
                              width: `${(t.avg / 5) * 100}%`,
                              display: "block",
                              ["--tone" as string]: "var(--accent-2)",
                            }}
                          />
                        </span>
                        <span style={{ textAlign: "right" }}>{t.avg.toFixed(1)}</span>
                      </div>
                    ))}
                  </div>
                  <p className="muted" style={{ fontSize: "0.82rem" }}>
                    Tags that appear on at least two days. Correlation only; a tag
                    being low doesn't mean it caused anything.
                  </p>
                </div>
              )}
            </div>
          )}
        </section>
      )}

      {tab === "month" && (
        <>
          <section className="card">
            <div className="monthbar">
              <button
                className="btn btn--quiet btn--sm monthbar__nav"
                onClick={() => setMonth(shiftMonth(month, -1))}
                aria-label="Previous month"
              >
                <Icon name="back" className="btn-icon" />
                <span className="monthbar__word">{monthLabel(shiftMonth(month, -1))}</span>
              </button>
              <h2 className="h2 monthbar__title">{monthLabel(month)}</h2>
              <button
                className="btn btn--quiet btn--sm monthbar__nav monthbar__next"
                disabled={month >= monthKey(t)}
                onClick={() => setMonth(shiftMonth(month, 1))}
                aria-label="Next month"
              >
                <span className="monthbar__word">{monthLabel(shiftMonth(month, 1))}</span>
                <Icon name="arrow" className="btn-icon" />
              </button>
            </div>

            <div className="cal" style={{ marginBottom: 6 }}>
              {WEEK_HEAD.map((d, i) => (
                <span className="cal-head" key={`${d}-${i}`}>
                  {d}
                </span>
              ))}
            </div>
            <div className="cal">
              {monthGrid(month).map((d, i) => {
                if (!d) return <span key={`b-${i}`} className="cal-cell cal-cell--blank" />;
                const e = state.moods[d];
                const m = moodOf(e?.level ?? null);
                const isToday = d === t;
                return (
                  <button
                    key={d}
                    className={`cal-cell ${m ? "cal-cell--logged" : ""} ${isToday ? "cal-cell--today" : ""}`}
                    style={{ background: m ? m.tone : undefined }}
                    onClick={() => {
                      setDate(d);
                      setTab("day");
                    }}
                    title={`${friendlyDate(d)}${m ? `: ${m.word}` : ""}`}
                    aria-label={`${friendlyDate(d)}${m ? `: ${m.word}` : ": not logged"}`}
                  >
                    {m ? (
                      <MoodFace level={m.level} className="cal-face" />
                    ) : (
                      dayNum(d)
                    )}
                  </button>
                );
              })}
            </div>
          </section>

          <section className="card" aria-label="Monthly mood report">
            <div className="between" style={{ marginBottom: 14 }}>
              <div>
                <p className="tiny">Monthly report</p>
                <h2 className="h2">
                  {dom ? `Mostly ${dom.word.toLowerCase()}` : "Nothing yet"}
                </h2>
              </div>
              <span className="chip">{stats.logged} days</span>
            </div>

            <p className="muted" style={{ marginBottom: 16 }}>
              {summary}
            </p>

            <div className="report" style={{ marginBottom: 18 }}>
              <div className="stat">
                <div className="stat-value">
                  {stats.average ? stats.average.toFixed(1) : "—"}
                  <span style={{ fontSize: "0.85rem", color: "var(--ink-faint)" }}>
                    /5
                  </span>
                </div>
                <div className="stat-label">Average</div>
              </div>
              <div className="stat">
                <div className="stat-value">{stats.logged}</div>
                <div className="stat-label">Days logged</div>
              </div>
              <div className="stat">
                <div className="stat-value">{stats.journalCount}</div>
                <div className="stat-label">Journal pages</div>
              </div>
              <div className="stat">
                <div className="stat-value">
                  {stats.best ? dayNum(stats.best) : "—"}
                </div>
                <div className="stat-label">Lightest day</div>
              </div>
            </div>

            <div className="dist">
              {MOODS.map((m) => {
                const count = stats.counts[m.level] ?? 0;
                const pct = stats.logged ? (count / stats.logged) * 100 : 0;
                return (
                  <div className="dist-row" key={m.level}>
                    <span className="dist-label">
                      <MoodFace level={m.level} className="chip-face" />
                      {m.word}
                    </span>
                    <span className="dist-track">
                      <span
                        className="dist-fill"
                        style={{
                          width: `${pct}%`,
                          ["--tone" as string]: m.tone,
                          minWidth: count ? 6 : 0,
                          display: "block",
                        }}
                      />
                    </span>
                    <span style={{ textAlign: "right" }}>{count}</span>
                  </div>
                );
              })}
            </div>
          </section>
        </>
      )}
    </div>
  );
}
