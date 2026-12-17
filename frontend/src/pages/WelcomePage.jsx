import React from 'react';
import { Link, Navigate } from 'react-router-dom';
import { Award, Bot, GitBranch, Shield, Smartphone, Swords } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function WelcomePage() {
  const { isAuthenticated, session } = useAuth();
  if (isAuthenticated) {
    return <Navigate to={session?.onboardingCompleted ? '/dashboard' : '/onboarding'} replace />;
  }

  const pillars = [
    { icon: Swords, title: 'Evidence-Verified Missions', desc: 'Daily, weekly, monthly, and Boss Battle quests. Passive watching never earns XP—real outcomes do.' },
    { icon: Shield, title: '18 Honest Attributes', desc: 'Scored 0–100 or UNKNOWN. Scores never auto-inflate; updates require verifiable practical evidence.' },
    { icon: GitBranch, title: '10 Interconnected Skill Trees', desc: 'CS, Programming, Full-Stack, Cybersecurity, AI/ML & LLMs, Finance, Psychology, and more.' },
    { icon: Bot, title: 'AI Game Master + Fallback', desc: '6 learning modes, 15 RPG commands, and automatic deterministic fallback if external AI limits hit.' },
    { icon: Award, title: 'Immutable XP Ledger', desc: 'Backend-validated XP calculations with duplicate completion protection and audit logs.' },
    { icon: Smartphone, title: 'Synchronized Web + Android', desc: 'One Spring Boot API and MongoDB database powering both responsive web and Capacitor APK.' },
  ];

  return (
    <div style={{ maxWidth: 1120, margin: '0 auto', padding: '36px 20px 60px' }}>
      <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 48, flexWrap: 'wrap', gap: 14 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div className="brand-crest"><Shield size={20} /></div>
          <span className="rpg-title" style={{ fontSize: 20, color: 'var(--gold-400)' }}>LIFEQUEST RPG</span>
        </div>
        <div style={{ display: 'flex', gap: 10 }}>
          <Link to="/login" className="btn">Sign In</Link>
          <Link to="/register" className="btn btn-primary">Create Character</Link>
        </div>
      </header>

      <section className="rpg-card gold-frame" style={{ padding: '42px 28px', textAlign: 'center', marginBottom: 28 }}>
        <span className="badge badge-arcane" style={{ marginBottom: 14 }}>Real-World Progression Architecture</span>
        <h1 className="rpg-title" style={{ fontSize: 'clamp(28px, 4vw, 44px)', color: 'var(--text-primary)', marginBottom: 12 }}>
          Your Real Actions Determine Your Level.
        </h1>
        <p style={{ color: 'var(--text-secondary)', maxWidth: 700, margin: '0 auto 24px', fontSize: 16 }}>
          Turn academics, programming, cybersecurity labs, AI projects, fitness, finance, and daily discipline into a verifiable RPG progression engine backed by MongoDB.
        </p>
        <div style={{ display: 'flex', justifyContent: 'center', gap: 12, flexWrap: 'wrap' }}>
          <Link to="/register" className="btn btn-primary">Initialize Your Character</Link>
          <Link to="/login" className="btn btn-cyan">Resume Existing Quest</Link>
        </div>
      </section>

      <div className="grid-3">
        {pillars.map((p) => {
          const Icon = p.icon;
          return (
            <div key={p.title} className="rpg-card">
              <div style={{ color: 'var(--gold-400)', marginBottom: 10 }}><Icon size={22} /></div>
              <h3 style={{ fontSize: 16, marginBottom: 6 }}>{p.title}</h3>
              <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', margin: 0 }}>{p.desc}</p>
            </div>
          );
        })}
      </div>
    </div>
  );
}
