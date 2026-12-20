import React, { useEffect, useState } from 'react';
import { BarChart3, Calendar, FileText } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function AnalyticsPage() {
  const { addToast } = useToast();
  const [analytics, setAnalytics] = useState(null);
  const [weekly, setWeekly] = useState(null);
  const [monthly, setMonthly] = useState(null);
  const [xpHistory, setXpHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    setError('');
    Promise.all([
      apiClient.get('/reports/analytics'),
      apiClient.get('/reports/weekly'),
      apiClient.get('/reports/monthly'),
      apiClient.get('/xp/history?size=20'),
    ])
      .then(([aRes, wRes, mRes, xRes]) => {
        setAnalytics(aRes.data.data);
        setWeekly(wRes.data.data);
        setMonthly(mRes.data.data);
        setXpHistory(xRes.data.data.content || []);
      })
      .catch((err) => {
        const msg = extractErrorMessage(err);
        setError(msg);
        addToast(msg, 'error');
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const trend = analytics?.xpTrend14Days || [];
  const maxDayXp = Math.max(50, ...trend.map((t) => t.xp || 0));

  return (
    <AppShell title="Analytics & Reports">
      {error && (
        <div className="alert alert-danger" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <span>{error}</span>
          <button type="button" className="btn btn-sm" onClick={load}>Retry</button>
        </div>
      )}
      {loading && !analytics ? (
        <div className="rpg-card" style={{ height: 220, marginBottom: 18, opacity: 0.6 }} />
      ) : null}
      <div className="rpg-card gold-frame" style={{ marginBottom: 18 }}>
        <div className="card-header">
          <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <BarChart3 size={18} color="var(--gold-400)" /> 14-Day Verified XP Trend
          </h3>
          <span className="badge badge-cyan">
            Assessed Attributes: {analytics?.assessedAttributesCount ?? 0}/18
          </span>
        </div>
        <svg viewBox="0 0 700 180" style={{ width: '100%', height: 180, background: '#090d14', borderRadius: 10 }}>
          {trend.map((pt, idx) => {
            const barH = Math.round(((pt.xp || 0) / maxDayXp) * 120);
            const x = 20 + idx * 48;
            return (
              <g key={pt.date}>
                <rect x={x} y={140 - barH} width="30" height={Math.max(2, barH)} rx="4" fill={pt.xp > 0 ? '#e5b84b' : '#1e293b'} />
                <text x={x + 15} y="160" textAnchor="middle" fill="#64748b" fontSize="9">
                  {pt.date.slice(5)}
                </text>
                {pt.xp > 0 && (
                  <text x={x + 15} y={134 - barH} textAnchor="middle" fill="#f8fafc" fontSize="9">
                    {pt.xp}
                  </text>
                )}
              </g>
            );
          })}
        </svg>
      </div>

      <div className="grid-2" style={{ marginBottom: 18 }}>
        {weekly && (
          <div className="rpg-card">
            <div className="card-header">
              <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                <Calendar size={17} color="var(--cyan-400)" /> Weekly Report ({weekly.weekStartDate})
              </h3>
              <span className="badge badge-gold">{weekly.xpEarned} XP</span>
            </div>
            <div style={{ fontSize: 13.5, display: 'grid', gap: 6 }}>
              <div><strong>Performance Rating:</strong> {weekly.performanceRating}</div>
              <div><strong>Missions:</strong> {weekly.missionsCompleted} completed · {weekly.missionsMissed} missed ({weekly.completionRate}%)</div>
              <div><strong>Consistency:</strong> {weekly.consistencyDays} active day(s) · Workouts: {weekly.workoutsCompleted}</div>
              <div><strong>Top Domain:</strong> {weekly.biggestImprovement}</div>
              <div><strong>Weakest Area:</strong> {weekly.weakestArea}</div>
            </div>
          </div>
        )}

        {monthly && (
          <div className="rpg-card">
            <div className="card-header">
              <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
                <FileText size={17} color="var(--arcane-400)" /> Monthly Report ({monthly.monthKey})
              </h3>
              <span className="badge badge-arcane">{monthly.xpEarned} XP</span>
            </div>
            <div style={{ fontSize: 13.5, display: 'grid', gap: 6 }}>
              <div><strong>Skills Unlocked:</strong> {monthly.skillsUnlocked} · <strong>Achievements:</strong> {monthly.achievementsUnlocked}</div>
              <div><strong>Goals:</strong> {monthly.goalsCompleted} completed · {monthly.goalsMissed} missed</div>
              <div>{monthly.careerReadinessSummary}</div>
              <div>{monthly.academicSummary}</div>
              <div>{monthly.fitnessSummary}</div>
            </div>
          </div>
        )}
      </div>

      <div className="rpg-card">
        <h3 style={{ fontSize: 16, marginBottom: 12 }}>Immutable XP Transaction Ledger</h3>
        <div className="table-wrap">
          <table className="rpg-table">
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Category</th>
                <th>XP</th>
                <th>Status</th>
                <th>Evidence</th>
              </tr>
            </thead>
            <tbody>
              {xpHistory.length === 0 ? (
                <tr><td colSpan="5" style={{ color: 'var(--text-muted)' }}>No verified XP transactions yet.</td></tr>
              ) : (
                xpHistory.map((tx) => (
                  <tr key={tx.id}>
                    <td className="mono">{new Date(tx.completionTimestamp).toLocaleString()}</td>
                    <td><span className="badge">{tx.activityCategory}</span></td>
                    <td className="mono" style={{ color: 'var(--gold-400)' }}>+{tx.xpAmount}</td>
                    <td><span className="badge badge-emerald">{tx.verificationStatus}</span></td>
                    <td>{tx.completionEvidence}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </AppShell>
  );
}
