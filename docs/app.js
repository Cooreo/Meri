(() => {
  // Subtle drifting particles matching the ocean backdrop
  const canvas = document.getElementById('particles');
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (canvas && !reduced) {
    const ctx = canvas.getContext('2d');
    const particles = [];
    const resize = () => {
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
    };
    resize();
    window.addEventListener('resize', resize, { passive: true });
    for (let i = 0; i < 42; i++) {
      particles.push({
        x: Math.random() * canvas.width,
        y: Math.random() * canvas.height,
        r: Math.random() * 2.1 + 0.6,
        vy: Math.random() * 0.24 + 0.08,
        vx: (Math.random() - 0.5) * 0.14,
        alpha: Math.random() * 0.26 + 0.08
      });
    }
    const tick = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      for (const p of particles) {
        p.y -= p.vy;
        p.x += p.vx;
        if (p.y < -10) {
          p.y = canvas.height + 10;
          p.x = Math.random() * canvas.width;
        }
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fillStyle = `rgba(218, 236, 255, ${p.alpha})`;
        ctx.fill();
      }
      requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }

  // Live ticking countdown in the hero orb
  const countdownEl = document.getElementById('hero-countdown');
  if (countdownEl) {
    let remaining = 3 * 3600 + 42 * 60 + 18;
    const render = () => {
      const h = Math.floor(remaining / 3600);
      const m = Math.floor((remaining % 3600) / 60);
      const s = remaining % 60;
      countdownEl.textContent = `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
      if (remaining > 0) remaining -= 1;
    };
    render();
    setInterval(render, 1000);
  }

  // Populate download card dynamically from version.json
  const button = document.querySelector('[data-apk-download]');
  const metaEl = document.getElementById('download-meta');
  const hashEl = document.getElementById('download-hash');
  const statusEl = document.getElementById('download-status');
  if (button) {
    fetch('version.json', { cache: 'no-store' })
      .then(res => {
        if (!res.ok) throw new Error('Unavailable');
        return res.json();
      })
      .then(info => {
        if (!info || !info.apk) return;
        const label = info.versionName && info.versionName.includes('.')
          ? `v${info.versionName}`
          : `v${info.versionCode}`;
        const url = new URL(info.apk, document.baseURI);
        button.href = url.href;
        const sizeMb = info.sizeBytes ? `${(info.sizeBytes / (1024 * 1024)).toFixed(1)} MB` : '6.6 MB';
        button.textContent = `Download Meridian ${label} (${sizeMb})`;
        if (metaEl) metaEl.textContent = `${label} · Build ${info.versionCode} · ${sizeMb} · Android 8.0+`;
        if (hashEl && info.sha256) hashEl.textContent = `SHA-256: ${info.sha256}`;
        if (statusEl && !String(info.versionName || '').includes('.')) {
          statusEl.textContent = 'Currently serving the latest signed release (v3). Meridian 2.0.0 redesign is built on branch arena/3f62718c-meri awaiting release signing with the existing key.';
        }
      })
      .catch(() => {
        // Static fallback already present
      });
  }
})();
