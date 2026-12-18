import React, { useMemo } from 'react';
import { Canvas } from '@react-three/fiber';
import { OrbitControls, Sparkles } from '@react-three/drei';
import CharacterModelRig from './CharacterModelRig';
import WebGLErrorBoundary, { isWebGLAvailable } from './WebGLErrorBoundary';
import CharacterAvatar from '../CharacterAvatar';

function StaticFallback({ gender, playerName, level, height }) {
  return (
    <div
      className="mmorpg-static-fallback"
      style={{ height, display: 'grid', placeItems: 'center', textAlign: 'center', padding: 18 }}
    >
      <div>
        <div className="mmorpg-aura-ring" style={{ margin: '0 auto 12px' }}>
          <CharacterAvatar
            avatarUrl={gender === 'female' ? 'crest:neural-architect' : 'crest:vanguard'}
            playerName={playerName}
            size={84}
          />
        </div>
        <div className="rpg-title" style={{ fontSize: 15, color: 'var(--gold-400)' }}>
          {gender === 'female' ? 'Astral Valkyrie' : 'Golden Vanguard'}
        </div>
        <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>
          Level {level} · 2D Tactical Crest Mode
        </div>
      </div>
    </div>
  );
}

export default function CharacterStage3D({
  gender = 'male',
  playerName = 'Player',
  playerClass = 'BALANCED_SPECIALIST',
  level = 1,
  action = 'idle',
  performanceMode = 'balanced',
  reducedMotion = false,
  height = 360,
  enableZoom = true,
}) {
  const webglOk = useMemo(() => isWebGLAvailable(), []);
  const useStatic = !webglOk || performanceMode === 'static';

  if (useStatic) {
    return <StaticFallback gender={gender} playerName={playerName} level={level} height={height} />;
  }

  const dpr = performanceMode === 'high' ? [1, 1.75] : [1, 1.25];
  const particleCount = reducedMotion ? 0 : performanceMode === 'high' ? 28 : 12;

  return (
    <WebGLErrorBoundary fallback={<StaticFallback gender={gender} playerName={playerName} level={level} height={height} />}>
      <div style={{ width: '100%', height, position: 'relative' }}>
        <Canvas
          dpr={dpr}
          camera={{ position: [0, 0.55, 3.35], fov: 40 }}
          gl={{ antialias: true, alpha: true, powerPreference: 'high-performance' }}
        >
          <ambientLight intensity={0.65} />
          <directionalLight position={[3.2, 4.5, 3.5]} intensity={1.75} color="#FFE5A3" />
          <directionalLight position={[-3.2, 2.5, -2.5]} intensity={1.1} color="#49B8FF" />
          <pointLight position={[0, -0.7, 0.8]} intensity={1.35} color={gender === 'female' ? '#A77BFF' : '#49B8FF'} distance={5} />

          <CharacterModelRig
            gender={gender}
            playerClass={playerClass}
            action={action}
            reducedMotion={reducedMotion}
          />

          {particleCount > 0 && (
            <Sparkles
              count={particleCount}
              scale={[2.6, 2.4, 2.6]}
              size={2.2}
              speed={action === 'levelUp' ? 0.9 : 0.3}
              color={gender === 'female' ? '#A77BFF' : '#F5C451'}
            />
          )}

          <OrbitControls
            enablePan={false}
            enableZoom={enableZoom}
            minDistance={2.2}
            maxDistance={4.7}
            minPolarAngle={Math.PI / 3.2}
            maxPolarAngle={Math.PI / 1.9}
            autoRotate={!reducedMotion && action === 'idle'}
            autoRotateSpeed={0.55}
          />
        </Canvas>
      </div>
    </WebGLErrorBoundary>
  );
}
