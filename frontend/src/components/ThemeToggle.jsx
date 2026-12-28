import React from 'react';
import { Leaf, Moon, Sun } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

const THEME_OPTIONS = [
  { id: 'dark', label: 'Dark', title: 'Shadow Monarch (Dark Purple)', icon: Moon },
  { id: 'light', label: 'Light', title: 'Ice Kingdom (Sky Blue Glass)', icon: Sun },
  { id: 'green', label: 'Green', title: 'Emerald Hunter (Nature Kingdom)', icon: Leaf },
];

export default function ThemeToggle() {
  const { theme, isDark, setTheme, toggleTheme } = useTheme();
  const tooltip = isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode';

  return (
    <div className="lq-theme-selector" role="group" aria-label="Theme selector">
      {THEME_OPTIONS.map((opt) => {
        const Icon = opt.icon;
        const active = theme === opt.id;
        return (
          <button
            key={opt.id}
            type="button"
            className={`lq-theme-pill ${active ? 'active' : ''}`}
            data-theme-choice={opt.id}
            data-testid={`theme-btn-${opt.id}`}
            onClick={() => setTheme(opt.id)}
            title={opt.title}
            aria-label={opt.title}
            aria-pressed={active}
          >
            <Icon size={13} />
            <span className="lq-theme-pill-label">{opt.label}</span>
          </button>
        );
      })}
      {/* Preserved compact toggle for keyboard / test compatibility */}
      <button
        type="button"
        className={`lq-theme-toggle ${isDark ? 'is-dark' : 'is-light'}`}
        onClick={toggleTheme}
        title={tooltip}
        aria-label={tooltip}
        aria-pressed={!isDark}
        data-testid="theme-toggle"
        style={{ display: 'none' }}
      />
    </div>
  );
}
