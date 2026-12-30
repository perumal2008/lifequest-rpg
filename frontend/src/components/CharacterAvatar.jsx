import React from 'react';
import { Code2, Cpu, Crown, Flame, Shield, Swords } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

export const AVATAR_CRESTS = [
  { id: 'avatar3d:male', label: '3D Vanguard (Male)', accent: '#49B8FF', bg: 'linear-gradient(135deg, #132542, #080A12)', icon: Shield },
  { id: 'avatar3d:female', label: '3D Valkyrie (Female)', accent: '#A77BFF', bg: 'linear-gradient(135deg, #251544, #080A12)', icon: Swords },
  { id: 'crest:vanguard', label: 'Golden Vanguard', accent: '#E8B84A', bg: 'linear-gradient(135deg, #271E0E, #111827)', icon: Shield },
  { id: 'crest:cyber-warden', label: 'Cyber Sentinel', accent: '#46A5FF', bg: 'linear-gradient(135deg, #0D2036, #0B0E14)', icon: Swords },
  { id: 'crest:neural-architect', label: 'Arcane AI Architect', accent: '#A66BFF', bg: 'linear-gradient(135deg, #21123B, #0B0E14)', icon: Cpu },
  { id: 'crest:code-forger', label: 'System Forger', accent: '#32D69A', bg: 'linear-gradient(135deg, #0D2921, #0B0E14)', icon: Code2 },
  { id: 'crest:relentless', label: 'Relentless Flame', accent: '#FF5B67', bg: 'linear-gradient(135deg, #331118, #0B0E14)', icon: Flame },
  { id: 'crest:sovereign', label: 'Sovereign Crown', accent: '#F7D479', bg: 'linear-gradient(135deg, #281F0C, #1F1233)', icon: Crown },
];

export default function CharacterAvatar({ avatarUrl, playerName = 'Player', size = 56, onClick }) {
  let activeTheme =
    (typeof document !== 'undefined' && document.documentElement.getAttribute('data-theme')) || 'dark';
  try {
    const themeCtx = useTheme();
    if (themeCtx?.theme) activeTheme = themeCtx.theme;
  } catch {
    // fallback if rendered outside ThemeProvider in tests
  }
  const isLightTheme = activeTheme === 'light';
  const isGreenTheme = activeTheme === 'green';
  const isFireTheme = activeTheme === 'fire';
  const crest = AVATAR_CRESTS.find((c) => c.id === avatarUrl);
  const isCustomImage =
    avatarUrl &&
    !avatarUrl.startsWith('crest:') &&
    !avatarUrl.startsWith('avatar3d:') &&
    (avatarUrl.startsWith('http') || avatarUrl.startsWith('data:image') || avatarUrl.startsWith('/'));

  const defaultHunterAvatar = isFireTheme
    ? '/assets/avatar-hunter-fire.png'
    : isLightTheme
      ? '/assets/avatar-hunter-light.png'
      : '/assets/avatar-hunter.png';
  const resolvedSrc = isCustomImage ? avatarUrl : defaultHunterAvatar;
  const accent = crest?.accent || (isFireTheme ? '#FF5A1F' : isGreenTheme ? '#00D68F' : isLightTheme ? '#0875B9' : '#8B5CF6');

  return (
    <div
      onClick={onClick}
      role={onClick ? 'button' : undefined}
      tabIndex={onClick ? 0 : undefined}
      title={crest ? `${crest.label} — ${playerName}` : playerName}
      style={{
        width: size,
        height: size,
        borderRadius: '50%',
        display: 'grid',
        placeItems: 'center',
        background: 'radial-gradient(circle, rgba(124,58,237,0.28), rgba(5,7,17,0.92))',
        border: `2px solid ${accent}`,
        boxShadow: `0 0 18px ${accent}55`,
        overflow: 'hidden',
        flexShrink: 0,
        cursor: onClick ? 'pointer' : 'default',
        position: 'relative',
      }}
    >
      <img
        src={resolvedSrc}
        alt={`${playerName} Hunter Avatar`}
        style={{ width: '100%', height: '100%', objectFit: 'cover', display: 'block' }}
      />
    </div>
  );
}
