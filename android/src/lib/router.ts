import { useEffect, useState } from "react";

const read = () => window.location.hash.replace(/^#\/?/, "").replace(/\/$/, "");

export function navigate(route: string) {
  const next = `#/${route}`;
  if (window.location.hash === next) return;
  window.location.hash = next;
}

export function useRoute() {
  const [route, setRoute] = useState(read);
  useEffect(() => {
    const onChange = () => {
      setRoute(read());
      window.scrollTo({ top: 0, behavior: "smooth" });
    };
    window.addEventListener("hashchange", onChange);
    return () => window.removeEventListener("hashchange", onChange);
  }, []);
  return route;
}
