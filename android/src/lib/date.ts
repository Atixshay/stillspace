/* Date helpers. All dates are local `YYYY-MM-DD` strings. */

const pad = (n: number) => String(n).padStart(2, "0");

export const iso = (d: Date) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

export const today = () => iso(new Date());

export const parseISO = (s: string) => {
  const [y, m, d] = s.split("-").map(Number);
  return new Date(y, (m ?? 1) - 1, d ?? 1);
};

export const addDays = (s: string, n: number) => {
  const d = parseISO(s);
  d.setDate(d.getDate() + n);
  return iso(d);
};

export const monthKey = (s: string) => s.slice(0, 7);

export const monthLabel = (yyyymm: string) => {
  const [y, m] = yyyymm.split("-").map(Number);
  return new Date(y, m - 1, 1).toLocaleDateString(undefined, {
    month: "long",
    year: "numeric",
  });
};

export const shiftMonth = (yyyymm: string, delta: number) => {
  const [y, m] = yyyymm.split("-").map(Number);
  const d = new Date(y, m - 1 + delta, 1);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`;
};

/** Last `n` days, oldest first, ending today. */
export const lastNDays = (n: number) => {
  const t = today();
  return Array.from({ length: n }, (_, i) => addDays(t, i - (n - 1)));
};

export const weekdayShort = (s: string) =>
  parseISO(s).toLocaleDateString(undefined, { weekday: "short" });

export const dayNum = (s: string) => Number(s.slice(8, 10));

/**
 * Grid for a month: leading blanks for the first weekday, then every day.
 * Weeks start on Monday.
 */
export function monthGrid(yyyymm: string) {
  const [y, m] = yyyymm.split("-").map(Number);
  const first = new Date(y, m - 1, 1);
  const daysInMonth = new Date(y, m, 0).getDate();
  const lead = (first.getDay() + 6) % 7;
  const cells: (string | null)[] = Array.from({ length: lead }, () => null);
  for (let d = 1; d <= daysInMonth; d++) cells.push(`${yyyymm}-${pad(d)}`);
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}

export const friendlyDate = (s: string) => {
  const t = today();
  if (s === t) return "Today";
  if (s === addDays(t, -1)) return "Yesterday";
  return parseISO(s).toLocaleDateString(undefined, {
    weekday: "short",
    day: "numeric",
    month: "short",
  });
};

export type DayPart = "early" | "morning" | "afternoon" | "night" | "late";

/**
 * Five genuinely different moments, because 6am and 2am are not the same room.
 * early 4–6 · morning 7–11 · afternoon 12–16 · night 17–21 · late 22–3
 */
export const timeOfDay = (): DayPart => {
  const h = new Date().getHours();
  if (h >= 4 && h < 7) return "early";
  if (h < 12) return "morning";
  if (h < 17) return "afternoon";
  if (h < 22) return "night";
  return "late";
};

export const clockTime = (ts: number) =>
  new Date(ts).toLocaleTimeString(undefined, {
    hour: "numeric",
    minute: "2-digit",
  });
