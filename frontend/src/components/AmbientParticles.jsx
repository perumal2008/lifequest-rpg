import React from 'react';

const MOTES = [
  { left: '6%', size: 4, duration: '11s', delay: '0s', desktopOnly: false },
  { left: '14%', size: 3, duration: '14s', delay: '2s', desktopOnly: true },
  { left: '23%', size: 5, duration: '12s', delay: '4s', desktopOnly: false },
  { left: '34%', size: 3, duration: '15s', delay: '1s', desktopOnly: true },
  { left: '45%', size: 4, duration: '10s', delay: '3.5s', desktopOnly: false },
  { left: '56%', size: 3, duration: '13s', delay: '5s', desktopOnly: true },
  { left: '67%', size: 5, duration: '11.5s', delay: '1.8s', desktopOnly: false },
  { left: '78%', size: 4, duration: '14.5s', delay: '3s', desktopOnly: true },
  { left: '88%', size: 3, duration: '12.5s', delay: '0.6s', desktopOnly: false },
  { left: '94%', size: 4, duration: '13.5s', delay: '4.4s', desktopOnly: true },
];

export default function AmbientParticles() {
  return (
    <div className="lq-ambient-layer" aria-hidden="true">
      <div className="lq-ambient-rays" />
      <div className="lq-ambient-wave" />
      {MOTES.map((m, i) => (
        <span
          key={i}
          className={`lq-ambient-mote ${m.desktopOnly ? 'lq-mote-desktop' : ''}`}
          style={{
            left: m.left,
            width: m.size,
            height: m.size,
            animationDuration: m.duration,
            animationDelay: m.delay,
          }}
        />
      ))}
    </div>
  );
}
