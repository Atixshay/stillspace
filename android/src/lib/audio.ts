/* Every sound is synthesised with Web Audio, so the app ships no audio files. */

import type { IconName } from "../components/Icon";

export type Scene = {
  id: string;
  label: string;
  icon: IconName;
  note: string;
};

export const SCENES: Scene[] = [
  {
    id: "lofi",
    label: "Lo-fi hum",
    icon: "radio",
    note: "warm tape, soft minor chords",
  },
  {
    id: "rain",
    label: "Rain on the window",
    icon: "rain",
    note: "steady rain, cool and forgiving",
  },
  {
    id: "tide",
    label: "Night tide",
    icon: "wave",
    note: "slow wide swell, almost empty",
  },
  {
    id: "static",
    label: "Soft static",
    icon: "stars",
    note: "white noise for a loud head",
  },
];

type Rig = {
  stops: (() => void)[];
  crackle?: number;
};

const CHORDS: Record<string, number[]> = {
  lofi: [110, 164.81, 220, 261.63, 329.63],
  rain: [146.83, 220, 293.66, 349.23],
  tide: [130.81, 196, 261.63, 329.63],
  static: [98, 146.83, 196],
};

const NOISE_FILTER: Record<
  string,
  { type: BiquadFilterType; freq: number; q: number; gain: number }
> = {
  lofi: { type: "bandpass", freq: 1050, q: 0.6, gain: 0.055 },
  rain: { type: "highpass", freq: 1400, q: 0.5, gain: 0.1 },
  tide: { type: "lowpass", freq: 460, q: 0.7, gain: 0.13 },
  static: { type: "bandpass", freq: 1900, q: 0.4, gain: 0.1 },
};

class Ambience {
  private ctx: AudioContext | null = null;
  private master: GainNode | null = null;
  private rig: Rig | null = null;
  private noiseBuffer: AudioBuffer | null = null;
  private volume = 0.32;

  playing = false;
  scene = "lofi";

  private ensure() {
    if (!this.ctx) {
      const Ctor =
        window.AudioContext ??
        (window as unknown as { webkitAudioContext?: typeof AudioContext })
          .webkitAudioContext;
      if (!Ctor) return null;
      this.ctx = new Ctor();
      this.master = this.ctx.createGain();
      this.master.gain.value = this.volume;
      this.master.connect(this.ctx.destination);
    }
    if (this.ctx.state === "suspended") void this.ctx.resume();
    return this.ctx;
  }

  private noise(ctx: AudioContext) {
    if (!this.noiseBuffer) {
      const len = ctx.sampleRate * 2;
      const buf = ctx.createBuffer(1, len, ctx.sampleRate);
      const data = buf.getChannelData(0);
      for (let i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;
      this.noiseBuffer = buf;
    }
    const src = ctx.createBufferSource();
    src.buffer = this.noiseBuffer;
    src.loop = true;
    return src;
  }

  private build(id: string) {
    const ctx = this.ensure();
    if (!ctx || !this.master) return;
    this.teardown();
    const stops: (() => void)[] = [];

    // --- pad: a slow chord through a low pass
    const padGain = ctx.createGain();
    padGain.gain.value = 0.5;
    const filter = ctx.createBiquadFilter();
    filter.type = "lowpass";
    filter.frequency.value = id === "static" ? 420 : 760;
    filter.Q.value = 0.6;
    padGain.connect(filter);
    filter.connect(this.master);

    const chord = CHORDS[id] ?? CHORDS.lofi;
    chord.forEach((freq, i) => {
      const osc = ctx.createOscillator();
      osc.type = i % 2 === 0 ? "sine" : "triangle";
      osc.frequency.value = freq;
      osc.detune.value = (i % 3) * 6 - 6;
      const g = ctx.createGain();
      g.gain.value = 0.32 / chord.length;
      osc.connect(g);
      g.connect(padGain);
      osc.start();
      stops.push(() => {
        try {
          osc.stop();
        } catch {
          /* already stopped */
        }
        osc.disconnect();
      });
      // gentle swell per voice so the chord never sits perfectly still
      const lfo = ctx.createOscillator();
      lfo.frequency.value = 0.05 + i * 0.017;
      const lfoGain = ctx.createGain();
      lfoGain.gain.value = 0.1 / chord.length;
      lfo.connect(lfoGain);
      lfoGain.connect(g.gain);
      lfo.start();
      stops.push(() => {
        try {
          lfo.stop();
        } catch {
          /* already stopped */
        }
        lfo.disconnect();
      });
    });

    // --- texture: filtered looped noise
    const cfg = NOISE_FILTER[id] ?? NOISE_FILTER.lofi;
    const src = this.noise(ctx);
    const nf = ctx.createBiquadFilter();
    nf.type = cfg.type;
    nf.frequency.value = cfg.freq;
    nf.Q.value = cfg.q;
    const ng = ctx.createGain();
    ng.gain.value = cfg.gain;
    src.connect(nf);
    nf.connect(ng);
    ng.connect(this.master);
    src.start();
    stops.push(() => {
      try {
        src.stop();
      } catch {
        /* already stopped */
      }
      src.disconnect();
    });

    // slow breathing on the texture (tide especially)
    const swell = ctx.createOscillator();
    swell.frequency.value = id === "tide" ? 0.06 : 0.09;
    const swellGain = ctx.createGain();
    swellGain.gain.value = cfg.gain * 0.7;
    swell.connect(swellGain);
    swellGain.connect(ng.gain);
    swell.start();
    stops.push(() => {
      try {
        swell.stop();
      } catch {
        /* already stopped */
      }
      swell.disconnect();
    });

    const rig: Rig = { stops };

    // --- tape crackle, only for the lo-fi scene
    if (id === "lofi") {
      rig.crackle = window.setInterval(() => {
        if (!this.ctx || !this.master || Math.random() > 0.45) return;
        const ctx2 = this.ctx;
        const len = Math.floor(ctx2.sampleRate * 0.012);
        const buf = ctx2.createBuffer(1, len, ctx2.sampleRate);
        const data = buf.getChannelData(0);
        for (let i = 0; i < len; i++) {
          data[i] = (Math.random() * 2 - 1) * (1 - i / len);
        }
        const s = ctx2.createBufferSource();
        s.buffer = buf;
        const g = ctx2.createGain();
        g.gain.value = 0.05 + Math.random() * 0.09;
        const hp = ctx2.createBiquadFilter();
        hp.type = "highpass";
        hp.frequency.value = 2200;
        s.connect(hp);
        hp.connect(g);
        g.connect(this.master);
        s.start();
      }, 380);
    }

    this.rig = rig;
    this.scene = id;
    this.playing = true;
  }

  private teardown() {
    if (this.rig) {
      if (this.rig.crackle) window.clearInterval(this.rig.crackle);
      for (const stop of this.rig.stops) stop();
      this.rig = null;
    }
  }

  play(id: string) {
    if (!this.ctx || !this.playing || this.scene !== id) {
      this.build(id);
      return;
    }
    if (this.ctx.state === "suspended") void this.ctx.resume();
  }

  stop() {
    this.teardown();
    this.playing = false;
  }

  setVolume(v: number) {
    this.volume = v;
    if (this.master && this.ctx) {
      this.master.gain.setTargetAtTime(v, this.ctx.currentTime, 0.08);
    }
  }
}

export const ambience = new Ambience();

/* ---------------- soft voice ---------------- */

let cachedVoices: SpeechSynthesisVoice[] | null = null;

function voices() {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return [];
  if (!cachedVoices || cachedVoices.length === 0) {
    cachedVoices = window.speechSynthesis.getVoices();
  }
  return cachedVoices;
}

export const speechAvailable = () =>
  typeof window !== "undefined" && "speechSynthesis" in window;

/** Reads a line slowly and low, like someone talking you down. */
export function speak(text: string) {
  if (!speechAvailable()) return false;
  const synth = window.speechSynthesis;
  synth.cancel();
  const u = new SpeechSynthesisUtterance(text);
  const list = voices();
  const preferred =
    list.find((v) => /female|samantha|serena|karen|tessa|sonia/i.test(v.name)) ??
    list.find((v) => v.lang.startsWith("en")) ??
    list[0];
  if (preferred) u.voice = preferred;
  u.rate = 0.84;
  u.pitch = 0.95;
  u.volume = 0.9;
  synth.speak(u);
  return true;
}

export function stopSpeaking() {
  if (speechAvailable()) window.speechSynthesis.cancel();
}
