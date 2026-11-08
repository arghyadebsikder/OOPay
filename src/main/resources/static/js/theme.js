(() => {
  let preference = 'system';
  try { preference = localStorage.getItem('oopay-theme') || 'system'; } catch {}
  const dark = preference === 'dark' || preference === 'system' && matchMedia('(prefers-color-scheme: dark)').matches;
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
  document.documentElement.dataset.themePreference = preference;
})();
