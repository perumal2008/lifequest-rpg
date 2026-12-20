import React, { useEffect, useState } from 'react';
import { ArrowLeft } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import AppShell from '../components/AppShell';
import QuestDetailPanel from '../components/QuestDetailPanel';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { enqueueOfflineAction } from '../services/offlineQueue';

export default function QuestDetailPage() {
  const { id } = useParams();
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();
  const [mission, setMission] = useState(null);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const res = await apiClient.get(`/missions/${id}`);
      setMission(res.data.data);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, [id]);

  const handleAction = async (mId, action) => {
    try {
      await apiClient.post(`/missions/${mId}/${action}`);
      addToast(`Quest ${action}d.`, 'info');
      load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (mId, body) => {
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: mId, ...body });
      await refreshQueueCount();
      addToast('Offline: quest completion queued for backend sync.', 'info');
      return;
    }
    const res = await apiClient.post(`/missions/${mId}/complete`, body);
    const tx = res.data.data?.xpTransaction;
    showReward({
      badge: 'QUEST CLEARED',
      title: res.data.data?.mission?.title || 'Quest Verified',
      subtitle: 'XP awarded on backend after evidence check.',
      xp: tx?.xpAmount || 0,
      achievements: res.data.data?.newlyUnlockedAchievements || [],
    });
    await load();
    refreshGameHud();
  };

  return (
    <AppShell title="Quest Detail">
      <div style={{ marginBottom: 8 }}>
        <Link to="/missions" className="btn btn-sm">
          <ArrowLeft size={14} /> Back to Quest Board
        </Link>
      </div>
      {loading ? (
        <div className="rpg-card">Loading quest dossier...</div>
      ) : mission ? (
        <QuestDetailPanel
          mission={mission}
          onActivate={(mId) => handleAction(mId, 'activate')}
          onPostpone={(mId) => handleAction(mId, 'postpone')}
          onResume={(mId) => handleAction(mId, 'resume')}
          onCancel={(mId) => handleAction(mId, 'cancel')}
          onComplete={handleComplete}
        />
      ) : (
        <div className="rpg-card">Quest not found.</div>
      )}
    </AppShell>
  );
}
