import React from 'react';
import { Moon, Sun } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

export default function ThemeToggle() {
  const { isDark, toggleTheme } = useTheme();
  const tooltip = isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode';

  return (
    <button
      type="button"
      className={`lq-theme-toggle ${isDark ? 'is-dark' : 'is-light'}`}
      onClick={toggleTheme}
      title={tooltip}
      aria-label={tooltip}
      aria-pressed={!isDark}
      data-testid="theme-toggle"
    >
      <span className="lq-theme-toggle-track" aria-hidden="true">
        <span className={`lq-theme-slot ${!isDark ? 'active' : ''}`}>
          <Sun size={14} />
        </span>
        <span className={`lq-theme-slot ${isDark ? 'active' : ''}`}>
          <Moon size={14} />
        </span>
        <span className="lq-theme-thumb" />
      </span>
    </button>
  );
}
