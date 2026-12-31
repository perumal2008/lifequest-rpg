import React from 'react';
import RPGLoadingAnimation from './RPGLoadingAnimation';
import LoadingProgress from './LoadingProgress';
import SkeletonCard from './SkeletonCard';

export default function PageLoading({
  title = 'Synchronizing Realm Data…',
  subtitle = 'Fetching your hunter records from LIFEQUEST servers.',
  cards = 3,
  compact = false,
}) {
  if (compact) {
    return (
      <div style={{ display: 'grid', gap: 14 }} data-testid="page-loading-skeleton">
        {Array.from({ length: cards }).map((_, idx) => (
          <SkeletonCard key={idx} lines={3} />
        ))}
      </div>
    );
  }

  return (
    <div
      style={{
        display: 'grid',
        gap: 16,
        padding: '22px 16px',
        maxWidth: 960,
        margin: '0 auto',
      }}
      data-testid="page-loading-skeleton"
    >
      <div
        className="rpg-skeleton-card"
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 16,
          flexWrap: 'wrap',
        }}
      >
        <RPGLoadingAnimation size="sm" label={title} />
        <div style={{ flex: 1, minWidth: 200 }}>
          <div style={{ fontSize: '0.96rem', fontWeight: 700, color: 'var(--text-primary)', marginBottom: 4 }}>
            {title}
          </div>
          <div style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', marginBottom: 10 }}>{subtitle}</div>
          <LoadingProgress label={title} />
        </div>
      </div>

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))',
          gap: 14,
        }}
      >
        {Array.from({ length: cards }).map((_, idx) => (
          <SkeletonCard key={idx} lines={3} />
        ))}
      </div>
    </div>
  );
}
