import type { ReactNode } from "react";
import { Icon, type IconName } from "./Icon";
import { Logo } from "./Logo";
import { navigate } from "../lib/router";
import { actions, useStore } from "../lib/store";

const NAV: { id: string; label: string; icon: IconName }[] = [
  { id: "home", label: "Home", icon: "home" },
  { id: "mood", label: "Moods", icon: "sun" },
  { id: "affirmations", label: "Affirmations", icon: "stars" },
  { id: "journal", label: "Journal", icon: "book" },
  { id: "breathe", label: "Breathe", icon: "breath" },
  { id: "chikara", label: "Chikara", icon: "spark" },
];

const TABS: { id: string; icon: IconName; label: string }[] = [
  { id: "home", icon: "home", label: "Home" },
  { id: "mood", icon: "sun", label: "Moods" },
  { id: "chikara", icon: "spark", label: "Chikara" },
  { id: "breathe", icon: "breath", label: "Breathe" },
  { id: "journal", icon: "book", label: "Journal" },
];

export function Shell({ route, children }: { route: string; children: ReactNode }) {
  const { state } = useStore();
  const hasPin = Boolean(state.pin);
  const dark = state.settings.theme === "dark";

  return (
    <>
      <div className="topbar">
        <button
          className="brand"
          onClick={() => navigate("home")}
          aria-label="Stillspace home"
        >
          <Logo size={28} />
          Stillspace
        </button>

        <nav className="nav" aria-label="Main">
          {NAV.map((item) => (
            <button
              key={item.id}
              className={route === item.id ? "on" : ""}
              onClick={() => navigate(item.id)}
              aria-current={route === item.id ? "page" : undefined}
            >
              <Icon name={item.icon} className="nav-icon" />
              {item.label}
            </button>
          ))}
        </nav>

        <div className="row" style={{ gap: 6 }}>
          <button
            className="icon-btn theme-toggle"
            title={dark ? "Switch to light" : "Switch to dark"}
            aria-label={dark ? "Switch to light mode" : "Switch to dark mode"}
            onClick={() => actions.toggleTheme()}
          >
            <Icon name={dark ? "sun" : "moon"} className="nav-icon" />
          </button>
          {hasPin && (
            <button
              className="icon-btn"
              title="Lock Stillspace"
              aria-label="Lock Stillspace"
              onClick={() => {
                actions.lock();
              }}
            >
              <Icon name="lock" className="nav-icon" />
            </button>
          )}
          <button
            className="icon-btn"
            title="Settings"
            aria-label="Settings"
            onClick={() => navigate("settings")}
          >
            <Icon name="sliders" className="nav-icon" />
          </button>
        </div>
      </div>

      <main className="screen">{children}</main>

      <nav className="tabbar" aria-label="Sections">
        {TABS.map((tab) => (
          <button
            key={tab.id}
            className={route === tab.id ? "on" : ""}
            onClick={() => navigate(tab.id)}
            aria-label={tab.label}
            aria-current={route === tab.id ? "page" : undefined}
          >
            <Icon name={tab.icon} className="tab-icon" />
            <span className="tab-label">{tab.label}</span>
          </button>
        ))}
      </nav>
    </>
  );
}
