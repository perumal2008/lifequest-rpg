import React, { useEffect, useState } from 'react';
import { Bot, Plus, RefreshCw, Send, Trash2 } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const SUGGESTED_PROMPTS = [
  'Analyse my current weaknesses',
  'Generate today’s missions',
  'Teach me a programming concept',
  'Give me a cybersecurity challenge',
  'Review my project',
  'Analyse my weekly performance',
  'Create a learning roadmap',
  'Conduct a mock interview',
  'Recommend my next career skill',
];

const COMMAND_CHIPS = [
  'PROFILE', 'STATS', 'START DAY', 'UPDATE', 'END DAY',
  'MISSIONS', 'SKILLS', 'ACHIEVEMENTS', 'WEEKLY REPORT',
  'MONTHLY REPORT', 'BOSS BATTLE', 'LEVEL UP', 'WEAKNESS',
  'NEXT QUEST', 'RESET VIEW',
];

export default function AiGameMasterPage() {
  const { addToast } = useToast();
  const [conversations, setConversations] = useState([]);
  const [activeConvId, setActiveConvId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [learningMode, setLearningMode] = useState('GENERAL_GM');
  const [hintsOnly, setHintsOnly] = useState(true);
  const [sending, setSending] = useState(false);

  const loadConversations = async () => {
    try {
      const res = await apiClient.get('/ai/conversations');
      const list = res.data.data || [];
      setConversations(list);
      if (list.length > 0 && !activeConvId) {
        selectConversation(list[0].id, list[0].learningMode);
      }
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { loadConversations(); }, []);

  const selectConversation = async (id, mode) => {
    setActiveConvId(id);
    if (mode) setLearningMode(mode);
    try {
      const res = await apiClient.get(`/ai/conversations/${id}/messages`);
      setMessages(res.data.data || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const sendMessage = async (textToSend, regenerate = false) => {
    if (!textToSend?.trim()) return;
    setSending(true);
    try {
      const res = await apiClient.post('/ai/chat', {
        conversationId: activeConvId,
        message: textToSend.trim(),
        learningMode,
        regenerate,
        hintsOnly,
      });
      const conv = res.data.data.conversation;
      setActiveConvId(conv.id);
      setMessages(res.data.data.messages || []);
      if (!regenerate) setInput('');
      const listRes = await apiClient.get('/ai/conversations');
      setConversations(listRes.data.data || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSending(false);
    }
  };

  const clearConversation = async (id) => {
    try {
      await apiClient.delete(`/ai/conversations/${id}`);
      if (activeConvId === id) {
        setActiveConvId(null);
        setMessages([]);
      }
      loadConversations();
      addToast('Conversation cleared.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const lastUserMessage = [...messages].reverse().find((m) => m.role === 'USER');

  return (
    <AppShell title="LIFEQUEST AI — Personal Game Master">
      <div className="grid-2" style={{ gridTemplateColumns: 'minmax(220px, 280px) 1fr' }}>
        {/* Conversation History Sidebar */}
        <div className="rpg-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <button
            className="btn btn-primary"
            onClick={() => {
              setActiveConvId(null);
              setMessages([]);
            }}
          >
            <Plus size={15} /> New Session
          </button>

          <div className="form-field" style={{ marginBottom: 4 }}>
            <label>Learning Mode</label>
            <select className="select" value={learningMode} onChange={(e) => setLearningMode(e.target.value)}>
              <option value="GENERAL_GM">General Game Master</option>
              <option value="ACADEMIC">Academic Mode</option>
              <option value="PROGRAMMING">Programming Mode</option>
              <option value="CYBERSECURITY">Cybersecurity Mode</option>
              <option value="AI_ML">AI/ML & LLMs Mode</option>
              <option value="CAREER">Career Mode</option>
              <option value="PERSONAL_GROWTH">Personal Growth Mode</option>
            </select>
          </div>

          <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12.5, color: 'var(--text-secondary)' }}>
            <input type="checkbox" checked={hintsOnly} onChange={(e) => setHintsOnly(e.target.checked)} />
            Hints-first pedagogy (Programming)
          </label>

          <div style={{ fontSize: 11.5, color: 'var(--text-muted)', textTransform: 'uppercase', marginTop: 8 }}>
            Saved Conversations
          </div>
          <div style={{ display: 'grid', gap: 6, maxHeight: 380, overflowY: 'auto' }}>
            {conversations.map((c) => (
              <div
                key={c.id}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: '8px 10px',
                  borderRadius: 8,
                  background: c.id === activeConvId ? 'rgba(229,184,75,0.14)' : '#0c111b',
                  border: c.id === activeConvId ? '1px solid var(--border-strong)' : '1px solid transparent',
                  cursor: 'pointer',
                }}
                onClick={() => selectConversation(c.id, c.learningMode)}
              >
                <div style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', fontSize: 13 }}>
                  {c.title}
                </div>
                <button
                  className="btn btn-sm"
                  style={{ padding: '2px 6px' }}
                  onClick={(e) => { e.stopPropagation(); clearConversation(c.id); }}
                  aria-label="Delete conversation"
                >
                  <Trash2 size={12} />
                </button>
              </div>
            ))}
          </div>
        </div>

        {/* Chat Area */}
        <div className="rpg-card arcane-frame" style={{ display: 'flex', flexDirection: 'column', minHeight: 540 }}>
          <div className="card-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Bot size={18} color="var(--cyan-400)" />
              <strong className="rpg-title" style={{ color: 'var(--gold-400)' }}>Game Master Console</strong>
            </div>
            {lastUserMessage && (
              <button className="btn btn-sm" disabled={sending} onClick={() => sendMessage(lastUserMessage.content, true)}>
                <RefreshCw size={13} /> Regenerate
              </button>
            )}
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginBottom: 12 }}>
            {COMMAND_CHIPS.map((cmd) => (
              <button key={cmd} className="badge badge-cyan" style={{ cursor: 'pointer' }} onClick={() => sendMessage(cmd)}>
                /{cmd}
              </button>
            ))}
          </div>

          <div style={{ flex: 1, overflowY: 'auto', display: 'grid', gap: 10, padding: '8px 0', maxHeight: 380 }}>
            {messages.length === 0 ? (
              <div style={{ color: 'var(--text-secondary)', fontSize: 13.5 }}>
                <p>Select a prompt or type any question or RPG command. AI uses your actual MongoDB profile and falls back smoothly to the deterministic Rule-Based engine if no external API key is configured.</p>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {SUGGESTED_PROMPTS.map((p) => (
                    <button key={p} className="btn btn-sm" onClick={() => sendMessage(p)}>{p}</button>
                  ))}
                </div>
              </div>
            ) : (
              messages.map((m) => (
                <div
                  key={m.id}
                  style={{
                    padding: 12,
                    borderRadius: 12,
                    background: m.role === 'USER' ? 'rgba(56,189,248,0.1)' : '#0c111b',
                    border: `1px solid ${m.role === 'USER' ? 'rgba(56,189,248,0.3)' : 'var(--border-subtle)'}`,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6, fontSize: 11.5 }}>
                    <span className={`badge ${m.role === 'USER' ? 'badge-cyan' : 'badge-gold'}`}>{m.role}</span>
                    {m.providerUsed && <span className="mono" style={{ color: 'var(--text-muted)' }}>{m.providerUsed}</span>}
                  </div>
                  <div style={{ whiteSpace: 'pre-wrap', fontSize: 13.5 }}>{m.content}</div>
                </div>
              ))
            )}
            {sending && <div className="alert alert-info">Game Master analyzing persisted data...</div>}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage(input);
            }}
            style={{ display: 'flex', gap: 8, marginTop: 12 }}
          >
            <input
              className="input"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask the Game Master or enter a command (e.g. START DAY, WEAKNESS, BOSS BATTLE)..."
            />
            <button type="submit" className="btn btn-primary" disabled={sending}>
              <Send size={15} />
            </button>
          </form>
        </div>
      </div>
    </AppShell>
  );
}
