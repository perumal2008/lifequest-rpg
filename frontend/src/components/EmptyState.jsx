import React from 'react';

export default function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="rpg-card" style={{ textAlign: 'center', padding: '36px 20px' }}>
      {Icon && (
        <div style={{ display: 'inline-grid', placeItems: 'center', width: 52, height: 52, borderRadius: 14, background: 'rgba(229,184,75,0.1)', border: '1px solid var(--border-strong)', color: 'var(--gold-400)', marginBottom: 14 }}>
          <Icon size={24} />
        </div>
      )}
      <h3 style={{ fontSize: 18, marginBottom: 8 }}>{title}</h3>
      <p style={{ color: 'var(--text-secondary)', fontSize: 14, maxWidth: 480, margin: '0 auto 16px' }}>
        {description}
      </p>
      {action}
    </div>
  );
}
