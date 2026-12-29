(function () {
  'use strict';

  const STORAGE_KEY = 'stillspace_ios_data_v1';
  const THEME_KEY = 'stillspace_web_theme';
  const INSTALL_DISMISSED_KEY = 'stillspace_ios_install_dismissed';
  const PIN_ITERATIONS = 100000;
  const PIN_MAX_ATTEMPTS = 5;
  const PIN_LOCKOUT_MS = 30000;

  // ---------- 1. Strict iOS / iPadOS-Only Detection ----------
  function detectDevice() {
    const ua = navigator.userAgent || '';
    const platform = navigator.platform || '';
    const touchPoints = navigator.maxTouchPoints || 0;
    const isAndroid = /Android/i.test(ua);
    const isIosClassic = /iPhone|iPod|iPad/i.test(ua) && !isAndroid;
    const isIpadOsDesktopMode = platform === 'MacIntel' && touchPoints > 1 && !isAndroid;
    const isStandaloneIos = window.navigator.standalone === true;
    const isIos = !isAndroid && (isIosClassic || isIpadOsDesktopMode || isStandaloneIos);
    return { isIos, isAndroid, isStandalone: isStandaloneIos || window.matchMedia('(display-mode: standalone)').matches };
  }

  // Theme setup runs for both gate and app
  const root = document.documentElement;
  function applyTheme(dark) {
    root.classList.toggle('dark', dark);
    const sun = document.getElementById('iconSun');
    const moon = document.getElementById('iconMoon');
    if (sun) sun.classList.toggle('hidden', !dark);
    if (moon) moon.classList.toggle('hidden', dark);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) metaTheme.setAttribute('content', dark ? '#131412' : '#215545');
  }
  const savedTheme = localStorage.getItem(THEME_KEY);
  const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  applyTheme(savedTheme ? savedTheme === 'dark' : prefersDark);

  const device = detectDevice();
  const iosOnlyGate = document.getElementById('iosOnlyGate');
  const pinLockGate = document.getElementById('pinLockGate');
  const appShell = document.getElementById('appShell');
  const bottomNavWrap = document.getElementById('bottomNavWrap');

  if (!device.isIos) {
    const msgEl = document.getElementById('iosGateMessage');
    const androidBtn = document.getElementById('androidFallbackBtn');
    if (device.isAndroid) {
      if (msgEl) {
        msgEl.textContent = 'Stillspace Web is exclusively for iPhone and iPad. Since you are on Android, please download the native Stillspace APK for the full experience including Chikara AI and Gmail Mood Sheets.';
      }
      if (androidBtn) androidBtn.textContent = 'Download Android APK';
    } else {
      if (msgEl) {
        msgEl.textContent = 'Stillspace Web is exclusively for iPhone and iPad. Open stillspacewebsite.pages.dev/app.html in Safari on your iOS device to launch it.';
      }
      if (androidBtn) androidBtn.textContent = 'View Android App';
    }
    iosOnlyGate.classList.remove('hidden');
    return; // Stop completely — non-iOS browsers never initialize the app.
  }

  // Register service worker for offline iOS Home Screen experience
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  // ---------- 2. Authentic Stillspace Content ----------
  const MOODS = [
    {
      id: 'grounded',
      title: 'Grounded',
      homeSubtitle: 'Calm & steady',
      label: 'For your grounded mood',
      quotes: [
        { quote: 'Within you, there is a stillness and a sanctuary to which you can retreat at any time and be yourself.', author: 'Hermann Hesse' },
        { quote: 'Almost everything will work again if you unplug it for a few minutes, including you.', author: 'Anne Lamott' },
        { quote: 'Nature does not hurry, yet everything is accomplished.', author: 'Lao Tzu' }
      ]
    },
    {
      id: 'drifting',
      title: 'Drifting',
      homeSubtitle: 'Foggy & low battery',
      label: 'For your drifting mood',
      quotes: [
        { quote: 'Adopt the pace of nature: her secret is patience.', author: 'Ralph Waldo Emerson' },
        { quote: 'Take rest; a field that has rested gives a bountiful crop.', author: 'Ovid' },
        { quote: 'How we spend our days is, of course, how we spend our lives.', author: 'Annie Dillard' }
      ]
    },
    {
      id: 'overwhelmed',
      title: 'Overwhelmed',
      homeSubtitle: 'Too much at once',
      label: "For when it's a lot",
      quotes: [
        { quote: "You don't have to see the whole staircase, just take the first step.", author: 'Martin Luther King Jr.' },
        { quote: 'You have power over your mind—not outside events. Realize this, and you will find strength.', author: 'Marcus Aurelius' },
        { quote: 'Bird by bird, buddy. Just take it bird by bird.', author: 'Anne Lamott' }
      ]
    },
    {
      id: 'happy',
      title: 'Softly happy',
      homeSubtitle: 'Light & grateful',
      label: 'For your softly happy mood',
      quotes: [
        { quote: 'Enjoy the little things, for one day you may look back and realize they were the big things.', author: 'Robert Brault' },
        { quote: 'Gratitude unlocks the fullness of life. It turns what we have into enough, and more.', author: 'Melody Beattie' },
        { quote: 'Tell me, what is it you plan to do with your one wild and precious life?', author: 'Mary Oliver' }
      ]
    },
    {
      id: 'burntout',
      title: 'Running on E',
      homeSubtitle: 'Need pure quiet',
      label: 'For when your tank is low',
      quotes: [
        { quote: 'Caring for myself is not self-indulgence, it is self-preservation.', author: 'Audre Lorde' },
        { quote: 'There is virtue in work and there is virtue in rest. Use both and overlook neither.', author: 'Alan Cohen' },
        { quote: 'Smile, breathe, and go slowly.', author: 'Thich Nhat Hanh' }
      ]
    },
    {
      id: 'hopeful',
      title: 'Quietly hopeful',
      homeSubtitle: 'Ready for tomorrow',
      label: 'For your quietly hopeful mood',
      quotes: [
        { quote: 'Hope is the thing with feathers that perches in the soul.', author: 'Emily Dickinson' },
        { quote: 'Even the darkest night will end and the sun will rise.', author: 'Victor Hugo' },
        { quote: 'You may encounter many defeats, but you must not be defeated.', author: 'Maya Angelou' }
      ]
    }
  ];

  const CONTEXT_TAGS = ['Need quiet', 'Overthinking', 'Good music', 'Proud of myself'];

  const JOURNAL_PROMPTS = [
    "\"What's sitting heavy on your mind tonight that you can set down here?\"",
    "\"If your best friend had your exact day today, what would you tell them?\"",
    "\"Name one tiny thing today that didn't suck.\""
  ];

  const SOUNDSCAPES = [
    { id: 'lofi', pill: 'Rainy Lo-Fi', title: 'Midnight Matcha Lo-Fi', sub: 'Soft vinyl + distant rain' },
    { id: 'asmr', pill: 'Gentle ASMR', title: 'Gentle ASMR Whisper', sub: 'Slow reassurance · "Take your time"' },
    { id: 'fire', pill: 'Warm Hearth', title: 'Warm Hearth Crackle', sub: 'Cozy cabin embers + night wind' }
  ];

  // ---------- 3. Safe Local Persistence ----------
  function defaultState() {
    return {
      preferredName: '',
      fontStyle: 'serif',
      activeTrack: 'lofi',
      moodLogs: [],
      journalEntries: [],
      savedAffirmations: [],
      pinSalt: '',
      pinHash: '',
      pinFailedAttempts: 0,
      pinLockoutUntilMs: 0
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw);
      return Object.assign(defaultState(), parsed, {
        moodLogs: Array.isArray(parsed.moodLogs) ? parsed.moodLogs : [],
        journalEntries: Array.isArray(parsed.journalEntries) ? parsed.journalEntries : [],
        savedAffirmations: Array.isArray(parsed.savedAffirmations) ? parsed.savedAffirmations : []
      });
    } catch (_) {
      return defaultState();
    }
  }

  let state = loadState();
  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (_) {
      showToast('Storage is full on this browser.');
    }
  }

  function todayKey() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return y + '-' + m + '-' + day;
  }

  function moodById(id) {
    return MOODS.find((m) => m.id === id) || MOODS[0];
  }

  function computeStreak() {
    const keys = new Set(state.moodLogs.map((l) => l.dateKey));
    let streak = 0;
    const cursor = new Date();
    if (!keys.has(todayKey())) {
      cursor.setDate(cursor.getDate() - 1);
    }
    while (true) {
      const k = cursor.getFullYear() + '-' + String(cursor.getMonth() + 1).padStart(2, '0') + '-' + String(cursor.getDate()).padStart(2, '0');
      if (keys.has(k)) {
        streak++;
        cursor.setDate(cursor.getDate() - 1);
      } else {
        break;
      }
    }
    return streak;
  }

  // ---------- 4. Cryptographic 4-Digit PIN (Web Crypto PBKDF2) ----------
  function bytesToBase64(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }

  function base64ToBytes(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  function constantTimeEqual(a, b) {
    if (a.length !== b.length) return false;
    let diff = 0;
    for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
    return diff === 0;
  }

  function isValidPin(pin) {
    return typeof pin === 'string' && /^[0-9]{4}$/.test(pin);
  }

  async function hashPin(pin, saltB64) {
    const salt = base64ToBytes(saltB64);
    const enc = new TextEncoder();
    const keyMaterial = await crypto.subtle.importKey('raw', enc.encode(pin), 'PBKDF2', false, ['deriveBits']);
    const bits = await crypto.subtle.deriveBits(
      { name: 'PBKDF2', salt: salt, iterations: PIN_ITERATIONS, hash: 'SHA-256' },
      keyMaterial,
      256
    );
    return bytesToBase64(new Uint8Array(bits));
  }

  function generateSaltB64() {
    const salt = new Uint8Array(16);
    crypto.getRandomValues(salt);
    return bytesToBase64(salt);
  }

  function hasPinEnabled() {
    return Boolean(state.pinHash && state.pinSalt && window.crypto && window.crypto.subtle);
  }

  // ---------- 5. UI Helpers & Toast ----------
  let toastTimer = null;
  function showToast(message) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = message;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2600);
  }

  function sanitizeText(str, maxLen) {
    return String(str || '').replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '').trim().slice(0, maxLen);
  }

  function escapeCsvCell(raw) {
    const cleaned = String(raw || '').replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '');
    const trimmed = cleaned.trimStart();
    const isFormula =
      (cleaned.length > 0 && '=+-@\t\r'.includes(cleaned[0])) ||
      (trimmed.length > 0 && '=+-@'.includes(trimmed[0]));
    const safe = isFormula ? "'" + cleaned : cleaned;
    return '"' + safe.replace(/"/g, '""') + '"';
  }

  function triggerDownload(content, fileName, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  // ---------- 6. Live Web Audio Ambient Soundscapes ----------
  let audioCtx = null;
  let audioSource = null;
  let audioFilter = null;
  let audioGain = null;
  let isPlaying = false;

  function stopAudio() {
    if (audioSource) {
      try { audioSource.stop(); } catch (_) {}
      try { audioSource.disconnect(); } catch (_) {}
      audioSource = null;
    }
    if (audioFilter) {
      try { audioFilter.disconnect(); } catch (_) {}
      audioFilter = null;
    }
    if (audioGain) {
      try { audioGain.disconnect(); } catch (_) {}
      audioGain = null;
    }
    isPlaying = false;
    updateAudioUi();
  }

  function startAudio(trackId) {
    const AudioContextClass = window.AudioContext || window.webkitAudioContext;
    if (!AudioContextClass) {
      showToast('Ambient audio is unavailable in this browser.');
      return;
    }
    if (!audioCtx) audioCtx = new AudioContextClass();
    if (audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});

    stopAudio();

    const bufferSize = audioCtx.sampleRate * 3;
    const buffer = audioCtx.createBuffer(1, bufferSize, audioCtx.sampleRate);
    const data = buffer.getChannelData(0);
    let lastOut = 0;

    for (let i = 0; i < bufferSize; i++) {
      const white = Math.random() * 2 - 1;
      if (trackId === 'lofi') {
        lastOut = (lastOut + 0.03 * white) / 1.03;
        data[i] = lastOut * 2.2 + (Math.random() < 0.0005 ? (Math.random() - 0.5) * 0.25 : 0);
      } else if (trackId === 'asmr') {
        lastOut = (lastOut + 0.015 * white) / 1.015;
        const swell = 0.65 + 0.35 * Math.sin((2 * Math.PI * i) / (audioCtx.sampleRate * 3));
        data[i] = lastOut * 1.9 * swell;
      } else {
        lastOut = (lastOut + 0.025 * white) / 1.025;
        const pop = Math.random() < 0.0012 ? (Math.random() * 2 - 1) * 0.5 : 0;
        data[i] = lastOut * 2.0 + pop;
      }
    }

    const src = audioCtx.createBufferSource();
    src.buffer = buffer;
    src.loop = true;

    const filter = audioCtx.createBiquadFilter();
    filter.type = 'lowpass';
    filter.frequency.value = trackId === 'lofi' ? 680 : trackId === 'asmr' ? 520 : 950;

    const gain = audioCtx.createGain();
    gain.gain.value = 0.28;

    src.connect(filter);
    filter.connect(gain);
    gain.connect(audioCtx.destination);
    src.start(0);

    audioSource = src;
    audioFilter = filter;
    audioGain = gain;
    isPlaying = true;
    updateAudioUi();
  }

  function updateAudioUi() {
    const track = SOUNDSCAPES.find((t) => t.id === state.activeTrack) || SOUNDSCAPES[0];
    document.getElementById('activeTrackTitle').textContent = track.title;
    document.getElementById('activeTrackSub').textContent = track.sub;
    document.getElementById('audioStatusPill').textContent = isPlaying ? 'Playing' : 'Paused';
    document.getElementById('iconPlay').classList.toggle('hidden', isPlaying);
    document.getElementById('iconPause').classList.toggle('hidden', !isPlaying);

    document.querySelectorAll('[data-track-id]').forEach((btn) => {
      btn.classList.toggle('active', btn.getAttribute('data-track-id') === state.activeTrack);
    });
  }

  // ---------- 7. App State & Rendering ----------
  let selectedMoodId = state.moodLogs.find((l) => l.dateKey === todayKey())?.moodId || 'grounded';
  let selectedTags = new Set(state.moodLogs.find((l) => l.dateKey === todayKey())?.contextTags || []);
  let quoteIndex = 0;
  let promptIndex = 0;

  function renderHeader() {
    const now = new Date();
    const label = now.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' }).toUpperCase();
    document.getElementById('headerDate').textContent = label;
    const streak = computeStreak();
    document.getElementById('streakBadge').textContent = streak + '-day streak';
    document.getElementById('statStreak').textContent = String(streak);

    const name = sanitizeText(state.preferredName, 40);
    document.getElementById('greetingHeading').textContent = name ? 'Hey, ' + name : 'Take a quiet breath';
    document.getElementById('preferredNameInput').value = name;
  }

  function renderMoodGrids() {
    const homeGrid = document.getElementById('homeMoodGrid');
    homeGrid.replaceChildren();
    MOODS.slice(0, 4).forEach((m) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'mood-tile' + (m.id === selectedMoodId ? ' selected' : '');
      const strong = document.createElement('strong');
      strong.textContent = m.title;
      const span = document.createElement('span');
      span.textContent = m.homeSubtitle;
      btn.append(strong, span);
      btn.addEventListener('click', () => {
        selectedMoodId = m.id;
        quoteIndex = 0;
        quickSaveTodayMood(m.id);
        renderAll();
      });
      homeGrid.appendChild(btn);
    });

    const trackerGrid = document.getElementById('trackerMoodGrid');
    trackerGrid.replaceChildren();
    MOODS.forEach((m) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'mood-tile' + (m.id === selectedMoodId ? ' selected' : '');
      const strong = document.createElement('strong');
      strong.textContent = m.title;
      const span = document.createElement('span');
      span.textContent = m.homeSubtitle;
      btn.append(strong, span);
      btn.addEventListener('click', () => {
        selectedMoodId = m.id;
        quoteIndex = 0;
        renderMoodGrids();
        renderQuote();
      });
      trackerGrid.appendChild(btn);
    });
  }

  function quickSaveTodayMood(moodId) {
    const key = todayKey();
    const existingIdx = state.moodLogs.findIndex((l) => l.dateKey === key);
    if (existingIdx >= 0) {
      state.moodLogs[existingIdx].moodId = moodId;
      state.moodLogs[existingIdx].updatedAt = new Date().toISOString();
    } else {
      state.moodLogs.unshift({
        dateKey: key,
        moodId: moodId,
        contextTags: Array.from(selectedTags),
        note: '',
        updatedAt: new Date().toISOString()
      });
    }
    saveState();
    showToast('Logged mood: ' + moodById(moodId).title);
  }

  function renderTags() {
    const wrap = document.getElementById('contextTagWrap');
    wrap.replaceChildren();
    CONTEXT_TAGS.forEach((tag) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'chip' + (selectedTags.has(tag) ? ' active' : '');
      btn.textContent = tag;
      btn.addEventListener('click', () => {
        if (selectedTags.has(tag)) selectedTags.delete(tag);
        else selectedTags.add(tag);
        renderTags();
      });
      wrap.appendChild(btn);
    });
  }

  function renderTrackRow() {
    const row = document.getElementById('homeTrackRow');
    row.replaceChildren();
    SOUNDSCAPES.forEach((track) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'chip' + (track.id === state.activeTrack ? ' active' : '');
      btn.setAttribute('data-track-id', track.id);
      btn.textContent = track.pill;
      btn.addEventListener('click', () => {
        state.activeTrack = track.id;
        saveState();
        startAudio(track.id);
      });
      row.appendChild(btn);
    });
    updateAudioUi();
  }

  function renderQuote() {
    const mood = moodById(selectedMoodId);
    const item = mood.quotes[quoteIndex % mood.quotes.length];
    document.getElementById('homeQuoteLabel').textContent = mood.label;
    document.getElementById('homeQuoteText').textContent = '"' + item.quote + '"';
    document.getElementById('homeQuoteAuthor').textContent = '— ' + item.author;
    const full = '"' + item.quote + '" — ' + item.author;
    const isSaved = state.savedAffirmations.some((a) => a.quote === full);
    document.getElementById('saveHomeQuoteBtn').textContent = isSaved ? 'Saved' : 'Save affirmation';
  }

  function renderStatsAndHistory() {
    const total = state.moodLogs.length;
    const steadyCount = state.moodLogs.filter((l) => ['grounded', 'happy', 'hopeful'].includes(l.moodId)).length;
    const steadyPct = total > 0 ? Math.round((steadyCount * 100) / total) : 0;
    document.getElementById('statTotal').textContent = String(total);
    document.getElementById('statSteady').textContent = steadyPct + '%';

    const list = document.getElementById('moodHistoryList');
    list.replaceChildren();
    if (total === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'No check-ins yet. Tap how you feel above to start.';
      list.appendChild(empty);
    } else {
      state.moodLogs
        .slice()
        .sort((a, b) => (a.dateKey < b.dateKey ? 1 : -1))
        .slice(0, 14)
        .forEach((log) => {
          const mood = moodById(log.moodId);
          const item = document.createElement('div');
          item.className = 'entry-item';
          const top = document.createElement('div');
          top.className = 'entry-top';
          const title = document.createElement('strong');
          title.textContent = mood.title;
          const date = document.createElement('span');
          date.className = 'entry-meta mono';
          date.textContent = log.dateKey;
          top.append(title, date);
          item.appendChild(top);

          if (Array.isArray(log.contextTags) && log.contextTags.length > 0) {
            const tags = document.createElement('div');
            tags.className = 'entry-meta';
            tags.textContent = log.contextTags.join(' · ');
            item.appendChild(tags);
          }
          if (log.note) {
            const note = document.createElement('p');
            note.className = 'entry-body';
            note.textContent = log.note;
            item.appendChild(note);
          }
          list.appendChild(item);
        });
    }

    const quotesList = document.getElementById('savedQuotesList');
    quotesList.replaceChildren();
    if (state.savedAffirmations.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'Tap "Save affirmation" on Home to keep favorites here.';
      quotesList.appendChild(empty);
    } else {
      state.savedAffirmations.forEach((aff, idx) => {
        const item = document.createElement('div');
        item.className = 'entry-item';
        const top = document.createElement('div');
        top.className = 'entry-top';
        const meta = document.createElement('span');
        meta.className = 'entry-meta';
        meta.textContent = moodById(aff.moodId).title;
        const del = document.createElement('button');
        del.type = 'button';
        del.className = 'btn btn-danger btn-sm';
        del.style.minHeight = '36px';
        del.textContent = 'Remove';
        del.addEventListener('click', () => {
          state.savedAffirmations.splice(idx, 1);
          saveState();
          renderQuote();
          renderStatsAndHistory();
        });
        top.append(meta, del);
        const body = document.createElement('p');
        body.className = 'entry-body serif';
        body.style.fontStyle = 'italic';
        body.textContent = aff.quote;
        item.append(top, body);
        quotesList.appendChild(item);
      });
    }
  }

  function renderJournal() {
    document.getElementById('journalPromptBox').textContent = JOURNAL_PROMPTS[promptIndex % JOURNAL_PROMPTS.length];
    const textarea = document.getElementById('journalContentInput');
    const isSerif = state.fontStyle !== 'soft';
    textarea.classList.toggle('serif-mode', isSerif);
    document.getElementById('toggleFontBtn').textContent = isSerif ? 'Font: Serif' : 'Font: Sans';
    document.getElementById('journalCountBadge').textContent = String(state.journalEntries.length);

    const list = document.getElementById('journalList');
    list.replaceChildren();
    if (state.journalEntries.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = 'Your saved reflections will appear here—privately on this device.';
      list.appendChild(empty);
      return;
    }

    state.journalEntries.forEach((entry) => {
      const item = document.createElement('div');
      item.className = 'entry-item';
      const top = document.createElement('div');
      top.className = 'entry-top';
      const left = document.createElement('div');
      const title = document.createElement('strong');
      title.textContent = entry.title;
      const meta = document.createElement('div');
      meta.className = 'entry-meta mono';
      meta.textContent = entry.dateLabel + ' · ' + entry.wordCount + ' words';
      left.append(title, meta);
      const del = document.createElement('button');
      del.type = 'button';
      del.className = 'btn btn-danger btn-sm';
      del.style.minHeight = '36px';
      del.textContent = 'Delete';
      del.addEventListener('click', () => {
        state.journalEntries = state.journalEntries.filter((e) => e.id !== entry.id);
        saveState();
        renderJournal();
        showToast('Entry deleted');
      });
      top.append(left, del);
      const body = document.createElement('p');
      body.className = 'entry-body' + (entry.fontStyle === 'serif' ? ' serif' : '');
      body.textContent = entry.content;
      item.append(top, body);
      list.appendChild(item);
    });
  }

  function renderPinSettings() {
    const enabled = hasPinEnabled();
    document.getElementById('pinStatusText').textContent = enabled
      ? 'On — salted PBKDF2 passcode active on this device'
      : 'Off — tap to protect your entries on this device';
    document.getElementById('managePinBtn').textContent = enabled ? 'Change PIN' : 'Set PIN';
    document.getElementById('disablePinBtn').classList.toggle('hidden', !enabled);
    document.getElementById('quickLockBtn').classList.toggle('hidden', !enabled);
  }

  function renderAll() {
    renderHeader();
    renderMoodGrids();
    renderTags();
    renderTrackRow();
    renderQuote();
    renderStatsAndHistory();
    renderJournal();
    renderPinSettings();
  }

  // ---------- 8. Navigation & Event Listeners ----------
  function switchTab(tabName) {
    document.querySelectorAll('.tab-panel').forEach((panel) => {
      panel.classList.toggle('hidden', panel.id !== 'tab-' + tabName);
    });
    document.querySelectorAll('.nav-tab').forEach((btn) => {
      btn.classList.toggle('active', btn.getAttribute('data-tab') === tabName);
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  document.querySelectorAll('.nav-tab').forEach((btn) => {
    btn.addEventListener('click', () => switchTab(btn.getAttribute('data-tab')));
  });

  document.getElementById('themeToggleBtn').addEventListener('click', () => {
    const nextDark = !root.classList.contains('dark');
    applyTheme(nextDark);
    localStorage.setItem(THEME_KEY, nextDark ? 'dark' : 'light');
  });

  document.getElementById('goJournalBtn').addEventListener('click', () => switchTab('journal'));

  document.getElementById('audioToggleBtn').addEventListener('click', () => {
    if (isPlaying) stopAudio();
    else startAudio(state.activeTrack);
  });

  document.getElementById('shuffleHomeQuoteBtn').addEventListener('click', () => {
    quoteIndex++;
    renderQuote();
  });

  document.getElementById('saveHomeQuoteBtn').addEventListener('click', () => {
    const mood = moodById(selectedMoodId);
    const item = mood.quotes[quoteIndex % mood.quotes.length];
    const full = '"' + item.quote + '" — ' + item.author;
    const existing = state.savedAffirmations.findIndex((a) => a.quote === full);
    if (existing >= 0) {
      state.savedAffirmations.splice(existing, 1);
      showToast('Removed from saved affirmations');
    } else {
      state.savedAffirmations.unshift({ moodId: mood.id, quote: full, createdAt: new Date().toISOString() });
      showToast('Affirmation saved');
    }
    saveState();
    renderQuote();
    renderStatsAndHistory();
  });

  document.getElementById('saveMoodBtn').addEventListener('click', () => {
    const key = todayKey();
    const note = sanitizeText(document.getElementById('moodNoteInput').value, 500);
    const entry = {
      dateKey: key,
      moodId: selectedMoodId,
      contextTags: Array.from(selectedTags).slice(0, 6),
      note: note,
      updatedAt: new Date().toISOString()
    };
    const idx = state.moodLogs.findIndex((l) => l.dateKey === key);
    if (idx >= 0) state.moodLogs[idx] = entry;
    else state.moodLogs.unshift(entry);
    document.getElementById('moodNoteInput').value = '';
    saveState();
    renderAll();
    showToast('Check-in saved');
  });

  document.getElementById('exportCsvBtn').addEventListener('click', () => {
    const rows = [
      ['Date', 'Mood', 'Context Tags', 'Note'].map(escapeCsvCell).join(',')
    ];
    state.moodLogs.forEach((log) => {
      rows.push([
        log.dateKey,
        moodById(log.moodId).title,
        (log.contextTags || []).join('; '),
        log.note || ''
      ].map(escapeCsvCell).join(','));
    });
    triggerDownload(rows.join('\n') + '\n', 'stillspace_ios_mood_sheet.csv', 'text/csv;charset=utf-8');
    showToast('Mood Sheet CSV exported');
  });

  document.getElementById('toggleFontBtn').addEventListener('click', () => {
    state.fontStyle = state.fontStyle === 'soft' ? 'serif' : 'soft';
    saveState();
    renderJournal();
  });

  document.getElementById('nextPromptBtn').addEventListener('click', () => {
    promptIndex = (promptIndex + 1) % JOURNAL_PROMPTS.length;
    renderJournal();
  });

  document.getElementById('journalContentInput').addEventListener('input', (e) => {
    const words = e.target.value.trim().split(/\s+/).filter(Boolean).length;
    document.getElementById('journalWordCount').textContent = words + (words === 1 ? ' word' : ' words');
  });

  document.getElementById('saveJournalBtn').addEventListener('click', () => {
    const content = sanitizeText(document.getElementById('journalContentInput').value, 10000);
    if (!content) {
      showToast('Write a few words before saving.');
      return;
    }
    const rawTitle = sanitizeText(document.getElementById('journalTitleInput').value, 120);
    const title = rawTitle || content.slice(0, 36) + (content.length > 36 ? '...' : '');
    const words = content.split(/\s+/).filter(Boolean).length;
    state.journalEntries.unshift({
      id: 'j_' + Date.now(),
      title: title,
      content: content,
      wordCount: words,
      fontStyle: state.fontStyle,
      dateLabel: new Date().toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' }),
      createdAt: new Date().toISOString()
    });
    document.getElementById('journalTitleInput').value = '';
    document.getElementById('journalContentInput').value = '';
    document.getElementById('journalWordCount').textContent = '0 words';
    saveState();
    renderJournal();
    showToast('Journal entry saved');
  });

  document.getElementById('saveNameBtn').addEventListener('click', () => {
    state.preferredName = sanitizeText(document.getElementById('preferredNameInput').value, 40);
    saveState();
    renderHeader();
    showToast('Preferred name updated');
  });

  document.getElementById('exportJsonBtn').addEventListener('click', () => {
    const payload = {
      app: 'Stillspace for iOS (Local Web App)',
      exportedAtUtc: new Date().toISOString(),
      preferredName: state.preferredName,
      moodLogs: state.moodLogs,
      journalEntries: state.journalEntries,
      savedAffirmations: state.savedAffirmations
    };
    triggerDownload(JSON.stringify(payload, null, 2), 'stillspace_ios_backup.json', 'application/json');
    showToast('JSON backup exported');
  });

  document.getElementById('clearDataBtn').addEventListener('click', () => {
    if (!window.confirm('Erase all mood logs, journal entries, and saved affirmations stored on this device?')) return;
    stopAudio();
    localStorage.removeItem(STORAGE_KEY);
    state = defaultState();
    selectedMoodId = 'grounded';
    selectedTags.clear();
    renderAll();
    showToast('All local data erased');
  });

  // Safari Add-to-Home-Screen Banner
  const installBanner = document.getElementById('installBanner');
  if (!device.isStandalone && localStorage.getItem(INSTALL_DISMISSED_KEY) !== '1') {
    installBanner.classList.remove('hidden');
  }
  document.getElementById('dismissInstallBtn').addEventListener('click', () => {
    installBanner.classList.add('hidden');
    localStorage.setItem(INSTALL_DISMISSED_KEY, '1');
  });

  // ---------- 9. 4-7-8 Breathing Exercise ----------
  let breathTimer = null;
  const breathPhases = [
    { name: 'Inhale', secs: 4, cls: 'expand' },
    { name: 'Hold', secs: 7, cls: 'hold' },
    { name: 'Exhale', secs: 8, cls: 'contract' }
  ];

  function stopBreathing() {
    clearInterval(breathTimer);
    breathTimer = null;
    document.getElementById('breathingModal').classList.add('hidden');
  }

  document.getElementById('openBreathingBtn').addEventListener('click', () => {
    document.getElementById('breathingModal').classList.remove('hidden');
    const orb = document.getElementById('breathOrb');
    const phaseEl = document.getElementById('breathPhase');
    const countEl = document.getElementById('breathCount');
    let pIdx = 0;
    let remaining = breathPhases[0].secs;

    function tick() {
      const phase = breathPhases[pIdx];
      phaseEl.textContent = phase.name;
      countEl.textContent = String(remaining);
      orb.className = 'breath-orb ' + phase.cls;
      remaining--;
      if (remaining < 1) {
        pIdx = (pIdx + 1) % breathPhases.length;
        remaining = breathPhases[pIdx].secs;
      }
    }
    tick();
    breathTimer = setInterval(tick, 1000);
  });

  document.getElementById('closeBreathingBtn').addEventListener('click', stopBreathing);

  // ---------- 10. PIN Lock Gate & Setup ----------
  let enteredPin = '';
  let lockoutTimer = null;

  function renderPinDots() {
    document.querySelectorAll('#pinDots .pin-dot').forEach((dot, idx) => {
      dot.classList.toggle('filled', idx < enteredPin.length);
    });
  }

  function setKeypadEnabled(enabled) {
    document.querySelectorAll('#pinKeypad .pin-key').forEach((btn) => {
      btn.disabled = !enabled;
    });
  }

  function startLockoutCountdown(remainingSec) {
    clearInterval(lockoutTimer);
    setKeypadEnabled(false);
    let secs = Math.max(1, remainingSec);
    document.getElementById('pinErrorText').textContent = 'Too many attempts. Try again in ' + secs + 's.';
    lockoutTimer = setInterval(() => {
      secs--;
      if (secs <= 0) {
        clearInterval(lockoutTimer);
        lockoutTimer = null;
        document.getElementById('pinErrorText').textContent = '';
        setKeypadEnabled(true);
      } else {
        document.getElementById('pinErrorText').textContent = 'Too many attempts. Try again in ' + secs + 's.';
      }
    }, 1000);
  }

  async function verifyEnteredPin() {
    const now = Date.now();
    if (state.pinLockoutUntilMs > now) {
      startLockoutCountdown(Math.ceil((state.pinLockoutUntilMs - now) / 1000));
      enteredPin = '';
      renderPinDots();
      return;
    }

    const candidateHash = await hashPin(enteredPin, state.pinSalt);
    const ok = constantTimeEqual(base64ToBytes(candidateHash), base64ToBytes(state.pinHash));
    if (ok) {
      state.pinFailedAttempts = 0;
      state.pinLockoutUntilMs = 0;
      saveState();
      enteredPin = '';
      renderPinDots();
      document.getElementById('pinErrorText').textContent = '';
      pinLockGate.classList.add('hidden');
      appShell.classList.remove('hidden');
      bottomNavWrap.classList.remove('hidden');
      return;
    }

    state.pinFailedAttempts = (state.pinFailedAttempts || 0) + 1;
    enteredPin = '';
    renderPinDots();
    if (state.pinFailedAttempts >= PIN_MAX_ATTEMPTS) {
      state.pinFailedAttempts = 0;
      state.pinLockoutUntilMs = now + PIN_LOCKOUT_MS;
      saveState();
      startLockoutCountdown(Math.ceil(PIN_LOCKOUT_MS / 1000));
    } else {
      const left = PIN_MAX_ATTEMPTS - state.pinFailedAttempts;
      saveState();
      document.getElementById('pinErrorText').textContent = "PIN doesn't match (" + left + (left === 1 ? ' attempt' : ' attempts') + ' left).';
    }
  }

  function buildKeypad() {
    const pad = document.getElementById('pinKeypad');
    pad.replaceChildren();
    const layout = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '', '0', '⌫'];
    layout.forEach((label) => {
      if (label === '') {
        pad.appendChild(document.createElement('span'));
        return;
      }
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'pin-key';
      btn.textContent = label;
      btn.addEventListener('click', () => {
        if (label === '⌫') {
          enteredPin = enteredPin.slice(0, -1);
          renderPinDots();
          return;
        }
        if (enteredPin.length < 4) {
          enteredPin += label;
          renderPinDots();
          if (enteredPin.length === 4) {
            verifyEnteredPin();
          }
        }
      });
      pad.appendChild(btn);
    });
  }

  function lockNow() {
    if (!hasPinEnabled()) return;
    stopAudio();
    enteredPin = '';
    renderPinDots();
    appShell.classList.add('hidden');
    bottomNavWrap.classList.add('hidden');
    pinLockGate.classList.remove('hidden');
    const now = Date.now();
    if (state.pinLockoutUntilMs > now) {
      startLockoutCountdown(Math.ceil((state.pinLockoutUntilMs - now) / 1000));
    } else {
      setKeypadEnabled(true);
    }
  }

  document.getElementById('quickLockBtn').addEventListener('click', lockNow);

  document.getElementById('managePinBtn').addEventListener('click', () => {
    if (!window.crypto || !window.crypto.subtle) {
      showToast('Secure PIN requires HTTPS on Safari.');
      return;
    }
    document.getElementById('newPinInput').value = '';
    document.getElementById('setPinError').textContent = '';
    document.getElementById('setPinModal').classList.remove('hidden');
  });

  document.getElementById('cancelSetPinBtn').addEventListener('click', () => {
    document.getElementById('setPinModal').classList.add('hidden');
  });

  document.getElementById('confirmSetPinBtn').addEventListener('click', async () => {
    const pin = document.getElementById('newPinInput').value.trim();
    if (!isValidPin(pin)) {
      document.getElementById('setPinError').textContent = 'Enter exactly 4 digits (0–9).';
      return;
    }
    const salt = generateSaltB64();
    const hash = await hashPin(pin, salt);
    state.pinSalt = salt;
    state.pinHash = hash;
    state.pinFailedAttempts = 0;
    state.pinLockoutUntilMs = 0;
    saveState();
    document.getElementById('setPinModal').classList.add('hidden');
    renderPinSettings();
    showToast('4-digit Privacy PIN saved securely');
  });

  document.getElementById('disablePinBtn').addEventListener('click', () => {
    state.pinSalt = '';
    state.pinHash = '';
    state.pinFailedAttempts = 0;
    state.pinLockoutUntilMs = 0;
    saveState();
    renderPinSettings();
    showToast('Privacy PIN turned off');
  });

  // Boot iOS Sanctuary
  buildKeypad();
  renderAll();
  if (hasPinEnabled()) {
    lockNow();
  } else {
    appShell.classList.remove('hidden');
    bottomNavWrap.classList.remove('hidden');
  }
})();
