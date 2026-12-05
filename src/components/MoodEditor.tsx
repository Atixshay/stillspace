import { useEffect, useState } from "react";
import { MoodFace } from "./Icon";
import { friendlyDate } from "../lib/date";
import { MOODS, MOOD_TAGS, type MoodLevel } from "../lib/moods";
import { actions, useStore } from "../lib/store";
import { toast } from "../lib/toast";

const ENERGY_WORDS = ["Drained", "Low", "Steady", "Charged", "Buzzing"];
const energyWord = (v: number) => ENERGY_WORDS[Math.min(4, Math.floor(v / 20))];

export function MoodEditor({ date }: { date: string }) {
  const { state } = useStore();
  const entry = state.moods[date];

  const [level, setLevel] = useState<MoodLevel | null>(entry?.level ?? null);
  const [note, setNote] = useState(entry?.note ?? "");
  const [tags, setTags] = useState<string[]>(entry?.tags ?? []);
  const [energy, setEnergy] = useState<number>(entry?.energy ?? 50);

  useEffect(() => {
    const e = state.moods[date];
    setLevel(e?.level ?? null);
    setNote(e?.note ?? "");
    setTags(e?.tags ?? []);
    setEnergy(e?.energy ?? 50);
  }, [date, state.moods]);

  const toggleTag = (tag: string) =>
    setTags((prev) =>
      prev.includes(tag) ? prev.filter((t) => t !== tag) : [...prev, tag],
    );

  const pick = (next: MoodLevel) => {
    setLevel(next);
    actions.setMood(date, next, note, tags, energy);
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
        <div className="between">
          <label className="tiny" htmlFor={`energy-${date}`}>
            Energy
          </label>
          <span className="slider-value">{energyWord(energy)}</span>
        </div>
        <input
          id={`energy-${date}`}
          className="slider"
          type="range"
          min={0}
          max={100}
          step={1}
          value={energy}
          style={{ ["--fill" as string]: `${energy}%` }}
          disabled={!level}
          onChange={(e) => setEnergy(Number(e.target.value))}
          onPointerUp={() => level && actions.setMood(date, level, note, tags, energy)}
          onKeyUp={() => level && actions.setMood(date, level, note, tags, energy)}
          aria-label="Energy level"
        />
        <div className="slider-ends">
          <span>Drained</span>
          <span>Buzzing</span>
        </div>
        {!level && <p className="muted" style={{ fontSize: "0.8rem" }}>Pick a mood first, then set your energy.</p>}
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
              actions.setMood(date, level, note, tags, energy);
              toast("Saved.");
            }}
          >
            Save note
          </button>
        </div>
      </div>
    </div>
  );
}
