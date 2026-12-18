import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Shield } from 'lucide-react';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/apiClient';

export default function LoginPage() {
  const { login, loading } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const auth = await login(email, password);
      navigate(auth.onboardingCompleted ? '/dashboard' : '/onboarding', { replace: true });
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
      <div className="rpg-card blue-frame" style={{ maxWidth: 430, width: '100%', padding: 26 }}>
        <div style={{ textAlign: 'center', marginBottom: 20 }}>
          <div className="brand-crest" style={{ margin: '0 auto 12px', borderColor: 'rgba(54, 200, 255, 0.5)', color: '#36C8FF', background: 'rgba(54, 200, 255, 0.14)' }}>
            <Shield size={20} />
          </div>
          <span className="badge badge-cyan" style={{ marginBottom: 8 }}>[SYSTEM] HUNTER GATE</span>
          <h1 className="rpg-title" style={{ fontSize: 22, color: '#B8E7FF' }}>Player Sign In</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13, margin: '6px 0 0' }}>
            Sync across Web & Android with the same progression account.
          </p>
        </div>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-field">
            <label htmlFor="login-email">Email</label>
            <input id="login-email" className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required placeholder="hunter@example.com" />
          </div>
          <div className="form-field">
            <label htmlFor="login-pass">Password</label>
            <PasswordInput
              id="login-pass"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
            />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
            {loading ? 'Authenticating...' : 'Enter LIFEQUEST'}
          </button>
        </form>
        <div style={{ marginTop: 14, display: 'flex', justifyContent: 'space-between', fontSize: 13 }}>
          <Link to="/forgot-password">Forgot Password?</Link>
          <Link to="/register">Create Account</Link>
        </div>
      </div>
    </div>
  );
}
