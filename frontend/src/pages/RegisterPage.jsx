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
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 20 }}>
      <div className="rpg-card gold-frame" style={{ maxWidth: 440, width: '100%' }}>
        <div style={{ textAlign: 'center', marginBottom: 20 }}>
          <div className="brand-crest" style={{ margin: '0 auto 12px' }}><Shield size={20} /></div>
          <h1 className="rpg-title" style={{ fontSize: 22, color: 'var(--gold-400)' }}>Forge New Account</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13, margin: '6px 0 0' }}>
            Starts honestly at Level 1 with 0 XP and 18 UNKNOWN attributes.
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
