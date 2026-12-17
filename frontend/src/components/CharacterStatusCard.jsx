import React, { useState } from 'react';
import { Award, Check, Palette, Shield, Sparkles } from 'lucide-react';
import CharacterAvatar, { AVATAR_CRESTS } from './CharacterAvatar';
import LevelBadge from './LevelBadge';
import XPProgressBar from './XPProgressBar';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { useToast } from '../context/ToastContext';

export default function CharacterStatusCard({ stats, profileView, achievements = [], onUpdated, compact = false }) {
  const { addToast } = useToast();
  const [showCustomize, setShowCustomize] = useState(false);
  const [selectedAvatar, setSelectedAvatar] = useState(profileView?.profile?.avatarUrl || 'crest:vanguard');
  const [customUrl, setCustomUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const profile = profileView?.profile;
  const unlockedAchievement = achievements.find((a) => a.unlocked);
  const titleBadge = unlockedAchievement ? unlockedAchievement.name : 'Unclaimed Title';

  const saveAvatar = async (val) => {
    setSaving(true);
    try {
      await apiClient.put('/player/profile', { avatarUrl: val });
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
      <div
        className="rpg-card gold-frame"
        style={{
          overflow: 'hidden',
          padding: compact ? 16 : 22,
          background: 'linear-gradient(140deg, rgba(25, 22, 46, 0.94) 0%, rgba(12, 16, 26, 0.97) 58%, rgba(30, 22, 12, 0.94) 100%)',
        }}
      >
        {/* Subtle Fantasy Crest SVG Backdrop */}
        <svg
          aria-hidden="true"
          viewBox="0 0 400 180"
          style={{ position: 'absolute', right: -20, top: -10, width: 260, height: 150, opacity: 0.14, pointerEvents: 'none' }}
        >
          <polygon points="200,10 340,70 300,165 100,165 60,70" fill="none" stroke="#E8B84A" strokeWidth="2" />
          <circle cx="200" cy="95" r="54" fill="none" stroke="#A66BFF" strokeWidth="1.5" strokeDasharray="6 4" />
          <path d="M200 26 L220 84 L280 90 L232 126 L246 172 L200 144 L154 172 L168 126 L120 90 L180 84 Z" fill="#E8B84A" />
        </svg>

        <div style={{ position: 'relative', zIndex: 1, display: 'flex', flexWrap: 'wrap', gap: 16, alignItems: 'center', justifyContent: 'space-between' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <CharacterAvatar
              avatarUrl={profile?.avatarUrl}
              playerName={stats?.playerName || profile?.playerName}
              size={compact ? 64 : 78}
              onClick={() => setShowCustomize(true)}
            />
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 4 }}>
                <h2 className="rpg-title" style={{ fontSize: compact ? 20 : 24, color: 'var(--gold-bright)' }}>
                  {stats?.playerName || profile?.playerName || 'Player'}
                </h2>
                <LevelBadge level={stats?.level || 1} rank={stats?.rank || 'Beginner'} />
              </div>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginBottom: 8 }}>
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

              <div style={{ maxWidth: 420 }}>
                <XPProgressBar
                  current={stats?.currentLevelXp || 0}
                  max={stats?.xpForNextLevel || 500}
                  percentage={stats?.levelProgressPercentage || 0}
                  label={`Next Reward: ${stats?.nextLevelReward || 'Mastery Seal'}`}
                />
              </div>
            </div>
          </div>

          <button className="btn btn-sm" onClick={() => setShowCustomize(true)}>
            <Palette size={14} /> Customize Emblem
          </button>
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
