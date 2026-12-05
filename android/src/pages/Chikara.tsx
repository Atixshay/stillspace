import { useEffect, useRef, useState } from "react";
import { Icon } from "../components/Icon";
import { AI_ERROR_TEXT, aiChat, useAiConfig } from "../lib/ai";
import { speak } from "../lib/audio";
import {
  CRISIS_REPLY,
  PERSONAS,
  SAFETY_NOTE,
  isCrisis,
  openingLine,
  personaById,
  respond,
} from "../lib/chikara";
import { clockTime, today } from "../lib/date";
import { currentStreak, actions, useStore, type PersonaId } from "../lib/store";
import { navigate } from "../lib/router";
import { toast } from "../lib/toast";

export function Chikara() {
  const { state } = useStore();
  const persona = state.persona;
  const info = personaById(persona);
  const msgs = state.chats[persona];
  const { key } = useAiConfig();
  const live = Boolean(key) && state.settings.useAi;

  const [text, setText] = useState("");
  const [typing, setTyping] = useState(false);
  const scrollRef = useRef<HTMLDivElement>(null);
  const taRef = useRef<HTMLTextAreaElement>(null);
  const aliveRef = useRef(true);

  useEffect(() => {
    aliveRef.current = true;
    return () => {
      aliveRef.current = false;
    };
  }, []);

  const t = today();
  const ctx = {
    name: state.name,
    moodLevel: state.moods[t]?.level ?? null,
    streak: currentStreak(state.moods),
    journalCount: state.journal.length,
  };

  useEffect(() => {
    const el = scrollRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [msgs.length, typing, persona]);

  const deliver = (to: PersonaId, reply: string) => {
    if (!aliveRef.current) return;
    actions.pushMsg(to, { from: "ai", text: reply });
    setTyping(false);
    if (state.settings.voice) speak(reply.replace(/\n+/g, " ").slice(0, 480));
  };

  const send = async () => {
    const value = text.trim();
    if (!value || typing) return;

    const activePersona = persona;
    const turn = msgs.filter((m) => m.from === "me").length;
    setText("");
    actions.pushMsg(activePersona, { from: "me", text: value });
    setTyping(true);

    if (isCrisis(value)) {
      window.setTimeout(() => deliver(activePersona, CRISIS_REPLY), 700);
      return;
    }

    const localReply = respond(activePersona, value, ctx, turn);

    if (live) {
      const history = [...msgs, { id: "pending", from: "me" as const, text: value, at: Date.now() }];
      const { text: reply, error } = await aiChat(activePersona, history, ctx);
      if (!aliveRef.current) return;
      if (reply) {
        deliver(activePersona, reply);
        return;
      }
      if (error) toast(AI_ERROR_TEXT[error]);
    }

    const delay = 800 + Math.min(1400, value.length * 14);
    window.setTimeout(() => deliver(activePersona, localReply), delay);
  };

  const pickPersona = (id: PersonaId) => {
    actions.setPersona(id);
    setTyping(false);
  };

  return (
    <div className="stack" style={{ gap: 20 }}>
      <header className="stack-sm">
        <p className="tiny">Chikara</p>
        <h1 className="h1">Pick a voice</h1>
        <p className="lead">
          One companion, three ways of talking. Switch whenever you like.
        </p>
      </header>

      <div className="persona-grid" role="group" aria-label="Choose a persona">
        {PERSONAS.map((p) => (
          <button
            key={p.id}
            className={`persona ${persona === p.id ? "on" : ""}`}
            style={{ ["--tone" as string]: p.tone }}
            onClick={() => pickPersona(p.id)}
            aria-pressed={persona === p.id}
          >
            <span className="persona-glyph">
              <Icon name={p.glyph} />
            </span>
            <span className="persona-name">{p.name}</span>
            <span className="persona-blurb">{p.blurb}</span>
          </button>
        ))}
      </div>

      <section className="chat" aria-label={`Chat with ${info.name}`}>
        <header className="chat-head">
          <span className="avatar" style={{ ["--tone" as string]: info.tone }} aria-hidden="true">
            <Icon name={info.glyph} />
          </span>
          <div className="grow">
            <p style={{ margin: 0, fontWeight: 700, fontSize: "0.95rem" }}>{info.name}</p>
            <p style={{ margin: 0, fontSize: "0.78rem", color: "var(--ink-faint)" }}>
              {info.tagline} · {live ? "AI" : "on device"}
            </p>
          </div>
          {msgs.length > 0 && (
            <button
              className="btn btn--quiet btn--sm"
              onClick={() => {
                actions.clearChat(persona);
                toast("Chat cleared.");
              }}
            >
              Clear
            </button>
          )}
        </header>

        <div className="chat-scroll" ref={scrollRef}>
          <div className="msg msg--ai">
            {openingLine(persona, ctx)}
            <div className="msg-time">just now</div>
          </div>

          {msgs.map((m) => (
            <div
              key={m.id}
              className={`msg ${m.from === "me" ? "msg--me" : "msg--ai"}`}
            >
              {m.text}
              <div className="msg-time">{clockTime(m.at)}</div>
            </div>
          ))}

          {typing && (
            <div className="msg msg--ai typing" aria-label="Chikara is typing">
              <span className="dotb" />
              <span className="dotb" />
              <span className="dotb" />
            </div>
          )}
        </div>

        <div className="composer">
          <textarea
            ref={taRef}
            value={text}
            rows={1}
            placeholder="Write a message"
            onChange={(e) => setText(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && !e.shiftKey) {
                e.preventDefault();
                void send();
              }
            }}
            aria-label="Your message"
          />
          <button
            className="send"
            onClick={() => void send()}
            disabled={!text.trim() || typing}
            aria-label="Send message"
          >
            <Icon name="send" />
          </button>
        </div>
      </section>

      <p className="muted" style={{ fontSize: "0.82rem", textAlign: "center" }}>
        {SAFETY_NOTE}{" "}
        {live ? (
          "Messages are sent to OpenRouter with your own key to get a reply."
        ) : (
          <>
            Replies come from the on-device voice and nothing is sent anywhere.{" "}
            <button className="link" onClick={() => navigate("settings")}>
              Add your own AI key
            </button>
          </>
        )}
      </p>
    </div>
  );
}
