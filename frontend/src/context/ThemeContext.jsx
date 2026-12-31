import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';

const THEME_STORAGE_KEY = 'lifequest_theme';
const ThemeContext = createContext(null);

const VALID_THEMES = ['dark', 'light', 'green', 'fire'];

function resolveInitialTheme() {
  try {
    const saved = localStorage.getItem(THEME_STORAGE_KEY);
    if (VALID_THEMES.includes(saved)) return saved;
  } catch {
    // ignore storage errors
  }
  return 'dark';
}

export function ThemeProvider({ children }) {
  const [theme, setThemeState] = useState(resolveInitialTheme);

  const applyThemeToDom = useCallback((nextTheme) => {
    if (typeof document === 'undefined') return;
    const root = document.documentElement;
    // Disable background/color transitions for a single paint frame so header,
    // sidebar, and cards switch synchronously with zero dark-on-light flicker.
    root.classList.add('lq-theme-switching');
    root.setAttribute('data-theme', nextTheme);
    root.style.colorScheme = nextTheme === 'light' ? 'light' : 'dark';
    if (typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function') {
      window.requestAnimationFrame(() => {
        window.requestAnimationFrame(() => {
          root.classList.remove('lq-theme-switching');
        });
      });
    } else {
      root.classList.remove('lq-theme-switching');
    }
  }, []);

  useEffect(() => {
    applyThemeToDom(theme);
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // ignore storage errors
    }
  }, [theme, applyThemeToDom]);

  const setTheme = useCallback((nextTheme) => {
    setThemeState(VALID_THEMES.includes(nextTheme) ? nextTheme : 'dark');
  }, []);

  const toggleTheme = useCallback(() => {
    setThemeState((prev) => (prev === 'dark' ? 'light' : 'dark'));
  }, []);

  return (
    <ThemeContext.Provider
      value={{
        theme,
        isDark: theme === 'dark',
        isLight: theme === 'light',
        isGreen: theme === 'green',
        isFire: theme === 'fire',
        setTheme,
        toggleTheme,
      }}
    >
      {children}
    </ThemeContext.Provider>
  );
}

export function useTheme() {
  const ctx = useContext(ThemeContext);
  if (!ctx) {
    return {
      theme: 'dark',
      isDark: true,
      isLight: false,
      setTheme: () => {},
      toggleTheme: () => {},
    };
  }
  return ctx;
}
