import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { KeyRound } from 'lucide-react';
import PasswordInput from '../components/PasswordInput';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [step, setStep] = useState(1);
  const [loading, setLoading] = useState(false);
  const [info, setInfo] = useState('');
  const [error, setError] = useState('');

  const requestReset = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    setLoading(true);
    try {
      const res = await apiClient.post('/auth/forgot-password', { email });
      const preview = res.data?.data?.resetTokenPreview;
      const baseMsg = res.data?.data?.message || 'Reset request processed.';
      if (preview) {
        setResetToken(preview);
        setInfo(`${baseMsg} (Dev preview token pre-filled below.)`);
      } else {
        setInfo(`${baseMsg} Note: automated email delivery is not configured on this server; enter a token if issued.`);
      }
      setStep(2);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const submitReset = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await apiClient.post('/auth/reset-password', { resetToken, newPassword });
      navigate('/login', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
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
        <div style={{ textAlign: 'center', marginBottom: 18 }}>
          <div className="brand-crest" style={{ margin: '0 auto 10px', borderColor: 'rgba(139, 92, 255, 0.5)', color: '#B599FF', background: 'rgba(139, 92, 255, 0.14)' }}>
            <KeyRound size={20} />
          </div>
          <span className="badge badge-cyan" style={{ marginBottom: 8 }}>[SYSTEM] ACCESS RECOVERY</span>
          <h1 className="rpg-title" style={{ fontSize: 21, color: '#B8E7FF' }}>Recover Access</h1>
        </div>
        {error && <div className="alert alert-error">{error}</div>}
        {info && <div className="alert alert-info">{info}</div>}

        {step === 1 ? (
          <form onSubmit={requestReset}>
            <div className="form-field">
              <label htmlFor="forgot-email">Registered Email</label>
              <input id="forgot-email" className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Requesting Token...' : 'Request Reset Token'}
            </button>
          </form>
        ) : (
          <form onSubmit={submitReset}>
            <div className="form-field">
              <label htmlFor="reset-token">Reset Token</label>
              <input id="reset-token" className="input mono" value={resetToken} onChange={(e) => setResetToken(e.target.value)} required />
            </div>
            <div className="form-field">
              <label htmlFor="reset-pass">New Password (8+ chars)</label>
              <PasswordInput
                id="reset-pass"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
                minLength={8}
                autoComplete="new-password"
              />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Updating Password...' : 'Reset Password'}
            </button>
          </form>
        )}
        <div style={{ marginTop: 14, textAlign: 'center', fontSize: 13 }}>
          <Link to="/login">Back to Sign In</Link>
        </div>
      </div>
    </div>
  );
}
