import React, { Suspense, lazy } from 'react';
import CharacterAvatar from '../CharacterAvatar';

const LazyStage3D = lazy(() => import('./CharacterStage3D'));

export default function CharacterStage3DWrapper(props) {
  const {
    gender = 'male',
    playerName = 'Player',
    height = 360,
    performanceMode = 'balanced',
    action = 'idle',
  } = props;

  if (performanceMode === 'high') {
    return (
      <Suspense
        fallback={
          <div className="hunter-portal-stage" style={{ height }}>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Summoning 3D Character Stage...</div>
          </div>
        }
      >
        <LazyStage3D {...props} />
      </Suspense>
    );
  }

  if (performanceMode === 'static') {
    return (
      <div className="hunter-portal-stage" style={{ height }}>
        <div style={{ textAlign: 'center' }}>
          <div className="mmorpg-aura-ring" style={{ margin: '0 auto 10px' }}>
            <CharacterAvatar
              avatarUrl={gender === 'female' ? 'avatar3d:female' : 'avatar3d:male'}
              playerName={playerName}
              size={84}
            />
          </div>
          <div className="rpg-title" style={{ fontSize: 14, color: 'var(--holo-highlight)' }}>
            {gender === 'female' ? 'Valkyrie Hunter' : 'Shadow Vanguard'}
          </div>
        </div>
      </div>
    );
  }

  const artSrc = gender === 'female' ? '/art/hunter-female.jpg' : '/art/hunter-male.jpg';

  return (
    <div
      className="hunter-portal-stage"
      style={{
        height,
        boxShadow: action === 'levelUp' ? 'inset 0 0 42px rgba(255, 202, 101, 0.35)' : undefined,
      }}
    >
      <div className="hunter-portal-ring" />
      <img
        src={artSrc}
        alt={`${playerName} (${gender === 'female' ? 'Female' : 'Male'} Hunter)`}
        className="hunter-character-img"
      />
    </div>
  );
}
