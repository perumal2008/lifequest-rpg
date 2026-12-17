import React, { useEffect, useState } from 'react';
import { Award, Lock } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function AchievementsPage() {
  const { addToast } = useToast();
  const [items, setItems] = useState([]);
  const [category, setCategory] = useState('');

  useEffect(() => {
    apiClient.get('/achievements')
      .then((res) => setItems(res.data.data || []))
      .catch((err) => addToast(extractErrorMessage(err), 'error'));
  }, []);

  const filtered = category ? items.filter((i) => i.category === category) : items;
  const unlockedCount = items.filter((i) => i.unlocked).length;

  const rarityClass = (r) => ({
    LEGENDARY: 'badge-gold',
    EPIC: 'badge-arcane',
    RARE: 'badge-cyan',
    UNCOMMON: 'badge-emerald',
  }[r] || 'badge');

  return (
    <AppShell title="Achievements">
      <div className="card-header" style={{ marginBottom: 16 }}>
        <div className="badge badge-gold">Unlocked {unlockedCount} / {items.length}</div>
        <select className="select" style={{ width: 'auto' }} value={category} onChange={(e) => setCategory(e.target.value)}>
          <option value="">All 10 Categories</option>
          <option value="ACADEMIC">Academic</option>
          <option value="PROGRAMMING">Programming</option>
          <option value="PROJECT">Project</option>
          <option value="CYBERSECURITY">Cybersecurity</option>
          <option value="AI_ML">AI/ML</option>
          <option value="CAREER">Career</option>
          <option value="COMMUNICATION">Communication</option>
          <option value="FITNESS">Fitness</option>
          <option value="CONSISTENCY">Consistency</option>
          <option value="PERSONAL_DEVELOPMENT">Personal Development</option>
        </select>
      </div>

      <div className="grid-3">
        {filtered.map((a) => (
          <div key={a.code} className={`rpg-card ${a.unlocked ? 'gold-frame' : ''}`} style={{ opacity: a.unlocked ? 1 : 0.72 }}>
            <div className="card-header">
              <span className={`badge ${rarityClass(a.rarity)}`}>{a.rarity}</span>
              <span className="badge">{a.category}</span>
            </div>
            <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8, marginBottom: 6 }}>
              {a.unlocked ? <Award size={18} color="var(--gold-400)" /> : <Lock size={16} color="var(--text-muted)" />}
              {a.name}
            </h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '0 0 10px' }}>{a.description}</p>
            <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
              <div><strong>Condition:</strong> {a.unlockCondition}</div>
              {a.unlocked ? (
                <div style={{ color: 'var(--emerald-400)', marginTop: 4 }}>
                  <strong>Verified:</strong> {a.evidence} · {new Date(a.unlockedAt).toLocaleDateString()}
                </div>
              ) : (
                <div style={{ marginTop: 4 }}>Locked — satisfy real condition to unlock</div>
              )}
            </div>
          </div>
        ))}
      </div>
    </AppShell>
  );
}
