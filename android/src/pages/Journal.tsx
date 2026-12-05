import { useEffect, useState } from "react";
import { Icon, MoodFace } from "../components/Icon";
import { aiReflect, useAiConfig } from "../lib/ai";
import { SCENES, ambience, speak, speechAvailable } from "../lib/audio";
import { clockTime, friendlyDate, iso } from "../lib/date";
import { MOODS, type MoodLevel } from "../lib/moods";
import { actions, useStore, type JournalEntry } from "../lib/store";
import { toast } from "../lib/toast";

const PROMPTS = [
  "What actually happened today, in plain words?",
  "What was I carrying that wasn't mine?",
  "One thing I'd tell myself from a week ago.",
  "Who or what made today a little softer?",
  "What am I pretending is fine?",
  "Something small I'm looking forward to.",
  "What do I want to remember about today in a year?",
  "The feeling I couldn't name out loud.",
];

const WHISPERS = [
  "It's just you here. Let the pen be slow tonight.",
  "Drop your shoulders. They've probably been up by your ears all day.",
  "You don't have to write anything clever. Only what's true.",
  "Whatever happened today, you can leave it on the page.",
  "No one is grading this. There's no audience.",
  "If the words won't come, write the weather. It still counts.",
  "You made it to this part of the day.",
];

export function Journal() {
  const { state } = useStore();
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [mood, setMood] = useState<MoodLevel | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);

  const [playing, setPlaying] = useState(ambience.playing);
  const [whisper, setWhisper] = useState(0);
  const [confirmDelete, setConfirmDelete] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  const [reflection, setReflection] = useState<string | null>(null);
  const [reflecting, setReflecting] = useState(false);
  const { key } = useAiConfig();

  const scene = state.settings.scene;
  const needle = query.trim().toLowerCase();
  const shown = needle
    ? state.journal.filter((e) => `${e.title} ${e.body}`.toLowerCase().includes(needle))
    : state.journal;

  useEffect(() => {
    ambience.setVolume(state.settings.volume);
  }, [state.settings.volume]);

  const toggle = () => {
    if (playing) {
      ambience.stop();
      setPlaying(false);
    } else {
      ambience.play(scene);
      setPlaying(true);
    }
  };

  const chooseScene = (id: string) => {
    actions.setSettings({ scene: id });
    if (playing) ambience.play(id);
  };

  const reflect = async () => {
    setReflecting(true);
    setReflection(null);
    const out = await aiReflect(title, body);
    setReflecting(false);
    if (out) setReflection(out);
    else toast("Couldn't get a reflection. Check your key in Settings.");
  };

  const reset = () => {
    setReflection(null);
    setTitle("");
    setBody("");
    setMood(null);
    setEditingId(null);
  };

  const save = () => {
    if (!body.trim() && !title.trim()) {
      toast("Write a line first.");
      return;
    }
    if (editingId) {
      actions.updateJournal(editingId, { title, body, mood });
      toast("Page updated.");
    } else {
      actions.addJournal({ title, body, mood });
      toast("Page saved.");
    }
    reset();
  };

  const openEntry = (entry: JournalEntry) => {
    setEditingId(entry.id);
    setTitle(entry.title);
    setBody(entry.body);
    setMood(entry.mood);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Journal corner</p>
        <h1 className="h1">A page with no audience</h1>
        <p className="lead">Write with ambient sound behind you. Nothing leaves this device.</p>
      </header>

      <div className="journal-grid">
        <section className="card" aria-label="Write">
          <div className="between" style={{ marginBottom: 12 }}>
            <input
              className="title-input"
              placeholder="Untitled"
              value={title}
              maxLength={80}
              onChange={(e) => setTitle(e.target.value)}
              aria-label="Entry title"
            />
            {editingId && (
              <span className="chip chip--on" style={{ flex: "none" }}>
                editing
              </span>
            )}
          </div>

          <textarea
            className="editor"
            placeholder="Start anywhere"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            aria-label="Journal entry"
          />

          <div className="row" style={{ marginTop: 14, justifyContent: "space-between" }}>
            <div className="row" style={{ gap: 4 }}>
              {MOODS.map((m) => (
                <button
                  key={m.level}
                  className="icon-btn"
                  style={{
                    width: 34,
                    height: 34,
                    background: mood === m.level ? m.tone : undefined,
                  }}
                  onClick={() => setMood(mood === m.level ? null : m.level)}
                  aria-pressed={mood === m.level}
                  aria-label={`Tag this page as ${m.word}`}
                  title={m.word}
                >
                  <MoodFace level={m.level} className="icon-btn-face" />
                </button>
              ))}
            </div>
            <div className="row">
              {(title || body) && (
                <button className="btn btn--quiet btn--sm" onClick={reset}>
                  Clear
                </button>
              )}
              {key && body.trim().length > 40 && (
                <button className="btn btn--sm" onClick={() => void reflect()} disabled={reflecting}>
                  <Icon name="spark" className="btn-icon" />
                  {reflecting ? "Reading…" : "Reflect"}
                </button>
              )}
              <button className="btn btn--primary btn--sm" onClick={save}>
                {editingId ? "Update" : "Save page"}
              </button>
            </div>
          </div>
          {reflection && (
            <div className="reflection">
              <p className="tiny">A reflection</p>
              <p>{reflection}</p>
            </div>
          )}
        </section>

        <div className="stack">
          <section className="card card--tight player" aria-label="Ambience">
            <div className="between">
              <div>
                <p className="tiny">Sound</p>
                <h2 className="h2" style={{ fontSize: "1.1rem" }}>
                  {SCENES.find((s) => s.id === scene)?.label ?? "Lo-fi hum"}
                </h2>
              </div>
              <button
                className="play-big"
                onClick={toggle}
                aria-label={playing ? "Stop ambience" : "Play ambience"}
              >
                <Icon name={playing ? "pause" : "play"} />
              </button>
            </div>

            <div className="sound-list">
              {SCENES.map((s) => (
                <button
                  key={s.id}
                  className={`sound-btn ${scene === s.id ? "on" : ""}`}
                  onClick={() => chooseScene(s.id)}
                  aria-pressed={scene === s.id}
                >
                  <Icon name={s.icon} className="sound-icon" />
                  <span className="grow">
                    <span style={{ display: "block" }}>{s.label}</span>
                    <span style={{ fontSize: "0.74rem", color: "var(--ink-faint)", fontWeight: 500 }}>
                      {s.note}
                    </span>
                  </span>
                </button>
              ))}
            </div>

            <div className="row" style={{ gap: 10 }}>
              <Icon name="volume" className="btn-icon" />
              <input
                className="slider grow"
                type="range"
                min={0}
                max={100}
                value={Math.round(state.settings.volume * 100)}
                onChange={(e) =>
                  actions.setSettings({ volume: Number(e.target.value) / 100 })
                }
                aria-label="Volume"
              />
              <span className="tiny" style={{ minWidth: 30, textAlign: "right" }}>
                {Math.round(state.settings.volume * 100)}
              </span>
            </div>
            <p className="muted" style={{ fontSize: "0.76rem" }}>
              Generated on your device. No files, no streaming.
            </p>
          </section>

          <section className="card card--tight" aria-label="Soft voice">
            <p className="tiny">Soft voice</p>
            <p
              style={{
                fontFamily: "var(--hand)",
                fontSize: "1.32rem",
                lineHeight: 1.3,
                margin: "8px 0 14px",
                color: "var(--accent-deep)",
              }}
            >
              “{WHISPERS[whisper % WHISPERS.length]}”
            </p>
            <div className="row">
              <button
                className="btn btn--sm"
                onClick={() => {
                  if (!speechAvailable()) {
                    toast("This device has no speech voice.");
                    return;
                  }
                  speak(WHISPERS[whisper % WHISPERS.length]);
                  setWhisper((w) => w + 1);
                }}
              >
                Read aloud
              </button>
              <button
                className="btn btn--quiet btn--sm"
                onClick={() => setWhisper((w) => w + 1)}
              >
                Next
              </button>
            </div>
          </section>
        </div>
      </div>

      <section aria-label="Prompts">
        <p className="tiny" style={{ marginBottom: 10 }}>
          Prompts
        </p>
        <div className="chips">
          {PROMPTS.map((p) => (
            <button
              key={p}
              className="chip"
              onClick={() => {
                setBody((b) => (b ? `${b}\n\n${p}\n` : `${p}\n`));
                document.querySelector<HTMLTextAreaElement>(".editor")?.focus();
              }}
            >
              {p}
            </button>
          ))}
        </div>
      </section>

      <section aria-label="Past pages">
        <div className="between" style={{ marginBottom: 12 }}>
          <h2 className="h2">Past pages</h2>
          <span className="chip">{state.journal.length}</span>
        </div>
        {state.journal.length > 0 && (
          <label className="search">
            <Icon name="search" className="search-icon" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search your pages"
              aria-label="Search pages"
            />
            {query && (
              <button className="search-clear" onClick={() => setQuery("")} aria-label="Clear search">
                <Icon name="x" />
              </button>
            )}
          </label>
        )}
        {state.journal.length === 0 ? (
          <p className="muted">No pages yet.</p>
        ) : shown.length === 0 ? (
          <p className="muted">Nothing matches that search.</p>
        ) : (
          <div className="stack-sm">
            {shown.map((entry) => (
              <div key={entry.id} className="row" style={{ gap: 8 }}>
                <button
                  className={`entry grow ${editingId === entry.id ? "entry--on" : ""}`}
                  onClick={() => openEntry(entry)}
                >
                  <span className="entry-date">
                    {friendlyDate(iso(new Date(entry.at)))} · {clockTime(entry.at)}
                  </span>
                  <span className="entry-title">
                    {entry.title.trim() || entry.body.trim().split("\n")[0] || "Untitled page"}
                  </span>
                  <span className="entry-snip">
                    {entry.body.trim().replace(/\s+/g, " ").slice(0, 110) || "—"}
                  </span>
                </button>
                <button
                  className="icon-btn"
                  onClick={() => {
                    if (confirmDelete === entry.id) {
                      actions.deleteJournal(entry.id);
                      if (editingId === entry.id) reset();
                      setConfirmDelete(null);
                      toast("Page deleted.");
                    } else {
                      setConfirmDelete(entry.id);
                      window.setTimeout(() => setConfirmDelete(null), 3000);
                    }
                  }}
                  aria-label="Delete page"
                  title={confirmDelete === entry.id ? "Tap again to delete" : "Delete page"}
                  data-armed={confirmDelete === entry.id ? "true" : undefined}
                >
                  <Icon name={confirmDelete === entry.id ? "check" : "trash"} />
                </button>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
