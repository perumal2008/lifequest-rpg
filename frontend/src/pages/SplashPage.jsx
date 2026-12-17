import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Shield } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { apiClient } from '../services/apiClient';

export default function SplashPage() {
  const navigate = useNavigate();
  const { isAuthenticated, session } = useAuth();
  const [statusText, setStatusText] = useState('Connecting to LIFEQUEST RPG Core...');

  useEffect(() => {
    let active = true;
    const boot = async () => {
      try {
        await apiClient.get('/health');
        if (active) setStatusText('Backend & MongoDB verified.');
      } catch {
        if (active) setStatusText('Starting offline-capable shell...');
      }
      setTimeout(() => {
        if (!active) return;
        if (isAuthenticated) {
          navigate(session?.onboardingCompleted ? '/dashboard' : '/onboarding', { replace: true });
        } else {
          navigate('/', { replace: true });
        }
      }, 900);
    };
    boot();
    return () => { active = false; };
  }, [isAuthenticated, session, navigate]);

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 24, textAlign: 'center' }}>
      <div className="rpg-card gold-frame" style={{ maxWidth: 420, width: '100%', padding: 36 }}>
        <div className="brand-crest" style={{ width: 64, height: 64, margin: '0 auto 18px', borderRadius: 16 }}>
          <Shield size={32} />
        </div>
        <h1 className="rpg-title" style={{ fontSize: 28, color: 'var(--gold-400)', marginBottom: 8 }}>
          LIFEQUEST RPG
        </h1>
        <p style={{ color: 'var(--text-secondary)', fontSize: 14, marginBottom: 20 }}>
          Transform Your Real Life Into a Game. Level Up Through Real Achievements.
        </p>
        <div className="xp-bar-track" style={{ marginBottom: 12 }}>
          <div className="xp-bar-fill" style={{ width: '78%' }} />
        </div>
        <div className="mono" style={{ fontSize: 12, color: 'var(--cyan-400)' }}>{statusText}</div>
      </div>
    </div>
  );
}
