import { useEffect, useRef, useState } from "react";
import { registerToast } from "../lib/toast";

export function ToastHost() {
  const [msg, setMsg] = useState<string | null>(null);
  const timer = useRef<number | undefined>(undefined);

  useEffect(() => {
    registerToast((next) => {
      setMsg(next);
      window.clearTimeout(timer.current);
      timer.current = window.setTimeout(() => setMsg(null), 2800);
    });
    return () => {
      registerToast(null);
      window.clearTimeout(timer.current);
    };
  }, []);

  if (!msg) return null;
  return (
    <div className="toast" role="status" aria-live="polite">
      {msg}
    </div>
  );
}
