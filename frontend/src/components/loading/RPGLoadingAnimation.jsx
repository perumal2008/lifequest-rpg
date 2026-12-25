import React from 'react';
import { Sparkles } from 'lucide-react';

const PARTICLE_OFFSETS = [
  { top: '6%', left: '50%', animationDelay: '0s' },
  { top: '26%', right: '4%', animationDelay: '0.35s' },
  { bottom: '18%', right: '10%', animationDelay: '0.7s' },
  { bottom: '6%', left: '46%', animationDelay: '1.05s' },
  { top: '34%', left: '5%', animationDelay: '0.55s' },
];

export default function RPGLoadingAnimation({ size = 'md', label = 'Synchronizing energy core' }) {
  const isSmall = size === 'sm';

  return (
    <div
      className={`rpg-orb-stage ${isSmall ? 'rpg-orb-stage--sm' : ''}`}
      role="img"
      aria-label={label}
    >
      <div className="rpg-orb-ring rpg-orb-ring--outer" aria-hidden="true" />
      <div className="rpg-orb-ring rpg-orb-ring--inner" aria-hidden="true" />
      <div className="rpg-orb-core">
        <Sparkles size={isSmall ? 14 : 24} />
      </div>
      {!isSmall &&
        PARTICLE_OFFSETS.map((pos, idx) => (
          <span
            key={idx}
            className="rpg-particle"
            aria-hidden="true"
            style={pos}
          />
        ))}
    </div>
  );
}
