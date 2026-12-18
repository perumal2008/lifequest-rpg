import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Shield } from 'lucide-react';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/apiClient';

export default function RegisterPage() {
  const { register, loading } = useAuth();
  const navigate = useNavigate();

  const [playerName, setPlayerName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await register(playerName, email, password);
      navigate('/onboarding', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        padding: 20,
        background:
          'linear-gradient(180deg, rgba(5, 7, 17, 0.72), rgba(5, 7, 17, 0.94)), url("/art/hunter-backdrop.jpg") center/cover no-repeat fixed',
      }}
    >
      <div className="rpg-card arcane-frame" style={{ maxWidth: 440, width: '100%', padding: 26 }}>
        <div style={{ textAlign: 'center', marginBottom: 20 }}>
          <div className="brand-crest" style={{ margin: '0 auto 12px', borderColor: 'rgba(54, 200, 255, 0.5)', color: '#36C8FF', background: 'rgba(54, 200, 255, 0.14)' }}>
            <Shield size={20} />
          </div>
          <span className="badge badge-arcane" style={{ marginBottom: 8 }}>[SYSTEM] AWAKENING</span>
          <h1 className="rpg-title" style={{ fontSize: 22, color: '#B8E7FF' }}>Forge New Account</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13, margin: '6px 0 0' }}>
            Starts honestly at Level 1 with 0 XP and all attributes UNKNOWN.
          </p>
        </div>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-field">
            <label htmlFor="reg-name">Player Name</label>
            <input id="reg-name" className="input" value={playerName} onChange={(e) => setPlayerName(e.target.value)} required minLength={2} placeholder="e.g. Perumal" />
          </div>
          <div className="form-field">
            <label htmlFor="reg-email">Email</label>
            <input id="reg-email" className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required placeholder="you@example.com" />
          </div>
          <div className="form-field">
            <label htmlFor="reg-pass">Password (min 8 characters)</label>
            <PasswordInput
              id="reg-pass"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              minLength={8}
              autoComplete="new-password"
            />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
            {loading ? 'Initializing Character...' : 'Register & Enter Onboarding'}
          </button>
        </form>
        <div style={{ marginTop: 16, textAlign: 'center', fontSize: 13, color: 'var(--text-secondary)' }}>
          Already initialized? <Link to="/login">Sign In</Link>
        </div>
      </div>
    </div>
  );
}
