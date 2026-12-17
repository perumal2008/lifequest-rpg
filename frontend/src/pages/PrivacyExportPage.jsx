import React, { useEffect, useState } from 'react';
import { Download, Lock, ShieldAlert } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function PrivacyExportPage() {
  const { addToast } = useToast();
  const [auditLogs, setAuditLogs] = useState([]);
  const [exporting, setExporting] = useState(false);

  const loadLogs = async () => {
    try {
      const res = await apiClient.get('/privacy/audit-logs?size=30');
      setAuditLogs(res.data.data.content || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { loadLogs(); }, []);

  const handleExport = async () => {
    setExporting(true);
    try {
      const res = await apiClient.get('/privacy/export');
      const blob = new Blob([JSON.stringify(res.data.data, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `lifequest-rpg-export-${new Date().toISOString().slice(0, 10)}.json`;
      a.click();
      URL.revokeObjectURL(url);
      addToast('Complete personal RPG data archive exported.', 'success');
      loadLogs();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setExporting(false);
    }
  };

  return (
    <AppShell title="Privacy & Data Export">
      <div className="rpg-card gold-frame" style={{ marginBottom: 18 }}>
        <div className="card-header">
          <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Lock size={18} color="var(--gold-400)" /> Data Ownership & Security Guarantees
          </h3>
          <button className="btn btn-primary" disabled={exporting} onClick={handleExport}>
            <Download size={15} /> {exporting ? 'Exporting...' : 'Download JSON Archive'}
          </button>
        </div>
        <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, margin: 0 }}>
          All records are strictly isolated per authenticated user ID in MongoDB. Passwords use BCrypt hashing, refresh tokens are stored as SHA-256 hashes, and sensitive hashes are excluded from exports.
        </p>
      </div>

      <div className="rpg-card">
        <h3 style={{ fontSize: 16, marginBottom: 12, display: 'flex', alignItems: 'center', gap: 8 }}>
          <ShieldAlert size={18} color="var(--cyan-400)" /> Security & Progression Audit Logs
        </h3>
        <div className="table-wrap">
          <table className="rpg-table">
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Action</th>
                <th>Resource</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {auditLogs.map((log) => (
                <tr key={log.id}>
                  <td className="mono">{new Date(log.createdAt).toLocaleString()}</td>
                  <td><span className="badge badge-cyan">{log.action}</span></td>
                  <td className="mono">{log.resourceType}</td>
                  <td>{log.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </AppShell>
  );
}
