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
    { icon: Swords, title: 'Evidence-Verified Quests', desc: 'Daily, weekly, monthly, and Boss Battle quests. Passive watching never earns XP—real outcomes do.' },
    { icon: Shield, title: '37 Honest RPG Attributes', desc: 'Intelligence, Government Exam Skills (TNPSC, Tamil, Aptitude), Physical (STR–CON), and Personal Dev.' },
    { icon: GitBranch, title: 'Interactive Skill Trees', desc: 'Knowledge, Tamil Nadu, Aptitude, Physical, CS, Cybersecurity, and AI/ML progression paths.' },
    { icon: Bot, title: 'THE SYSTEM · AI Mentor', desc: '6 learning modes, 15 RPG commands, and automatic deterministic fallback if external AI limits hit.' },
    { icon: Award, title: 'Government Career & Academic', desc: 'Tamil Nadu priority Gov Job Tracker, Exam Prep readiness, and Anna University B.E. tracking.' },
    { icon: Smartphone, title: 'Synchronized Web + Android', desc: 'One Spring Boot API and MongoDB database powering both responsive web and Capacitor APK.' },
  ];

  return (
    <div
      style={{
        minHeight: '100vh',
        background:
          'linear-gradient(180deg, rgba(5, 7, 17, 0.72), rgba(5, 7, 17, 0.94)), url("/art/hunter-backdrop.jpg") center/cover no-repeat fixed',
      }}
    >
      <div style={{ maxWidth: 1120, margin: '0 auto', padding: '32px 20px 60px' }}>
        <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 42, flexWrap: 'wrap', gap: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <div className="brand-crest" style={{ borderColor: 'rgba(54, 200, 255, 0.5)', color: '#36C8FF', background: 'rgba(54, 200, 255, 0.14)' }}>
              <Shield size={20} />
            </div>
            <div>
              <span className="rpg-title" style={{ fontSize: 20, color: '#B8E7FF', display: 'block', lineHeight: 1.1 }}>LIFEQUEST RPG</span>
              <span style={{ fontSize: 11, color: '#9BAAC5', letterSpacing: '0.08em', textTransform: 'uppercase' }}>Hunter System · Gov Career & Life OS</span>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 10 }}>
            <Link to="/login" className="btn btn-cyan">Sign In</Link>
            <Link to="/register" className="btn btn-primary">Create Character</Link>
          </div>
        </header>

        <section className="rpg-card blue-frame" style={{ padding: '44px 28px', textAlign: 'center', marginBottom: 28 }}>
          <span className="badge badge-cyan" style={{ marginBottom: 14 }}>[SYSTEM NOTICE] REAL-LIFE PROGRESSION INTERFACE</span>
          <h1 className="rpg-title" style={{ fontSize: 'clamp(28px, 4vw, 44px)', color: '#F3F7FF', marginBottom: 12 }}>
            Your Real Actions Determine Your Level.
          </h1>
          <p style={{ color: '#9BAAC5', maxWidth: 700, margin: '0 auto 24px', fontSize: 15.5 }}>
            Transform academics, TNPSC & central government exam prep, physical fitness, and daily discipline into an evidence-verified 3D Hunter RPG backed by MongoDB.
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
                <div style={{ color: '#36C8FF', marginBottom: 10 }}><Icon size={22} /></div>
                <h3 style={{ fontSize: 16, marginBottom: 6, color: '#F3F7FF' }}>{p.title}</h3>
                <p style={{ fontSize: 13.5, color: '#9BAAC5', margin: 0 }}>{p.desc}</p>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
