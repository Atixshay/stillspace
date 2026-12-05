import { useEffect, useRef, useState } from "react";
import { Icon } from "../components/Icon";
import {
  AI_ERROR_TEXT,
  AiFailure,
  DEFAULT_MODELS,
  clearAiKey,
  maskKey,
  saveAiConfig,
  testConnection,
  useAiConfig,
} from "../lib/ai";
import { SCENES } from "../lib/audio";
import { SAFETY_NOTE } from "../lib/chikara";
import { actions, useStore } from "../lib/store";
import { THEMES, themeVars, getTheme } from "../lib/themes";
import { toast } from "../lib/toast";
import { Lock } from "./Lock";

type InstallPrompt = Event & {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed" }>;
};

function Switch({
  on,
  onClick,
  label,
}: {
  on: boolean;
  onClick: () => void;
  label: string;
}) {
  return (
    <button
      className={`switch ${on ? "on" : ""}`}
      role="switch"
      aria-checked={on}
      aria-label={label}
      onClick={onClick}
    />
  );
}

export function Settings() {
  const { state } = useStore();
  const [name, setName] = useState(state.name);
  const [flow, setFlow] = useState<null | "set" | "remove">(null);
  const [wipeArmed, setWipeArmed] = useState(false);
  const config = useAiConfig();
  const auto = !getTheme(state.settings.themeId);
  const [keyDraft, setKeyDraft] = useState("");
  const [modelDraft, setModelDraft] = useState(config.model);
  const [reveal, setReveal] = useState(false);
  const [checking, setChecking] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);
  const [installPrompt, setInstallPrompt] = useState<InstallPrompt | null>(null);

  useEffect(() => setName(state.name), [state.name]);

  useEffect(() => {
    const onPrompt = (event: Event) => {
      event.preventDefault();
      setInstallPrompt(event as InstallPrompt);
    };
    window.addEventListener("beforeinstallprompt", onPrompt);
    return () => window.removeEventListener("beforeinstallprompt", onPrompt);
  }, []);

  if (flow) {
    return (
      <div className="stack">
        <button className="btn btn--quiet btn--sm" onClick={() => setFlow(null)}>
          <Icon name="back" className="btn-icon" />
          Settings
        </button>
        <Lock mode={flow} onDone={() => setFlow(null)} />
      </div>
    );
  }

  const exportData = () => {
    try {
      const blob = new Blob([JSON.stringify(state, null, 2)], {
        type: "application/json",
      });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "stillspace-backup.json";
      a.click();
      URL.revokeObjectURL(url);
      toast("Backup downloaded.");
    } catch {
      toast("Couldn't create the backup.");
    }
  };

  const connect = async () => {
    const key = keyDraft.trim() || config.key;
    if (!key) return;
    saveAiConfig(key, modelDraft);
    setKeyDraft("");
    setChecking(true);
    try {
      await testConnection();
      toast("Connected. Chikara will use your key.");
    } catch (err) {
      toast(AI_ERROR_TEXT[err instanceof AiFailure ? err.code : "failed"]);
    } finally {
      setChecking(false);
    }
  };

  const importData = async (file: File | undefined) => {
    if (!file) return;
    const ok = actions.restore(await file.text());
    toast(ok ? "Backup restored." : "That doesn't look like a Stillspace backup.");
    if (fileRef.current) fileRef.current.value = "";
  };

  const install = async () => {
    if (!installPrompt) return;
    await installPrompt.prompt();
    const choice = await installPrompt.userChoice;
    if (choice.outcome === "accepted") toast("Installing Stillspace…");
    setInstallPrompt(null);
  };

  return (
    <div className="stack" style={{ gap: 18 }}>
      <header className="stack-sm">
        <p className="tiny">Settings</p>
        <h1 className="h1">Settings</h1>
      </header>

      <section className="card">
        <h2 className="h2" style={{ marginBottom: 6 }}>
          Appearance
        </h2>
        <p className="muted" style={{ marginBottom: 14, fontSize: "0.9rem" }}>
          Pick a colour theme, or choose Auto and let the colours follow the
          moods you've logged over the last two weeks.
        </p>
        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Mode</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              {auto ? "Used by Auto" : "Set by the theme you picked"}
            </p>
          </div>
          <div className="seg" role="group" aria-label="Mode">
            {(["light", "dark"] as const).map((mode) => (
              <button
                key={mode}
                className={auto && state.settings.theme === mode ? "on" : ""}
                onClick={() => actions.setSettings({ themeId: "auto", theme: mode })}
                aria-pressed={auto && state.settings.theme === mode}
              >
                {mode === "light" ? "Light" : "Dark"}
              </button>
            ))}
          </div>
        </div>

        <p className="tiny" style={{ margin: "16px 0 10px" }}>
          Themes{!auto && getTheme(state.settings.themeId) ? `: ${getTheme(state.settings.themeId)?.name}` : ""}
        </p>
        <div className="themegrid" role="group" aria-label="Colour theme">
          <button
            className={`theme-tile ${auto ? "on" : ""}`}
            onClick={() => actions.setThemeId("auto")}
            aria-pressed={auto}
          >
            <span
              className="theme-swatch"
              style={{
                background:
                  "conic-gradient(from 200deg, #e8b878, #eba383, #a9cda3, #9fc2c0, #d9a0a6, #e8b878)",
              }}
            />
            <span className="theme-name">Auto</span>
            {auto && <Icon name="check" className="theme-check" />}
          </button>
          {THEMES.map((t) => {
            const v = themeVars(t);
            const on = state.settings.themeId === t.id;
            return (
              <button
                key={t.id}
                className={`theme-tile ${on ? "on" : ""}`}
                onClick={() => actions.setThemeId(t.id)}
                aria-pressed={on}
              >
                <span className="theme-swatch" style={{ background: t.bg }}>
                  <span className="sw-card" style={{ background: v["--paper"] }} />
                  <span className="sw-dot" style={{ background: t.accent, left: 12 }} />
                  <span className="sw-dot" style={{ background: t.accent2, left: 32 }} />
                  <span className="sw-dot" style={{ background: t.glow, left: 52 }} />
                </span>
                <span className="theme-name">{t.name}</span>
                {on && <Icon name="check" className="theme-check" />}
              </button>
            );
          })}
        </div>

        <div className="setting" style={{ marginTop: 14 }}>
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Reduce motion</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              Stops background drift and floating animation.
            </p>
          </div>
          <Switch
            label="Reduced motion"
            on={state.settings.reduceMotion}
            onClick={() =>
              actions.setSettings({ reduceMotion: !state.settings.reduceMotion })
            }
          />
        </div>
      </section>

      <section className="card">
        <h2 className="h2" style={{ marginBottom: 12 }}>
          Your name
        </h2>
        <div className="row">
          <input
            className="note-input grow"
            style={{ minHeight: 46 }}
            value={name}
            maxLength={24}
            onChange={(e) => setName(e.target.value)}
            aria-label="Your name"
            placeholder="your name"
          />
          <button
            className="btn"
            onClick={() => {
              actions.setName(name);
              toast("Saved.");
            }}
            disabled={name.trim() === state.name}
          >
            Save
          </button>
        </div>
      </section>

      <section className="card">
        <div className="between" style={{ marginBottom: 6 }}>
          <h2 className="h2">Chikara AI</h2>
          <span className={`chip ${config.key ? "chip--on" : ""}`}>
            {config.key ? "Connected" : "Off"}
          </span>
        </div>
        <p className="muted" style={{ marginBottom: 14, fontSize: "0.9rem" }}>
          Add your own OpenRouter key and Chikara, your daily affirmation and
          journal reflections are written by a model. The key stays on this
          device and goes straight to OpenRouter. Without one, Chikara answers
          from the on-device voice.
        </p>

        {config.key && (
          <div className="setting">
            <div>
              <p style={{ margin: 0, fontWeight: 600 }}>Saved key</p>
              <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
                {maskKey(config.key)}
              </p>
            </div>
            <button
              className="btn btn--quiet btn--sm"
              onClick={() => {
                clearAiKey();
                setKeyDraft("");
                toast("Key removed from this device.");
              }}
            >
              Remove
            </button>
          </div>
        )}

        <div className="stack-sm" style={{ marginTop: 12 }}>
          <label className="field-label" htmlFor="api-key">
            {config.key ? "Replace key" : "OpenRouter API key"}
          </label>
          <div className="secret">
            <input
              id="api-key"
              className="note-input"
              type={reveal ? "text" : "password"}
              value={keyDraft}
              onChange={(e) => setKeyDraft(e.target.value)}
              placeholder="sk-or-v1-…"
              autoComplete="off"
              autoCapitalize="none"
              spellCheck={false}
            />
            <button
              className="icon-btn"
              onClick={() => setReveal((r) => !r)}
              aria-label={reveal ? "Hide key" : "Show key"}
            >
              <Icon name={reveal ? "eye-off" : "eye"} />
            </button>
          </div>

          <label className="field-label" htmlFor="api-model">
            Model (optional)
          </label>
          <input
            id="api-model"
            className="note-input"
            list="model-list"
            value={modelDraft}
            onChange={(e) => setModelDraft(e.target.value)}
            placeholder={DEFAULT_MODELS[0]}
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
          />
          <datalist id="model-list">
            {DEFAULT_MODELS.map((m) => (
              <option key={m} value={m} />
            ))}
          </datalist>
          <p className="muted" style={{ fontSize: "0.8rem" }}>
            Leave the model empty to try a few free ones in turn. Get a key at openrouter.ai/keys.
          </p>
        </div>

        <div className="row" style={{ marginTop: 12, justifyContent: "flex-end" }}>
          <button
            className="btn btn--primary btn--sm"
            onClick={() => void connect()}
            disabled={checking || (!keyDraft.trim() && !config.key)}
          >
            {checking ? "Testing…" : keyDraft.trim() ? "Save and test" : "Test connection"}
          </button>
        </div>

        <div className="setting" style={{ marginTop: 12 }}>
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Use AI when available</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              Off keeps every reply and quote on this device.
            </p>
          </div>
          <Switch
            label="Use AI when available"
            on={state.settings.useAi}
            onClick={() => actions.setSettings({ useAi: !state.settings.useAi })}
          />
        </div>
      </section>

      <section className="card">
        <h2 className="h2" style={{ marginBottom: 6 }}>
          Privacy
        </h2>
        <p className="muted" style={{ marginBottom: 14, fontSize: "0.9rem" }}>
          Moods, pages and chats are stored on this device. No account, no
          analytics. With AI connected, only the messages you send to Chikara
          (and pages you ask it to reflect on) leave the device.
        </p>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>
              {state.pin ? "Personal lock is on" : "Personal lock is off"}
            </p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              {state.pin
                ? "Asked for each time Stillspace opens."
                : "Add a 4-digit code."}
            </p>
          </div>
          {state.pin ? (
            <div className="row" style={{ gap: 6 }}>
              <button className="btn btn--sm" onClick={() => setFlow("set")}>
                Change
              </button>
              <button className="btn btn--quiet btn--sm" onClick={() => setFlow("remove")}>
                Remove
              </button>
            </div>
          ) : (
            <button className="btn btn--sm btn--primary" onClick={() => setFlow("set")}>
              Set lock
            </button>
          )}
        </div>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Backup</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              A JSON file of your moods, pages and chats. Your API key is not included.
            </p>
          </div>
          <div className="row" style={{ gap: 6 }}>
            <button className="btn btn--sm" onClick={exportData}>
              <Icon name="download" className="btn-icon" />
              Export
            </button>
            <button className="btn btn--sm" onClick={() => fileRef.current?.click()}>
              <Icon name="upload" className="btn-icon" />
              Import
            </button>
            <input
              ref={fileRef}
              type="file"
              accept="application/json,.json"
              hidden
              onChange={(e) => void importData(e.target.files?.[0])}
            />
          </div>
        </div>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Erase everything</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              {wipeArmed
                ? "Tap again to confirm. This can't be undone."
                : "Deletes all data on this device."}
            </p>
          </div>
          <button
            className="btn btn--sm"
            style={
              wipeArmed
                ? { background: "var(--blush)", borderColor: "transparent", color: "var(--ink)" }
                : undefined
            }
            onClick={() => {
              if (!wipeArmed) {
                setWipeArmed(true);
                window.setTimeout(() => setWipeArmed(false), 4000);
                return;
              }
              actions.wipe();
              setWipeArmed(false);
              toast("All data erased.");
            }}
          >
            {wipeArmed ? "Really erase" : "Erase"}
          </button>
        </div>
      </section>

      <section className="card">
        <h2 className="h2" style={{ marginBottom: 6 }}>
          Sound
        </h2>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Default ambience</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              Used when the journal opens.
            </p>
          </div>
          <select
            className="chip"
            value={state.settings.scene}
            onChange={(e) => actions.setSettings({ scene: e.target.value })}
            aria-label="Default ambience"
          >
            {SCENES.map((s) => (
              <option key={s.id} value={s.id}>
                {s.label}
              </option>
            ))}
          </select>
        </div>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Volume</p>
          </div>
          <div className="row vol" style={{ gap: 10 }}>
            <input
              className="slider"
              type="range"
              min={0}
              max={100}
              value={Math.round(state.settings.volume * 100)}
              onChange={(e) =>
                actions.setSettings({ volume: Number(e.target.value) / 100 })
              }
              aria-label="Volume"
            />
            <span className="tiny">{Math.round(state.settings.volume * 100)}</span>
          </div>
        </div>

        <div className="setting">
          <div>
            <p style={{ margin: 0, fontWeight: 600 }}>Read Chikara aloud</p>
            <p style={{ margin: 0, fontSize: "0.82rem", color: "var(--ink-soft)" }}>
              Speaks replies using your device's voice.
            </p>
          </div>
          <Switch
            label="Read Chikara aloud"
            on={state.settings.voice}
            onClick={() => actions.setSettings({ voice: !state.settings.voice })}
          />
        </div>
      </section>

      <section className="card">
        <h2 className="h2" style={{ marginBottom: 6 }}>
          On your phone
        </h2>
        <p className="muted" style={{ marginBottom: 14, fontSize: "0.9rem" }}>
          Install Stillspace for its own icon, full-screen layout and offline use.
        </p>
        <div className="row" style={{ justifyContent: "space-between" }}>
          <span className="muted" style={{ fontSize: "0.84rem" }}>
            {installPrompt
              ? "Ready to install."
              : "Use your browser menu: Add to Home screen."}
          </span>
          {installPrompt && (
            <button className="btn btn--sm btn--primary" onClick={() => void install()}>
              Install app
            </button>
          )}
        </div>
      </section>

      <section className="card card--flat">
        <h2 className="h2" style={{ marginBottom: 8 }}>
          About Chikara
        </h2>
        <p className="muted">{SAFETY_NOTE}</p>
        <p className="muted" style={{ marginTop: 10, fontSize: "0.86rem" }}>
          In an emergency, contact local emergency services. Helplines by
          country: findahelpline.com. India: Tele-MANAS 14416, AASRA +91 98204
          66726. US: 988.
        </p>
      </section>
    </div>
  );
}
