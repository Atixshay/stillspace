import { useCallback, useEffect, useState } from "react";
import { Icon } from "../components/Icon";
import { Logo } from "../components/Logo";
import { hashPin, actions, useStore } from "../lib/store";
import { toast } from "../lib/toast";

const KEYS = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del"];

type Mode = "unlock" | "set" | "remove";

export function Lock({ mode = "unlock", onDone }: { mode?: Mode; onDone?: () => void }) {
  const { state } = useStore();
  const [digits, setDigits] = useState("");
  const [stage, setStage] = useState<"first" | "confirm">("first");
  const [firstPin, setFirstPin] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);

  const fail = () => {
    setError(true);
    window.setTimeout(() => {
      setError(false);
      setDigits("");
    }, 520);
  };

  const finish = useCallback(async () => {
    setBusy(true);
    try {
      if (mode === "unlock") {
        const hash = await hashPin(digits, state.salt);
        if (hash === state.pin) {
          actions.unlock();
        } else {
          fail();
        }
      } else if (mode === "remove") {
        const hash = await hashPin(digits, state.salt);
        if (hash === state.pin) {
          actions.setPin(null);
          toast("Personal lock removed.");
          onDone?.();
        } else {
          fail();
        }
      } else {
        if (stage === "first") {
          setFirstPin(digits);
          setStage("confirm");
          setDigits("");
        } else if (digits === firstPin) {
          const hash = await hashPin(digits, state.salt);
          actions.setPin(hash);
          actions.unlock();
          toast("Lock set.");
          onDone?.();
        } else {
          setStage("first");
          setFirstPin("");
          toast("Codes didn't match. Try again.");
          fail();
        }
      }
    } finally {
      setBusy(false);
      if (mode !== "set" || stage === "confirm") setDigits("");
    }
  }, [digits, mode, state.pin, state.salt, stage, firstPin, onDone]);

  useEffect(() => {
    if (digits.length === 4 && !busy) void finish();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [digits]);

  const press = (key: string) => {
    if (busy) return;
    if (key === "del") {
      setDigits((d) => d.slice(0, -1));
      return;
    }
    if (!key) return;
    setDigits((d) => (d.length >= 4 ? d : d + key));
  };

  const title =
    mode === "unlock"
      ? "Welcome back"
      : mode === "set"
        ? stage === "first"
          ? "Set a 4-digit lock"
          : "Once more, to be sure"
        : "Enter your lock to remove it";

  const sub =
    mode === "unlock"
      ? "Enter your code to continue."
      : mode === "set"
        ? "Stored as a hash on this device only."
        : "Removing the lock means anyone with this device can open Stillspace.";

  return (
    <div className="lock">
      <div className="card lock-card">
        <div className="lock-logo">
          <Logo size={56} />
        </div>
        <h1 className="h2">{title}</h1>
        <p className="muted" style={{ marginTop: 8, fontSize: "0.88rem" }}>
          {sub}
        </p>

        <div className="pin-dots" aria-label={`${digits.length} of 4 digits`}>
          {[0, 1, 2, 3].map((i) => (
            <span
              key={i}
              className={`dot ${digits.length > i ? "on" : ""} ${error ? "err" : ""}`}
            />
          ))}
        </div>

        <div className="keypad">
          {KEYS.map((key, i) =>
            key === "" ? (
              <span key={`gap-${i}`} />
            ) : (
              <button
                key={key}
                className={`key ${key === "del" ? "key--ghost" : ""}`}
                onClick={() => press(key)}
                aria-label={key === "del" ? "Delete last digit" : key}
              >
                {key === "del" ? <Icon name="back" className="key-icon" /> : key}
              </button>
            ),
          )}
        </div>

        {mode === "set" && (
          <button
            className="btn btn--quiet btn--sm"
            style={{ marginTop: 14 }}
            onClick={() => {
              setStage("first");
              setFirstPin("");
              setDigits("");
              onDone?.();
            }}
          >
            Cancel
          </button>
        )}
      </div>
    </div>
  );
}
