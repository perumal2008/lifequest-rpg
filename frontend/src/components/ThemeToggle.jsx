import React from 'react';
import { Flame, Leaf, Moon, Sun } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

const THEME_OPTIONS = [
  { id: 'green', label: 'Green', dot: '#00D68F', title: 'Emerald Hunter (Nature Kingdom)', icon: Leaf },
  { id: 'light', label: 'Light', dot: '#38BDF8', title: 'Sky Awakening (Ice Blue Glass)', icon: Sun },
  { id: 'dark', label: 'Dark', dot: '#8B5CF6', title: 'Shadow Awakening (Purple & Cyan)', icon: Moon },
  { id: 'fire', label: 'Fire', dot: '#FF5A1F', title: 'Inferno Awakening (Volcanic Flame)', icon: Flame },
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
            <span
              className="lq-theme-dot"
              aria-hidden="true"
              style={{
                width: 7,
                height: 7,
                borderRadius: '50%',
                background: opt.dot,
                boxShadow: active ? `0 0 8px ${opt.dot}` : 'none',
                flexShrink: 0,
              }}
            />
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
