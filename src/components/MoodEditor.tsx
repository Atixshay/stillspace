import { useEffect, useState } from "react";
import { MoodFace } from "./Icon";
import { friendlyDate } from "../lib/date";
import { MOODS, MOOD_TAGS, type MoodLevel } from "../lib/moods";
import { actions, useStore } from "../lib/store";
import { toast } from "../lib/toast";

export function MoodEditor({ date }: { date: string }) {
  const { state } = useStore();
  const entry = state.moods[date];

  const [level, setLevel] = useState<MoodLevel | null>(entry?.level ?? null);
  const [note, setNote] = useState(entry?.note ?? "");
  const [tags, setTags] = useState<string[]>(entry?.tags ?? []);

  useEffect(() => {
    const e = state.moods[date];
    setLevel(e?.level ?? null);
    setNote(e?.note ?? "");
    setTags(e?.tags ?? []);
  }, [date, state.moods]);

  const toggleTag = (tag: string) =>
    setTags((prev) =>
      prev.includes(tag) ? prev.filter((t) => t !== tag) : [...prev, tag],
    );

  const pick = (next: MoodLevel) => {
    setLevel(next);
    actions.setMood(date, next, note, tags);
    toast(`Logged: ${MOODS[next - 1].word.toLowerCase()}.`);
  };

  return (
    <div className="stack">
      <div className="between">
        <div>
          <p className="tiny">Mood</p>
          <h2 className="h2">{friendlyDate(date)}</h2>
        </div>
        {entry && (
          <button
            className="btn btn--quiet btn--sm"
            onClick={() => {
              actions.clearMood(date);
              toast("Day cleared.");
            }}
          >
            Clear day
          </button>
        )}
      </div>

      <div className="moodpick" role="group" aria-label="Choose a mood">
        {MOODS.map((mood) => (
          <button
            key={mood.level}
            className={`mood-btn ${level === mood.level ? "on" : ""}`}
            style={{ ["--tone" as string]: mood.tone }}
            onClick={() => pick(mood.level)}
            aria-pressed={level === mood.level}
            title={mood.blurb}
          >
            <MoodFace level={mood.level} className="face" />
            <span className="word">{mood.word}</span>
          </button>
        ))}
      </div>

      <div className="stack-sm">
        <p className="tiny">What was around it</p>
        <div className="chips">
          {MOOD_TAGS.map((tag) => (
            <button
              key={tag}
              className={`chip ${tags.includes(tag) ? "chip--on" : ""}`}
              onClick={() => toggleTag(tag)}
              aria-pressed={tags.includes(tag)}
            >
              {tag}
            </button>
          ))}
        </div>
      </div>

      <div className="stack-sm">
        <textarea
          className="note-input"
          placeholder="A line about the day (optional)"
          value={note}
          maxLength={400}
          onChange={(e) => setNote(e.target.value)}
        />
        <div className="row" style={{ justifyContent: "flex-end" }}>
          <button
            className="btn btn--sm"
            disabled={!level}
            onClick={() => {
              if (!level) return;
              actions.setMood(date, level, note, tags);
              toast("Note saved.");
            }}
          >
            Save note
          </button>
        </div>
      </div>
    </div>
  );
}
