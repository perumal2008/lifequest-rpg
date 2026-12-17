import React, { useState } from 'react';
import { Bot, RefreshCw, Send, Sparkles } from 'lucide-react';

const SYSTEM_SUGGESTIONS = [
  'Analyse My Character',
  'Generate Daily Quests',
  'Find My Weaknesses',
  'Create Boss Battle',
  'Teach Me a Skill',
  'Review My Project',
  'Analyse Weekly Progress',
  'Recommend Next Quest',
];

export default function AIChatWindow({
  messages = [],
  learningMode = 'GENERAL_GM',
  onChangeMode,
  hintsOnly = true,
  onToggleHints,
  sending = false,
  onSendMessage,
  onRegenerate,
  compact = false,
}) {
  const [input, setInput] = useState('');
  const lastUserMessage = [...messages].reverse().find((m) => m.role === 'USER');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!input.trim() || sending) return;
    onSendMessage?.(input.trim());
    setInput('');
  };

  return (
    <div className="rpg-card ai-holo-panel" style={{ display: 'flex', flexDirection: 'column', minHeight: compact ? 420 : 560 }}>
      {/* Holographic System Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, paddingBottom: 14, borderBottom: '1px solid rgba(166,107,255,0.28)', flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div className="ai-orb">
            <Bot size={22} />
          </div>
          <div>
            <div className="rpg-title" style={{ fontSize: 16, color: 'var(--arcane-400)' }}>
              LIFEQUEST AI — THE SYSTEM
            </div>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
              <span className="badge badge-emerald">SYSTEM ONLINE</span>
              <span className="badge badge-cyan">PLAYER ANALYSIS AVAILABLE</span>
              {!compact && <span className="badge badge-arcane">AI GAME MASTER READY</span>}
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          {onChangeMode && (
            <select className="select" style={{ width: 'auto', padding: '6px 10px', fontSize: 12 }} value={learningMode} onChange={(e) => onChangeMode(e.target.value)}>
              <option value="GENERAL_GM">Game Master</option>
              <option value="ACADEMIC">Academic</option>
              <option value="PROGRAMMING">Programming</option>
              <option value="CYBERSECURITY">Cybersecurity</option>
              <option value="AI_ML">AI/ML & LLMs</option>
              <option value="CAREER">Career</option>
              <option value="PERSONAL_GROWTH">Personal Growth</option>
            </select>
          )}
          {lastUserMessage && onRegenerate && (
            <button type="button" className="btn btn-sm" disabled={sending} onClick={() => onRegenerate(lastUserMessage.content)}>
              <RefreshCw size={13} /> Regenerate
            </button>
          )}
        </div>
      </div>

      {onToggleHints && (
        <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12, color: 'var(--text-secondary)', marginTop: 10 }}>
          <input type="checkbox" checked={hintsOnly} onChange={(e) => onToggleHints(e.target.checked)} />
          Hints-first coaching (withhold full coding answers initially)
        </label>
      )}

      {/* Dialogue Stream */}
      <div style={{ flex: 1, overflowY: 'auto', display: 'grid', gap: 10, padding: '14px 2px', maxHeight: compact ? 250 : 410 }}>
        {messages.length === 0 ? (
          <div style={{ display: 'grid', gap: 12 }}>
            <div style={{ padding: 14, borderRadius: 12, background: 'rgba(10, 14, 26, 0.85)', border: '1px solid rgba(70,165,255,0.35)' }}>
              <div className="badge badge-cyan" style={{ marginBottom: 6 }}>SYSTEM TRANSMISSION</div>
              <div className="mono" style={{ fontSize: 13, color: '#BAE0FF', whiteSpace: 'pre-line' }}>
                {'PLAYER DETECTED.\n\nWELCOME BACK TO LIFEQUEST.\n\nYOUR NEXT QUEST IS WAITING.'}
              </div>
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 7 }}>
              {SYSTEM_SUGGESTIONS.map((s) => (
                <button key={s} type="button" className="btn btn-sm" onClick={() => onSendMessage?.(s)}>
                  <Sparkles size={12} color="var(--purple)" /> {s}
                </button>
              ))}
            </div>
          </div>
        ) : (
          messages.map((m) => (
            <div
              key={m.id}
              style={{
                padding: '11px 14px',
                borderRadius: 12,
                background: m.role === 'USER' ? 'rgba(70, 165, 255, 0.11)' : 'rgba(10, 12, 22, 0.9)',
                border: `1px solid ${m.role === 'USER' ? 'rgba(70,165,255,0.34)' : 'rgba(166,107,255,0.34)'}`,
                marginLeft: m.role === 'USER' ? 24 : 0,
                marginRight: m.role === 'USER' ? 0 : 12,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6, fontSize: 11 }}>
                <span className={`badge ${m.role === 'USER' ? 'badge-cyan' : 'badge-arcane'}`}>
                  {m.role === 'USER' ? 'PLAYER' : 'THE SYSTEM'}
                </span>
                {m.providerUsed && <span className="mono" style={{ color: 'var(--text-muted)' }}>{m.providerUsed}</span>}
              </div>
              <div style={{ whiteSpace: 'pre-wrap', fontSize: 13.5 }}>{m.content}</div>
            </div>
          ))
        )}

        {sending && (
          <div className="alert alert-info" style={{ margin: 0 }}>
            THE SYSTEM is analyzing your verified database records...
          </div>
        )}
      </div>

      {/* Input Bar */}
      <form onSubmit={handleSubmit} style={{ display: 'flex', gap: 8, marginTop: 8 }}>
        <input
          className="input"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Transmit directive or command (START DAY, WEAKNESS, BOSS BATTLE)..."
        />
        <button type="submit" className="btn btn-arcane" disabled={sending} aria-label="Send message">
          <Send size={15} />
        </button>
      </form>
    </div>
  );
}
