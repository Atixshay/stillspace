(function () {
  // 1. Theme toggle (Warm Oat / Night) synced across all pages
  const root = document.documentElement;
  const toggle = document.getElementById('themeToggle');
  const sun = document.getElementById('themeIconSun');
  const moon = document.getElementById('themeIconMoon');

  function applyTheme(dark) {
    root.classList.toggle('dark', dark);
    if (sun) sun.style.display = dark ? 'block' : 'none';
    if (moon) moon.style.display = dark ? 'none' : 'block';
  }

  const savedTheme = localStorage.getItem('stillspace_web_theme');
  const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  applyTheme(savedTheme ? savedTheme === 'dark' : prefersDark);

  if (toggle) {
    toggle.addEventListener('click', () => {
      const nextDark = !root.classList.contains('dark');
      applyTheme(nextDark);
      localStorage.setItem('stillspace_web_theme', nextDark ? 'dark' : 'light');
    });
  }

  // 2. Mobile navigation drawer
  const mobileMenuBtn = document.getElementById('mobileMenuBtn');
  const mobileDrawer = document.getElementById('mobileDrawer');
  if (mobileMenuBtn && mobileDrawer) {
    mobileMenuBtn.addEventListener('click', () => {
      const isOpen = mobileDrawer.classList.toggle('open');
      mobileMenuBtn.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
    });

    mobileDrawer.querySelectorAll('a').forEach((link) => {
      link.addEventListener('click', () => {
        mobileDrawer.classList.remove('open');
        mobileMenuBtn.setAttribute('aria-expanded', 'false');
      });
    });

    document.addEventListener('click', (e) => {
      if (!mobileDrawer.classList.contains('open')) return;
      if (!mobileDrawer.contains(e.target) && !mobileMenuBtn.contains(e.target)) {
        mobileDrawer.classList.remove('open');
        mobileMenuBtn.setAttribute('aria-expanded', 'false');
      }
    });
  }

  // 3. GitHub Releases API: resolve direct APK URL + live download count
  const fallbackApkUrl = 'https://github.com/Atixshay/stillspace/releases/download/Releases/app-debug.apk';
  let resolvedApkUrl = fallbackApkUrl;
  let resolvedApkName = 'app-debug.apk';

  const heroCountEl = document.getElementById('heroDownloadCount');
  const assetDownloadsEl = document.getElementById('assetDownloads');
  const heroLabelEl = document.getElementById('heroDownloadLabel');
  const primaryBtnTextEl = document.getElementById('primaryApkButtonText');
  const assetFileEl = document.getElementById('assetFileName');
  const assetSizeEl = document.getElementById('assetSize');
  const releaseTagChipEl = document.getElementById('releaseTagChip');
  const heroReleaseTextEl = document.getElementById('heroReleaseText');
  const assetDigestRowEl = document.getElementById('assetDigestRow');
  const statusNoticeEl = document.getElementById('downloadStatusNotice');

  function formatCount(num) {
    try {
      return new Intl.NumberFormat().format(num);
    } catch (_) {
      return String(num);
    }
  }

  function applyReleaseData(releaseList) {
    const releases = Array.isArray(releaseList) ? releaseList : [releaseList];
    let totalApkDownloads = 0;
    let chosenRelease = null;
    let chosenAsset = null;

    for (const rel of releases) {
      if (!rel || !Array.isArray(rel.assets)) continue;
      const apks = rel.assets.filter(
        (a) => typeof a.name === 'string' && a.name.toLowerCase().endsWith('.apk')
      );
      for (const apk of apks) {
        if (typeof apk.download_count === 'number') {
          totalApkDownloads += apk.download_count;
        }
      }
      if (apks.length > 0 && (!chosenRelease || rel.tag_name === 'Releases')) {
        chosenRelease = rel;
        chosenAsset = apks[0];
      }
    }

    if (!chosenAsset || !chosenAsset.browser_download_url) return false;

    resolvedApkUrl = chosenAsset.browser_download_url;
    resolvedApkName = chosenAsset.name;
    const sizeMb = chosenAsset.size ? (chosenAsset.size / (1024 * 1024)).toFixed(1) + ' MB' : 'Available';
    const formattedDownloads = formatCount(totalApkDownloads);

    document.querySelectorAll('[data-apk-download="true"]').forEach((el) => {
      el.href = resolvedApkUrl;
      el.setAttribute('download', resolvedApkName);
    });

    if (heroLabelEl) heroLabelEl.textContent = 'Download ' + resolvedApkName + ' (' + sizeMb + ')';
    if (primaryBtnTextEl) primaryBtnTextEl.textContent = 'Download ' + resolvedApkName;
    if (assetFileEl) assetFileEl.textContent = resolvedApkName;
    if (assetSizeEl) assetSizeEl.textContent = sizeMb;
    if (assetDownloadsEl) assetDownloadsEl.textContent = formattedDownloads;
    if (heroCountEl) {
      heroCountEl.textContent = formattedDownloads + (totalApkDownloads === 1 ? ' download' : ' downloads');
    }
    if (chosenRelease.tag_name && releaseTagChipEl) {
      releaseTagChipEl.textContent = 'Tag: ' + chosenRelease.tag_name;
    }
    if (heroReleaseTextEl) {
      heroReleaseTextEl.textContent = (chosenRelease.name || 'Latest Android Release') + ' · ' + sizeMb;
    }
    if (chosenAsset.digest && assetDigestRowEl) {
      assetDigestRowEl.textContent = chosenAsset.digest;
    }
    return true;
  }

  const releaseLookupPromise = (async function resolveReleaseApk() {
    const endpoints = [
      'https://api.github.com/repos/Atixshay/stillspace/releases?per_page=20',
      'https://api.github.com/repos/Atixshay/stillspace/releases/tags/Releases',
      'https://api.github.com/repos/Atixshay/stillspace/releases/latest'
    ];
    for (const endpoint of endpoints) {
      try {
        const res = await fetch(endpoint, {
          headers: { Accept: 'application/vnd.github+json' }
        });
        if (!res.ok) continue;
        const payload = await res.json();
        if (applyReleaseData(payload)) {
          return resolvedApkUrl;
        }
      } catch (_) {
        // Try next endpoint
      }
    }
    if (heroCountEl && heroCountEl.textContent === 'Loading downloads...') {
      heroCountEl.textContent = 'Direct APK';
    }
    if (assetDownloadsEl && assetDownloadsEl.textContent === 'Loading...') {
      assetDownloadsEl.textContent = 'Check GitHub';
    }
    return resolvedApkUrl;
  })();

  function triggerDirectDownload(url, fileName) {
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', fileName || 'app-debug.apk');
    link.style.display = 'none';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }

  document.querySelectorAll('[data-apk-download="true"]').forEach((btn) => {
    btn.addEventListener('click', async (e) => {
      e.preventDefault();
      if (statusNoticeEl) statusNoticeEl.textContent = 'Starting download for ' + resolvedApkName + '...';
      if (heroReleaseTextEl) heroReleaseTextEl.textContent = 'Starting download: ' + resolvedApkName + '...';
      await releaseLookupPromise;
      triggerDirectDownload(resolvedApkUrl, resolvedApkName);
      if (statusNoticeEl) statusNoticeEl.textContent = 'Download started (' + resolvedApkName + '). Check your browser downloads.';
    });
  });
})();
