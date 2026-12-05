import { useState } from "react";
import { Logo } from "../components/Logo";
import { navigate } from "../lib/router";
import { actions } from "../lib/store";

export function Welcome() {
  const [name, setName] = useState("");

  const start = () => {
    actions.completeOnboarding(name.trim() || "friend");
    navigate("home");
  };

  return (
    <div className="welcome">
      <div className="hero">
        <Logo size={84} />

        <h1 className="hero-title">
          A quiet place to <em>pause</em>.
        </h1>

        <p className="hero-sub">
          Log how your days feel, write in a journal with soft sound behind it,
          breathe through the tight moments, and talk to Chikara in whichever
          voice you need.
        </p>

        <div className="hero-form">
          <input
            className="note-input"
            placeholder="What should I call you?"
            value={name}
            maxLength={24}
            onChange={(e) => setName(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") start();
            }}
            aria-label="Your name"
          />
          <button className="btn btn--primary" onClick={start}>
            Begin
          </button>
        </div>

        <p className="hero-note">
          Everything stays on this device. No account, no analytics. Chikara's
          AI is optional and only runs if you add your own key.
        </p>
      </div>
    </div>
  );
}
