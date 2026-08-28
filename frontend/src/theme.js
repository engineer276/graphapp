const THEME_KEY = 'graphapp-theme';

export function getTheme() {
  if (typeof document === 'undefined') return 'dark';
  return document.documentElement.getAttribute('data-theme') || 'dark';
}

export function setTheme(theme) {
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', theme);
  }
  try {
    localStorage.setItem(THEME_KEY, theme);
  } catch {
    /* storage unavailable — theme still applies for the session */
  }
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event('graphapp-theme-change'));
  }
}
