import React, { useEffect, useState } from 'react';
import { Award, Backpack, Crown, GitBranch, Shield } from 'lucide-react';
import AppShell from '../components/AppShell';
import CharacterAvatar, { AVATAR_CRESTS } from '../components/CharacterAvatar';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function InventoryPage() {
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();
  const [profile, setProfile] = useState(null);
  const [skills, setSkills] = useState([]);
  const [achievements, setAchievements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const [pRes, sRes, aRes] = await Promise.all([
        apiClient.get('/player/profile'),
        apiClient.get('/skills'),
        apiClient.get('/achievements'),
      ]);
      setProfile(pRes.data.data.profile);
      setSkills((sRes.data.data || []).filter((s) => s.status === 'UNLOCKED'));
      setAchievements((aRes.data.data || []).filter((a) => a.unlocked));
    } catch (err) {
      const msg = extractErrorMessage(err);
      setError(msg);
      addToast(msg, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const equipCrest = async (crestId) => {
    try {
      await apiClient.put('/player/profile', { avatarUrl: crestId });
      addToast('Equipped crest in Character Loadout.', 'success');
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="Inventory & Earned Loadout">
      <div className="alert alert-info">
        Honest Inventory: Only genuinely earned trophies, unlocked skill seals, rank titles, and selectable character crests appear here—never fabricated RPG loot.
      </div>
      {error && (
        <div className="alert alert-danger" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <span>{error}</span>
          <button type="button" className="btn btn-sm" onClick={load}>Retry</button>
        </div>
      )}
      {loading && !profile ? (
        <div className="rpg-card" style={{ height: 140, opacity: 0.6 }} />
      ) : null}

      {/* Equipment-Style Crest Slots */}
      <div className="rpg-card gold-frame">
        <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Shield size={18} /> Crest Loadout Slots (Equipped: {profile?.avatarUrl || 'Default'})
        </h3>
        <div className="grid-3">
          {AVATAR_CRESTS.map((crest) => {
            const equipped = profile?.avatarUrl === crest.id;
            return (
              <div key={crest.id} className={`rpg-card ${equipped ? 'gold-frame' : ''}`} style={{ padding: 14, display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                  <CharacterAvatar avatarUrl={crest.id} size={44} />
                  <div style={{ minWidth: 0 }}>
                    <div style={{ fontWeight: 700, fontSize: 13.5 }}>{crest.label}</div>
                    <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Profile Crest Slot</div>
                  </div>
                </div>
                <button className={`btn btn-sm ${equipped ? 'btn-emerald' : 'btn-cyan'}`} disabled={equipped} onClick={() => equipCrest(crest.id)}>
                  {equipped ? 'Equipped' : 'Equip'}
                </button>
              </div>
            );
          })}
        </div>
      </div>

      <div className="grid-2">
        {/* Unlocked Achievement Relics */}
        <div className="rpg-card arcane-frame">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--arcane-400)', marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Award size={18} /> Earned Trophy Relics ({achievements.length})
          </h3>
          {achievements.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>No achievement relics earned yet.</div>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {achievements.map((a) => (
                <div key={a.code} style={{ padding: 10, borderRadius: 10, background: 'var(--glass-secondary)', border: '1px solid var(--border-subtle)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <div>
                    <strong style={{ fontSize: 13.5 }}>{a.name}</strong>
                    <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>{a.evidence}</div>
                  </div>
                  <span className="badge badge-gold">{a.rarity}</span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Verified Skill Seals & Rank Title */}
        <div className="rpg-card blue-frame">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)', marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Backpack size={18} /> Skill Seals & Rank Titles
          </h3>
          <div className="rpg-card" style={{ padding: 12, marginBottom: 10, background: 'var(--glass-secondary)' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Crown size={16} color="var(--gold)" />
              <strong>Rank Title: {profile?.rank || 'Beginner'} (Level {profile?.level || 1})</strong>
            </div>
            <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>
              Class Seal: {profile?.primaryClass || 'BALANCED_SPECIALIST'}
            </div>
          </div>

          {skills.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>No skill seals unlocked yet.</div>
          ) : (
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 7 }}>
              {skills.map((s) => (
                <span key={s.code} className="badge badge-emerald" style={{ padding: '5px 10px' }}>
                  <GitBranch size={11} /> {s.name}
                </span>
              ))}
            </div>
          )}
        </div>
      </div>
    </AppShell>
  );
}
