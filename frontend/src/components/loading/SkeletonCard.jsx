import React from 'react';

export default function SkeletonCard({
  lines = 3,
  hasTitle = true,
  height = null,
  className = '',
}) {
  return (
    <div
      className={`rpg-skeleton-card ${className}`.trim()}
      style={height ? { minHeight: height } : undefined}
      aria-hidden="true"
    >
      {hasTitle && <div className="rpg-skeleton rpg-skeleton-line rpg-skeleton-line--title" />}
      {Array.from({ length: lines }).map((_, idx) => {
        const mod =
          idx === lines - 1
            ? 'rpg-skeleton-line--short'
            : idx % 2 === 1
              ? 'rpg-skeleton-line--medium'
              : '';
        return <div key={idx} className={`rpg-skeleton rpg-skeleton-line ${mod}`} />;
      })}
    </div>
  );
}
