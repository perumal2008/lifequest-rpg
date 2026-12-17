import React, { useEffect, useState } from 'react';
import { Trophy } from 'lucide-react';
import AchievementBadge from '../components/AchievementBadge';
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
  const pct = items.length ? Math.round((unlockedCount / items.length) * 100) : 0;

  return (
    <AppShell title="Trophy Gallery & Achievements">
      <div className="rpg-card gold-frame">
        <div className="card-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Trophy size={22} color="var(--gold)" />
            <div>
              <h2 className="rpg-title" style={{ fontSize: 18, color: 'var(--gold-bright)' }}>
                Hall of Verified Trophies ({unlockedCount} / {items.length})
              </h2>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                Trophies unlock only when real progression milestones are satisfied in MongoDB.
              </div>
            </div>
          </div>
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
        <div className="xp-bar-track">
          <div className="xp-bar-fill" style={{ width: `${pct}%` }} />
        </div>
      </div>

      <div className="grid-3">
        {filtered.map((a) => <AchievementBadge key={a.code} achievement={a} />)}
      </div>
    </AppShell>
  );
}
