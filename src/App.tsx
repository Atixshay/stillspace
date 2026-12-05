import { useEffect } from "react";
import { Shell } from "./components/Shell";
import { ToastHost } from "./components/ToastHost";
import { applyPalette, dominantMood } from "./lib/moodTheme";
import { useRoute } from "./lib/router";
import { useStore } from "./lib/store";
import { Affirmations } from "./pages/Affirmations";
import { Breathe } from "./pages/Breathe";
import { Chikara } from "./pages/Chikara";
import { Home } from "./pages/Home";
import { Journal } from "./pages/Journal";
import { Lock } from "./pages/Lock";
import { Mood } from "./pages/Mood";
import { Settings } from "./pages/Settings";
import { Welcome } from "./pages/Welcome";

function pageFor(route: string) {
  switch (route) {
    case "mood":
      return <Mood />;
    case "affirmations":
      return <Affirmations />;
    case "journal":
      return <Journal />;
    case "breathe":
      return <Breathe />;
    case "chikara":
      return <Chikara />;
    case "settings":
      return <Settings />;
    default:
      return <Home />;
  }
}

export default function App() {
  const { state, unlocked } = useStore();
  const route = useRoute();

  const theme = state.settings.theme;
  const level = dominantMood(state.moods);

  const showLock = Boolean(state.pin) && !unlocked;
  const current = route || "home";

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    const color = theme === "dark" ? "#111713" : "#f4f0e7";
    document
      .querySelectorAll('meta[name="theme-color"]')
      .forEach((meta) => meta.setAttribute("content", color));
  }, [theme]);

  useEffect(() => {
    applyPalette(level, theme);
  }, [level, theme]);

  return (
    <div className={`app ${state.settings.reduceMotion ? "reduce-motion" : ""}`}>
      <div className="orbs" aria-hidden="true">
        <div className="orb orb-1" />
        <div className="orb orb-2" />
        <div className="orb orb-3" />
      </div>

      {!state.onboarded ? (
        <Welcome />
      ) : showLock ? (
        <Lock mode="unlock" />
      ) : (
        <Shell route={current}>{pageFor(current)}</Shell>
      )}

      <ToastHost />
    </div>
  );
}
