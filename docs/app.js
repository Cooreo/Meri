(() => {
  const button = document.querySelector('[data-apk-download]');
  if (!button) return;
  const fallback = button.getAttribute('href');
  fetch('version.json', { cache: 'no-store' })
    .then(response => {
      if (!response.ok) throw new Error('Version unavailable');
      return response.json();
    })
    .then(version => {
      if (!version || !Number.isInteger(version.versionCode) || !version.apk) return;
      const url = new URL(version.apk, document.baseURI);
      button.href = url.href;
      button.textContent = `Download Meridian v${version.versionCode}`;
      button.dataset.version = String(version.versionCode);
    })
    .catch(() => {
      button.href = fallback;
    });
})();
