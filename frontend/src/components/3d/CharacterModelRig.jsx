import React, { useMemo, useRef } from 'react';
import { useFrame } from '@react-three/fiber';

/**
 * External GLB/GLTF asset registry structure:
 * Drop licensed rigged `.glb` files at `frontend/public/models/male.glb` and
 * `frontend/public/models/female.glb` when available; until then, LIFEQUEST renders
 * stylized-realistic articulated 3D MMORPG character rigs with zero external network dependency.
 */
export const CHARACTER_MODEL_CONFIG = {
  male: {
    id: 'avatar3d:male',
    label: 'Shadow Vanguard (Male)',
    subtitle: 'Midnight Hunter Rig',
    primaryArmor: '#0E1B33',
    trimColor: '#28C8FF',
    auraColor: '#28C8FF',
    cloakColor: '#122244',
    hairColor: '#101522',
    skinColor: '#D6A684',
  },
  female: {
    id: 'avatar3d:female',
    label: 'Astral Valkyrie (Female)',
    subtitle: 'Violet Sovereign Rig',
    primaryArmor: '#171538',
    trimColor: '#9A50FF',
    auraColor: '#9A50FF',
    cloakColor: '#1A254B',
    hairColor: '#1E1833',
    skinColor: '#DDAFA0',
  },
};

const CLASS_ACCENTS = {
  CYBERSECURITY_APPRENTICE: '#49B8FF',
  FULL_STACK_DEVELOPER: '#37D6A0',
  AI_ENGINEER_IN_TRAINING: '#A77BFF',
  SOFTWARE_ENGINEER: '#49B8FF',
  SCHOLAR: '#F5C451',
  PRODUCTIVITY_STRATEGIST: '#37D6A0',
  BALANCED_SPECIALIST: '#F5C451',
};

export default function CharacterModelRig({
  gender = 'male',
  playerClass = 'BALANCED_SPECIALIST',
  action = 'idle',
  reducedMotion = false,
}) {
  const rootRef = useRef();
  const torsoRef = useRef();
  const headRef = useRef();
  const leftArmRef = useRef();
  const rightArmRef = useRef();
  const cloakRef = useRef();
  const ringRef = useRef();
  const sigilRef = useRef();

  const palette = useMemo(() => {
    const base = CHARACTER_MODEL_CONFIG[gender === 'female' ? 'female' : 'male'];
    return {
      ...base,
      classGlow: CLASS_ACCENTS[playerClass] || base.auraColor,
    };
  }, [gender, playerClass]);

  const isFemale = gender === 'female';

  useFrame((state, delta) => {
    if (!rootRef.current) return;
    if (reducedMotion) return;

    const t = state.clock.elapsedTime;
    const celebrating = action === 'victory' || action === 'levelUp';
    const boost = action === 'levelUp' ? 1.55 : celebrating ? 1.25 : 1.0;

    // Breathing + idle weight shift
    rootRef.current.position.y = Math.sin(t * 1.8) * 0.03 * boost;
    if (torsoRef.current) {
      torsoRef.current.scale.y = 1 + Math.sin(t * 2.1) * 0.015;
      torsoRef.current.rotation.y = Math.sin(t * 0.7) * 0.05;
    }
    if (headRef.current) {
      headRef.current.rotation.y = Math.sin(t * 0.9) * 0.08;
      headRef.current.rotation.x = Math.sin(t * 1.4) * 0.03 - (celebrating ? 0.08 : 0);
    }

    // Arms: heroic celebration when mission completes / level up
    if (leftArmRef.current && rightArmRef.current) {
      const targetLeftZ = celebrating ? 0.65 + Math.sin(t * 5) * 0.08 : 0.14 + Math.sin(t * 1.8) * 0.03;
      const targetRightZ = celebrating ? -0.95 - Math.sin(t * 5) * 0.08 : -0.14 - Math.sin(t * 1.8) * 0.03;
      leftArmRef.current.rotation.z += (targetLeftZ - leftArmRef.current.rotation.z) * Math.min(1, delta * 5);
      rightArmRef.current.rotation.z += (targetRightZ - rightArmRef.current.rotation.z) * Math.min(1, delta * 5);
    }

    if (cloakRef.current) {
      cloakRef.current.rotation.x = 0.16 + Math.sin(t * 2.3) * 0.05;
    }
    if (ringRef.current) {
      ringRef.current.rotation.z += delta * (celebrating ? 1.4 : 0.35);
    }
    if (sigilRef.current) {
      sigilRef.current.rotation.y += delta * (celebrating ? 1.8 : 0.6);
      sigilRef.current.position.y = 1.15 + Math.sin(t * 2.4) * 0.08;
    }
  });

  // Shared proportions tailored for Male vs Female silhouettes
  const shoulderSpread = isFemale ? 0.25 : 0.31;
  const chestWidth = isFemale ? 0.34 : 0.44;
  const waistWidth = isFemale ? 0.24 : 0.33;
  const hipWidth = isFemale ? 0.33 : 0.34;
  const legSpread = isFemale ? 0.105 : 0.125;

  return (
    <group position={[0, -1.02, 0]}>
      {/* Runic Pedestal */}
      <mesh position={[0, 0.04, 0]} receiveShadow>
        <cylinderGeometry args={[0.92, 1.04, 0.08, 36]} />
        <meshStandardMaterial color="#121829" metalness={0.75} roughness={0.32} />
      </mesh>
      <mesh ref={ringRef} position={[0, 0.09, 0]} rotation={[-Math.PI / 2, 0, 0]}>
        <ringGeometry args={[0.7, 0.84, 48]} />
        <meshStandardMaterial
          color={palette.classGlow}
          emissive={palette.classGlow}
          emissiveIntensity={action === 'levelUp' ? 2.2 : 1.1}
          roughness={0.2}
        />
      </mesh>

      {/* Articulated Character Root */}
      <group ref={rootRef}>
        {/* Legs & Greaves */}
        {[-legSpread, legSpread].map((x, idx) => (
          <group key={idx} position={[x, 0.48, 0]}>
            <mesh position={[0, 0.16, 0]} castShadow>
              <capsuleGeometry args={[isFemale ? 0.068 : 0.082, 0.32, 8, 16]} />
              <meshStandardMaterial color="#151C2F" metalness={0.55} roughness={0.45} />
            </mesh>
            {/* Armored Boot / Greave */}
            <mesh position={[0, -0.18, 0.02]} castShadow>
              <cylinderGeometry args={[isFemale ? 0.068 : 0.08, isFemale ? 0.075 : 0.09, 0.34, 14]} />
              <meshStandardMaterial color={palette.primaryArmor} metalness={0.75} roughness={0.28} />
            </mesh>
            <mesh position={[0, -0.35, 0.06]}>
              <boxGeometry args={[isFemale ? 0.13 : 0.15, 0.08, 0.22]} />
              <meshStandardMaterial color={palette.trimColor} metalness={0.82} roughness={0.25} />
            </mesh>
          </group>
        ))}

        {/* Pelvis / Armored Belt */}
        <mesh position={[0, 0.82, 0]} castShadow>
          <cylinderGeometry args={[waistWidth * 0.56, hipWidth * 0.55, 0.18, 18]} />
          <meshStandardMaterial color={palette.primaryArmor} metalness={0.65} roughness={0.32} />
        </mesh>
        <mesh position={[0, 0.88, 0.14]}>
          <boxGeometry args={[0.12, 0.09, 0.04]} />
          <meshStandardMaterial color={palette.trimColor} metalness={0.9} roughness={0.2} emissive={palette.trimColor} emissiveIntensity={0.25} />
        </mesh>

        {/* Female Battle Skirt / Sash or Male Tassets */}
        {isFemale ? (
          <mesh position={[0, 0.68, -0.02]} rotation={[0.08, 0, 0]}>
            <cylinderGeometry args={[0.18, 0.31, 0.32, 20, 1, true]} />
            <meshStandardMaterial color={palette.cloakColor} roughness={0.55} side={2} />
          </mesh>
        ) : (
          [-0.17, 0.17].map((x, idx) => (
            <mesh key={idx} position={[x, 0.71, 0.06]} rotation={[0.05, 0, x > 0 ? -0.15 : 0.15]}>
              <boxGeometry args={[0.13, 0.2, 0.16]} />
              <meshStandardMaterial color={palette.primaryArmor} metalness={0.75} roughness={0.3} />
            </mesh>
          ))
        )}

        {/* Torso & Arcane Chestplate */}
        <group ref={torsoRef} position={[0, 1.15, 0]}>
          <mesh castShadow>
            <cylinderGeometry args={[chestWidth * 0.54, waistWidth * 0.52, 0.52, 20]} />
            <meshStandardMaterial color={palette.primaryArmor} metalness={0.72} roughness={0.28} />
          </mesh>
          {/* Glowing Core Crystal */}
          <mesh position={[0, 0.07, chestWidth * 0.48]}>
            <octahedronGeometry args={[0.075, 0]} />
            <meshStandardMaterial
              color={palette.classGlow}
              emissive={palette.classGlow}
              emissiveIntensity={action === 'levelUp' ? 2.8 : 1.5}
              roughness={0.1}
            />
          </mesh>
          {/* Shoulder Pauldrons */}
          {[-shoulderSpread, shoulderSpread].map((x, idx) => (
            <mesh key={idx} position={[x, 0.21, 0]} rotation={[0, 0, x > 0 ? -0.35 : 0.35]} castShadow>
              <sphereGeometry args={[isFemale ? 0.105 : 0.135, 16, 12, 0, Math.PI * 2, 0, Math.PI * 0.65]} />
              <meshStandardMaterial color={palette.trimColor} metalness={0.85} roughness={0.22} />
            </mesh>
          ))}
        </group>

        {/* Flowing Cloak / Mantle */}
        <mesh ref={cloakRef} position={[0, 1.02, -0.18]} rotation={[0.16, 0, 0]} castShadow>
          <boxGeometry args={[isFemale ? 0.42 : 0.5, 0.88, 0.04]} />
          <meshStandardMaterial color={palette.cloakColor} roughness={0.68} metalness={0.15} />
        </mesh>

        {/* Left & Right Arms + Gauntlets */}
        <group ref={leftArmRef} position={[-shoulderSpread, 1.32, 0]}>
          <mesh position={[-0.04, -0.22, 0]} castShadow>
            <capsuleGeometry args={[isFemale ? 0.052 : 0.065, 0.34, 8, 12]} />
            <meshStandardMaterial color={palette.primaryArmor} metalness={0.65} roughness={0.35} />
          </mesh>
          <mesh position={[-0.05, -0.42, 0.02]}>
            <cylinderGeometry args={[0.058, 0.05, 0.16, 12]} />
            <meshStandardMaterial color={palette.trimColor} metalness={0.85} roughness={0.22} />
          </mesh>
        </group>

        <group ref={rightArmRef} position={[shoulderSpread, 1.32, 0]}>
          <mesh position={[0.04, -0.22, 0]} castShadow>
            <capsuleGeometry args={[isFemale ? 0.052 : 0.065, 0.34, 8, 12]} />
            <meshStandardMaterial color={palette.primaryArmor} metalness={0.65} roughness={0.35} />
          </mesh>
          <mesh position={[0.05, -0.42, 0.02]}>
            <cylinderGeometry args={[0.058, 0.05, 0.16, 12]} />
            <meshStandardMaterial color={palette.trimColor} metalness={0.85} roughness={0.22} />
          </mesh>
        </group>

        {/* Head, Hair & Circlet */}
        <group ref={headRef} position={[0, 1.59, 0]}>
          {/* Neck */}
          <mesh position={[0, -0.13, 0]}>
            <cylinderGeometry args={[0.055, 0.068, 0.12, 12]} />
            <meshStandardMaterial color={palette.skinColor} roughness={0.6} />
          </mesh>
          {/* Face */}
          <mesh castShadow>
            <sphereGeometry args={[isFemale ? 0.135 : 0.145, 24, 24]} />
            <meshStandardMaterial color={palette.skinColor} roughness={0.55} />
          </mesh>
          {/* Luminous Eyes */}
          {[-0.048, 0.048].map((x, idx) => (
            <mesh key={idx} position={[x, 0.015, isFemale ? 0.122 : 0.132]}>
              <sphereGeometry args={[0.016, 10, 10]} />
              <meshStandardMaterial color={palette.classGlow} emissive={palette.classGlow} emissiveIntensity={1.9} />
            </mesh>
          ))}
          {/* Stylized Hair */}
          <mesh position={[0, 0.05, -0.02]}>
            <sphereGeometry args={[isFemale ? 0.15 : 0.156, 20, 16, 0, Math.PI * 2, 0, Math.PI * 0.65]} />
            <meshStandardMaterial color={palette.hairColor} roughness={0.5} metalness={0.18} />
          </mesh>
          {isFemale ? (
            <>
              {/* Long flowing back hair + astral circlet */}
              <mesh position={[0, -0.14, -0.11]} rotation={[0.18, 0, 0]}>
                <coneGeometry args={[0.13, 0.42, 14]} />
                <meshStandardMaterial color={palette.hairColor} roughness={0.48} />
              </mesh>
              <mesh position={[0, 0.08, 0.02]} rotation={[Math.PI / 2 - 0.15, 0, 0]}>
                <torusGeometry args={[0.146, 0.012, 10, 28]} />
                <meshStandardMaterial color={palette.trimColor} metalness={0.9} roughness={0.18} emissive={palette.trimColor} emissiveIntensity={0.4} />
              </mesh>
            </>
          ) : (
            /* Swept heroic crest hair */
            <mesh position={[0, 0.14, 0.03]} rotation={[-0.35, 0, 0]}>
              <coneGeometry args={[0.095, 0.16, 10]} />
              <meshStandardMaterial color={palette.hairColor} roughness={0.45} />
            </mesh>
          )}
        </group>

        {/* Orbiting Class Sigil Halo */}
        <group ref={sigilRef} position={[0, 1.15, 0]}>
          <mesh position={[0.62, 0.12, -0.1]} rotation={[0.4, 0.5, 0]}>
            <octahedronGeometry args={[0.075, 0]} />
            <meshStandardMaterial
              color={palette.classGlow}
              emissive={palette.classGlow}
              emissiveIntensity={1.6}
              metalness={0.4}
              roughness={0.15}
            />
          </mesh>
          <mesh position={[-0.6, -0.05, 0.12]} rotation={[0.2, -0.6, 0.3]}>
            <octahedronGeometry args={[0.055, 0]} />
            <meshStandardMaterial
              color={palette.trimColor}
              emissive={palette.trimColor}
              emissiveIntensity={1.4}
              metalness={0.6}
              roughness={0.2}
            />
          </mesh>
        </group>
      </group>
    </group>
  );
}
