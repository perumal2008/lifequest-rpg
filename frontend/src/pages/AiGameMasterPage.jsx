import React, { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import AIChatWindow from '../components/AIChatWindow';
import AppShell from '../components/AppShell';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function AiGameMasterPage() {
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();
  const [conversations, setConversations] = useState([]);
  const [activeConvId, setActiveConvId] = useState(null);
  const [messages, setMessages] = useState([]);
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
      const listRes = await apiClient.get('/ai/conversations');
      setConversations(listRes.data.data || []);
      refreshGameHud();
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
      addToast('System log cleared.', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <AppShell title="LIFEQUEST AI — THE SYSTEM">
      <div className="grid-2" style={{ gridTemplateColumns: 'minmax(200px, 250px) 1fr' }}>
        <div className="rpg-card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <button
            className="btn btn-primary"
            onClick={() => { setActiveConvId(null); setMessages([]); }}
          >
            <Plus size={15} /> New Transmission
          </button>

          <div style={{ fontSize: 11, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.07em', marginTop: 4 }}>
            Saved Dialogues ({conversations.length})
          </div>
          <div style={{ display: 'grid', gap: 6, maxHeight: 420, overflowY: 'auto' }}>
            {conversations.map((c) => (
              <div
                key={c.id}
                onClick={() => selectConversation(c.id, c.learningMode)}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: '8px 10px',
                  borderRadius: 9,
                  background: c.id === activeConvId ? 'rgba(166,107,255,0.16)' : '#090B10',
                  border: c.id === activeConvId ? '1px solid var(--border-arcane)' : '1px solid transparent',
                  cursor: 'pointer',
                }}
              >
                <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', fontSize: 12.5 }}>
                  {c.title}
                </span>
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

        <AIChatWindow
          messages={messages}
          learningMode={learningMode}
          onChangeMode={setLearningMode}
          hintsOnly={hintsOnly}
          onToggleHints={setHintsOnly}
          sending={sending}
          onSendMessage={(txt) => sendMessage(txt, false)}
          onRegenerate={(txt) => sendMessage(txt, true)}
        />
      </div>
    </AppShell>
  );
}
