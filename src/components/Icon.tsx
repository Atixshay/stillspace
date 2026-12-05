import type { ReactNode } from "react";

export type IconName =
  | "home"
  | "sun"
  | "spark"
  | "breath"
  | "book"
  | "lock"
  | "sliders"
  | "moon"
  | "send"
  | "trash"
  | "check"
  | "play"
  | "pause"
  | "volume"
  | "arrow"
  | "back"
  | "key"
  | "eye"
  | "eye-off"
  | "search"
  | "download"
  | "upload"
  | "flame"
  | "leaf"
  | "bubble"
  | "radio"
  | "rain"
  | "wave"
  | "stars"
  | "chart"
  | "target"
  | "heart"
  | "jar"
  | "more"
  | "drop"
  | "cup"
  | "wind"
  | "walk"
  | "x";

const PATHS: Record<IconName, ReactNode> = {
  home: (
    <>
      <path d="M4 11.6 12 5l8 6.6" />
      <path d="M6 10.4V19a1 1 0 0 0 1 1h3.5v-5.2h3V20H17a1 1 0 0 0 1-1v-8.6" />
    </>
  ),
  sun: (
    <>
      <circle cx="12" cy="12" r="4" />
      <path d="M12 3v2M12 19v2M4.2 4.2l1.4 1.4M18.4 18.4l1.4 1.4M3 12h2M19 12h2M4.2 19.8l1.4-1.4M18.4 5.6l1.4-1.4" />
    </>
  ),
  spark: (
    <>
      <path d="M12 3.5 13.8 9l5.2 1.8-5.2 1.9L12 18l-1.8-5.3L5 10.8 10.2 9z" />
      <path d="M18.5 15.5 19.2 17.6 21.3 18.3 19.2 19 18.5 21.1 17.8 19 15.7 18.3 17.8 17.6z" />
    </>
  ),
  breath: (
    <>
      <path d="M3.5 12c2.4-3.6 5-3.6 7.4 0s5 3.6 7.4 0" />
      <path d="M3.5 17c2.4-3.6 5-3.6 7.4 0s5 3.6 7.4 0" opacity=".55" />
      <circle cx="17.5" cy="6.5" r="2" />
    </>
  ),
  book: (
    <>
      <path d="M5 4.5h10.5A2.5 2.5 0 0 1 18 7v13H7.5A2.5 2.5 0 0 1 5 17.5z" />
      <path d="M8.5 8.5h6M8.5 12h6" opacity=".6" />
    </>
  ),
  lock: (
    <>
      <rect x="5" y="10.5" width="14" height="9.5" rx="2.5" />
      <path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5" />
    </>
  ),
  sliders: (
    <>
      <path d="M5 7.5h9M17.5 7.5H19M5 16.5h3M11.5 16.5H19" />
      <circle cx="15.5" cy="7.5" r="2" />
      <circle cx="9.5" cy="16.5" r="2" />
    </>
  ),
  moon: <path d="M19.5 14.4A7.5 7.5 0 0 1 9.6 4.5a7.5 7.5 0 1 0 9.9 9.9z" />,
  send: <path d="M12 19V5M6 11l6-6 6 6" />,
  trash: (
    <>
      <path d="M5 7h14M10 7V5h4v2M7 7l.8 12a1 1 0 0 0 1 .9h6.4a1 1 0 0 0 1-.9L17 7" />
      <path d="M10.5 11v5M13.5 11v5" opacity=".6" />
    </>
  ),
  check: <path d="m5.5 12.5 4.2 4.2 8.8-9.4" />,
  play: <path d="M8 5.5v13l10.5-6.5z" />,
  pause: (
    <>
      <path d="M9 5.5v13" />
      <path d="M15 5.5v13" />
    </>
  ),
  volume: (
    <>
      <path d="M4.5 9.5h3l4-3.5v12l-4-3.5h-3z" />
      <path d="M15.5 9a4 4 0 0 1 0 6" />
    </>
  ),
  arrow: <path d="M5 12h14M13 6l6 6-6 6" />,
  back: <path d="M19 12H5M11 6l-6 6 6 6" />,
  key: (
    <>
      <circle cx="8.5" cy="14.5" r="3.5" />
      <path d="m11 12 8-8M16 7l2.5 2.5M14 9l2 2" />
    </>
  ),
  eye: (
    <>
      <path d="M2.8 12S6.2 6 12 6s9.2 6 9.2 6-3.4 6-9.2 6S2.8 12 2.8 12z" />
      <circle cx="12" cy="12" r="2.6" />
    </>
  ),
  "eye-off": (
    <>
      <path d="M4 4l16 16" />
      <path d="M9.9 6.2A9 9 0 0 1 12 6c5.8 0 9.2 6 9.2 6a15 15 0 0 1-3 3.6M6.6 7.6A15 15 0 0 0 2.8 12S6.2 18 12 18a9 9 0 0 0 3.2-.6" />
    </>
  ),
  search: (
    <>
      <circle cx="11" cy="11" r="6" />
      <path d="m20 20-4.2-4.2" />
    </>
  ),
  download: <path d="M12 4v11M7 11l5 5 5-5M5 20h14" />,
  upload: <path d="M12 16V5M7 9l5-5 5 5M5 20h14" />,
  flame: (
    <path d="M12 3c.6 3.2 4.5 5 4.5 9.6a4.5 4.5 0 0 1-9 0c0-1.9.9-3.1 1.9-4.1.3 1.1.9 1.8 1.7 2.1C11 8.6 10.8 5.8 12 3z" />
  ),
  leaf: (
    <>
      <path d="M5 19c0-8 4.5-13.5 14-14 0 9.5-5.5 14-13.5 14" />
      <path d="M5 19c2.5-4.5 5.5-7.5 9-9.5" opacity=".6" />
    </>
  ),
  bubble: (
    <>
      <circle cx="10" cy="14" r="5.5" />
      <circle cx="17.5" cy="7" r="2.5" />
      <path d="M7.6 12.2a3 3 0 0 1 2-1.2" opacity=".6" />
    </>
  ),
  radio: (
    <>
      <rect x="3.5" y="8" width="17" height="11" rx="2.5" />
      <path d="m7 8 9.5-4" />
      <circle cx="15.5" cy="13.5" r="2.5" />
      <path d="M7 12h3M7 15h3" opacity=".6" />
    </>
  ),
  rain: (
    <>
      <path d="M7 15.5a4 4 0 0 1-.4-8 5.5 5.5 0 0 1 10.6 1.3A3.4 3.4 0 0 1 17 15.5z" />
      <path d="M9 18.5l-.8 2M13 18.5l-.8 2M17 18.5l-.8 2" opacity=".6" />
    </>
  ),
  wave: (
    <>
      <path d="M3 10c2.2-2.6 4.4-2.6 6.6 0s4.4 2.6 6.6 0 3.2-1.6 4.8 0" />
      <path d="M3 15c2.2-2.6 4.4-2.6 6.6 0s4.4 2.6 6.6 0 3.2-1.6 4.8 0" opacity=".55" />
    </>
  ),
  stars: (
    <>
      <path d="M8.5 4.5 9.6 8l3.4 1.2L9.6 10.4 8.5 14 7.4 10.4 4 9.2 7.4 8z" />
      <path d="M17 12.5l.8 2.3 2.2.8-2.2.8-.8 2.3-.8-2.3-2.2-.8 2.2-.8z" />
    </>
  ),
  chart: (
    <>
      <path d="M5 19V9M12 19V5M19 19v-7" />
    </>
  ),
  target: (
    <>
      <circle cx="12" cy="12" r="8" />
      <circle cx="12" cy="12" r="4" opacity=".6" />
      <circle cx="12" cy="12" r="1" />
    </>
  ),
  heart: <path d="M12 19.5S4.5 15 4.5 9.6A3.9 3.9 0 0 1 12 8a3.9 3.9 0 0 1 7.5 1.6c0 5.4-7.5 9.9-7.5 9.9z" />,
  jar: (
    <>
      <path d="M8.5 4.5h7M9 4.5v2.2c-2 .9-3 2.4-3 4.3v6.5A2.5 2.5 0 0 0 8.5 20h7a2.5 2.5 0 0 0 2.5-2.5V11c0-1.9-1-3.4-3-4.3V4.5" />
      <path d="M9.5 15.5h.01M13 13.5h.01M14.5 16.8h.01M11 17.8h.01" strokeWidth="2.4" />
    </>
  ),
  more: (
    <>
      <circle cx="6.5" cy="12" r="1.2" />
      <circle cx="12" cy="12" r="1.2" />
      <circle cx="17.5" cy="12" r="1.2" />
    </>
  ),
  drop: <path d="M12 4c3 3.7 5.5 6.4 5.5 9.5a5.5 5.5 0 0 1-11 0C6.5 10.4 9 7.7 12 4z" />,
  cup: (
    <>
      <path d="M5 9h11v5a4.5 4.5 0 0 1-4.5 4.5h-2A4.5 4.5 0 0 1 5 14z" />
      <path d="M16 10.5h1.500a2 2 0 0 1 0 4H16M8.500 4.5c-.6.8.6 1.6 0 2.5M12 4.5c-.6.8.6 1.6 0 2.5" />
    </>
  ),
  wind: <path d="M3.500 9h10a2.5 2.5 0 1 0-2.400-3.100M3.500 13h14a2.5 2.5 0 1 1-2.400 3.100M3.500 17h6" />,
  walk: (
    <>
      <circle cx="13" cy="5" r="1.8" />
      <path d="M12.5 8.500 10 12l3 2.5-1 5M12.5 8.500l3 2.5 2-.5M10 12l-3 1.500" />
    </>
  ),
  x: <path d="M6 6l12 12M18 6 6 18" />,
};

export function Icon({ name, className }: { name: IconName; className?: string }) {
  return (
    <svg
      className={className}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {PATHS[name]}
    </svg>
  );
}

/** Line-drawn mood faces, one per level, replacing system emoji. */
export function MoodFace({ level, className }: { level: number; className?: string }) {
  const mouth: Record<number, string> = {
    1: "M8.4 16.2q3.6-2.8 7.2 0",
    2: "M8.8 15.6q3.2-1.4 6.4 0",
    3: "M9 15.4h6",
    4: "M8.6 14.6q3.4 2.4 6.8 0",
    5: "M7.8 13.8q4.2 4.4 8.4 0",
  };
  const brow = level === 1 ? <path d="M8 8.6l2.2.9M16 8.6l-2.2.9" opacity=".7" /> : null;
  return (
    <svg
      className={className}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.6"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <circle cx="12" cy="12" r="8.6" />
      <circle cx="9.1" cy="10.6" r=".6" fill="currentColor" />
      <circle cx="14.9" cy="10.6" r=".6" fill="currentColor" />
      {brow}
      <path d={mouth[level] ?? mouth[3]} />
    </svg>
  );
}
