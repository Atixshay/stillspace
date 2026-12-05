import { useId } from "react";

/** The Stillspace mark: a glass pearl on still water. */
export function Logo({ size = 30, tile = true }: { size?: number; tile?: boolean }) {
  const id = useId().replace(/:/g, "");
  return (
    <svg
      className="logo"
      width={size}
      height={size}
      viewBox="0 0 512 512"
      role="img"
      aria-label="Stillspace"
      focusable="false"
    >
      <defs>
        <linearGradient id={`${id}b`} x1=".15" y1="0" x2=".85" y2="1">
          <stop offset="0" stopColor="#3f6552" />
          <stop offset="1" stopColor="#16251d" />
        </linearGradient>
        <radialGradient id={`${id}o`} cx="38%" cy="30%" r="78%">
          <stop offset="0" stopColor="#fffdf6" />
          <stop offset=".55" stopColor="#e3ecdd" />
          <stop offset="1" stopColor="#9dbca9" />
        </radialGradient>
      </defs>
      {tile && <rect width="512" height="512" rx="116" fill={`url(#${id}b)`} />}
      <g transform="translate(0 8)">
        <ellipse cx="256" cy="356" rx="196" ry="46" fill="none" stroke="#e8efe2" strokeOpacity=".16" strokeWidth="5" />
        <ellipse cx="256" cy="356" rx="138" ry="32" fill="none" stroke="#e8efe2" strokeOpacity=".3" strokeWidth="5" />
        <ellipse cx="256" cy="356" rx="80" ry="18" fill="none" stroke="#e8efe2" strokeOpacity=".55" strokeWidth="5" />
        <circle cx="256" cy="230" r="104" fill={`url(#${id}o)`} />
        <path d="M196 196a74 74 0 0 1 52-40" fill="none" stroke="#fff" strokeOpacity=".9" strokeWidth="12" strokeLinecap="round" />
        <circle cx="214" cy="182" r="6" fill="#fff" fillOpacity=".9" />
      </g>
    </svg>
  );
}
