import React, { Suspense, lazy } from 'react';
import CharacterAvatar from '../CharacterAvatar';

const LazyStage3D = lazy(() => import('./CharacterStage3D'));

export default function CharacterStage3DWrapper(props) {
  const { gender = 'male', playerName = 'Player', height = 360 } = props;

  return (
    <Suspense
      fallback={
        <div
          className="mmorpg-static-fallback"
          style={{ height, display: 'grid', placeItems: 'center', textAlign: 'center', padding: 18 }}
        >
          <div>
            <CharacterAvatar
              avatarUrl={gender === 'female' ? 'crest:neural-architect' : 'crest:vanguard'}
              playerName={playerName}
              size={76}
            />
            <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 10 }}>
              Summoning 3D Character Stage...
            </div>
          </div>
        </div>
      }
    >
      <LazyStage3D {...props} />
    </Suspense>
  );
}
