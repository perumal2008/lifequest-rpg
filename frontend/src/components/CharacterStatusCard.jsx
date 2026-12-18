import React, { useState } from 'react';
import { Award, Check, Palette, Shield, Sparkles } from 'lucide-react';
import CharacterStage3DWrapper from './3d/CharacterStage3DWrapper';
import CharacterAvatar, { AVATAR_CRESTS } from './CharacterAvatar';
import LevelBadge from './LevelBadge';
import XPProgressBar from './XPProgressBar';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';

export default function CharacterStatusCard({ stats, profileView, achievements = [], onUpdated, compact = false }) {
  const { addToast } = useToast();
  const {
    characterGender,
    setCharacterGender,
    performanceMode,
    setPerformanceMode,
    reducedMotion,
    characterAction,
  } = useGameUi();
  const [showCustomize, setShowCustomize] = useState(false);
  const [selectedAvatar, setSelectedAvatar] = useState(profileView?.profile?.avatarUrl || 'avatar3d:male');
  const [customUrl, setCustomUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const profile = profileView?.profile;
  const unlockedAchievement = achievements.find((a) => a.unlocked);
  const titleBadge = unlockedAchievement ? unlockedAchievement.name : 'Unclaimed Title';

  const saveAvatar = async (val) => {
    setSaving(true);
    try {
      await apiClient.put('/player/profile', { avatarUrl: val });
      if (val === 'avatar3d:female') await setCharacterGender('female', false);
      if (val === 'avatar3d:male') await setCharacterGender('male', false);
      addToast('Character emblem updated in profile.', 'success');
      setShowCustomize(false);
      onUpdated?.();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="mmorpg-lobby-stage">
        <div className="mmorpg-stage-grid">
          <div className="mmorpg-stage-viewport">
            <CharacterStage3DWrapper
              gender={characterGender}
              playerName={stats?.playerName || profile?.playerName || 'Player'}
              playerClass={stats?.primaryClass || profile?.primaryClass}
              level={stats?.level || 1}
              action={characterAction}
              performanceMode={performanceMode}
              reducedMotion={reducedMotion}
              height={compact ? 250 : 320}
            />
            <div className="mmorpg-stage-hint">Drag to rotate · Scroll to zoom</div>
          </div>

          <div style={{ display: 'grid', gap: 12 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10, flexWrap: 'wrap' }}>
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 6 }}>
                  <h2 className="rpg-title" style={{ fontSize: compact ? 20 : 26, color: 'var(--gold-bright)' }}>
                    {stats?.playerName || profile?.playerName || 'Player'}
                  </h2>
                  <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} />
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  <span className="badge badge-arcane">
                    <Shield size={11} /> {stats?.primaryClassDisplay || 'Balanced Specialist'}
                  </span>
                  <span className="badge badge-cyan">
                    Spec: {profile?.careerSpecialization && profile.careerSpecialization !== 'UNKNOWN' ? profile.careerSpecialization : 'UNKNOWN'}
                  </span>
                  <span className="badge badge-gold">
                    <Award size={11} /> {titleBadge}
                  </span>
                </div>
              </div>

              <button className="btn btn-sm" onClick={() => setShowCustomize(true)}>
                <Palette size={14} /> Customize Emblem
              </button>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
              <div className="mmorpg-char-switch" aria-label="3D character selector">
                <button
                  type="button"
                  className={characterGender === 'male' ? 'active' : ''}
                  onClick={() => setCharacterGender('male', true)}
                >
                  Male · Vanguard
                </button>
                <button
                  type="button"
                  className={characterGender === 'female' ? 'active' : ''}
                  onClick={() => setCharacterGender('female', true)}
                >
                  Female · Valkyrie
                </button>
              </div>
              <select
                className="input"
                aria-label="3D rendering quality"
                style={{ width: 'auto', minWidth: 138, padding: '6px 10px', fontSize: 12 }}
                value={performanceMode}
                onChange={(e) => setPerformanceMode(e.target.value)}
              >
                <option value="balanced">3D: Balanced</option>
                <option value="high">3D: High</option>
                <option value="static">2D Crest Mode</option>
              </select>
            </div>

            <div>
              <XPProgressBar
                current={stats?.currentLevelXp || 0}
                max={stats?.xpForNextLevel || 500}
                percentage={stats?.levelProgressPercentage || 0}
                label={`Next Reward: ${stats?.nextLevelReward || 'Mastery Seal'}`}
              />
            </div>

            <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>
              Character model preference syncs via your profile emblem (<code className="mono">avatarUrl</code>) without affecting XP, stats, or rewards.
            </div>
          </div>
        </div>
      </div>

      {showCustomize && (
        <div className="modal-backdrop" onClick={() => setShowCustomize(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>Customize Character Crest</h3>
              <button className="btn btn-sm" onClick={() => setShowCustomize(false)}>Close</button>
            </div>
            <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 0 }}>
              Choose an original RPG crest or link your own portrait URL. Crests represent your RPG archetype without fabricating real-world appearance.
            </p>
            <div className="grid-3" style={{ marginBottom: 14 }}>
              {AVATAR_CRESTS.map((c) => {
                const active = selectedAvatar === c.id;
                return (
                  <button
                    key={c.id}
                    type="button"
                    className={`rpg-card ${active ? 'gold-frame' : ''}`}
                    style={{ padding: 12, textAlign: 'center', display: 'grid', justifyItems: 'center', gap: 6 }}
                    onClick={() => setSelectedAvatar(c.id)}
                  >
                    <CharacterAvatar avatarUrl={c.id} size={46} />
                    <span style={{ fontSize: 11.5, fontWeight: 600 }}>{c.label}</span>
                    {active && <span className="badge badge-gold"><Check size={10} /> Selected</span>}
                  </button>
                );
              })}
            </div>
            <div className="form-field">
              <label>Or Custom Avatar Image URL</label>
              <input
                className="input"
                value={customUrl}
                onChange={(e) => setCustomUrl(e.target.value)}
                placeholder="https://..."
              />
            </div>
            <button
              className="btn btn-primary"
              disabled={saving}
              onClick={() => saveAvatar(customUrl.trim() || selectedAvatar)}
              style={{ width: '100%' }}
            >
              <Sparkles size={14} /> {saving ? 'Saving Crest...' : 'Equip Emblem'}
            </button>
          </div>
        </div>
      )}
    </>
  );
}
