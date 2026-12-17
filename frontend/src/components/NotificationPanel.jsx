import React from 'react';
import { Bell, CheckCheck } from 'lucide-react';

export default function NotificationPanel({ items = [], onMarkRead, onMarkAllRead }) {
  return (
    <div className="rpg-card">
      <div className="card-header">
        <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
          <Bell size={17} color="var(--gold)" /> System Alerts ({items.length})
        </h3>
        {onMarkAllRead && items.length > 0 && (
          <button className="btn btn-sm" onClick={onMarkAllRead}>
            <CheckCheck size={14} /> Mark All Read
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div style={{ color: 'var(--text-muted)', fontSize: 13 }}>No system alerts recorded yet.</div>
      ) : (
        <div style={{ display: 'grid', gap: 8 }}>
          {items.map((n) => (
            <div
              key={n.id}
              style={{
                padding: 12,
                borderRadius: 10,
                background: n.read ? '#0A0C12' : 'rgba(232,184,74,0.1)',
                border: `1px solid ${n.read ? 'var(--border-subtle)' : 'var(--border-strong)'}`,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                <strong style={{ fontSize: 13.5 }}>{n.title}</strong>
                <span className="badge badge-cyan">{n.type}</span>
              </div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>{n.message}</div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 6, fontSize: 11, color: 'var(--text-muted)' }}>
                <span>{new Date(n.createdAt).toLocaleString()}</span>
                {!n.read && onMarkRead && (
                  <button className="btn btn-sm" onClick={() => onMarkRead(n.id)}>
                    Mark Read
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
