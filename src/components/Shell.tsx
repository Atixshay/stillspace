import { useEffect, useState, type ReactNode } from "react";
import { Icon, type IconName } from "./Icon";
import { Logo } from "./Logo";
import { navigate } from "../lib/router";
import { actions, useStore } from "../lib/store";

/** Desktop top navigation. */
const NAV: { id: string; label: string; icon: IconName }[] = [
  { id: "home", label: "Home", icon: "home" },
  { id: "mood", label: "Moods", icon: "sun" },
  { id: "journal", label: "Journal", icon: "book" },
  { id: "breathe", label: "Breathe", icon: "breath" },
  { id: "chikara", label: "Chikara", icon: "spark" },
  { id: "comfort", label: "Comfort", icon: "heart" },
];

/** Phone tab bar. The last slot opens a sheet with everything else. */
const TABS: { id: string; icon: IconName; label: string }[] = [
  { id: "home", icon: "home", label: "Home" },
  { id: "mood", icon: "sun", label: "Moods" },
  { id: "journal", icon: "book", label: "Journal" },
  { id: "chikara", icon: "spark", label: "Chikara" },
];

const MORE: { id: string; icon: IconName; label: string }[] = [
  { id: "breathe", icon: "breath", label: "Breathe" },
  { id: "comfort", icon: "heart", label: "Comfort" },
  { id: "affirmations", icon: "stars", label: "Affirmations" },
  { id: "settings", icon: "sliders", label: "Settings" },
];

export function Shell({ route, children }: { route: string; children: ReactNode }) {
  const { state } = useStore();
  const hasPin = Boolean(state.pin);
  const dark = state.settings.theme === "dark";
  const [moreOpen, setMoreOpen] = useState(false);

  // The sheet closes whenever the page changes.
  useEffect(() => setMoreOpen(false), [route]);

  const tabIndex = TABS.findIndex((t) => t.id === route);
  const inMore = MORE.some((m) => m.id === route);
  const activeIndex = inMore ? TABS.length : Math.max(0, tabIndex);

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

      {moreOpen && (
        <>
          <button className="sheet-scrim" aria-label="Close menu" onClick={() => setMoreOpen(false)} />
          <div className="sheet" role="menu" aria-label="More">
            {MORE.map((m) => (
              <button
                key={m.id}
                role="menuitem"
                className={`sheet-item ${route === m.id ? "on" : ""}`}
                onClick={() => navigate(m.id)}
              >
                <span className="sheet-icon">
                  <Icon name={m.icon} />
                </span>
                {m.label}
              </button>
            ))}
          </div>
        </>
      )}

      <nav
        className="tabbar"
        aria-label="Sections"
        style={{ ["--i" as string]: activeIndex }}
      >
        <span className="tab-pill" aria-hidden="true" />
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
        <button
          className={inMore || moreOpen ? "on" : ""}
          onClick={() => setMoreOpen((v) => !v)}
          aria-label="More"
          aria-expanded={moreOpen}
        >
          <Icon name="more" className="tab-icon" />
          <span className="tab-label">More</span>
        </button>
      </nav>
    </>
  );
}
