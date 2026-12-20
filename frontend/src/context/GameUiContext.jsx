import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiClient } from '../services/apiClient';
import { storage } from '../services/storage';
import { useAuth } from './AuthContext';

const GameUiContext = createContext(null);

export function GameUiProvider({ children }) {
  const { isAuthenticated } = useAuth();
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [aiDockOpen, setAiDockOpen] = useState(false);
  const [rewardPopup, setRewardPopup] = useState(null);
  const [reducedMotion, setReducedMotion] = useState(() =>
    typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches
  );
  const [hapticsEnabled, setHapticsEnabled] = useState(true);
  const [characterGender, setCharacterGenderState] = useState('male');
  const [performanceMode, setPerformanceModeState] = useState('balanced');
  const [characterAction, setCharacterAction] = useState('idle');

  const [hudStats, setHudStats] = useState(null);
  const [hudProfile, setHudProfile] = useState(null);
  const [hudAttributes, setHudAttributes] = useState([]);
  const [hudSkillsProgress, setHudSkillsProgress] = useState(null);
  const [hudAchievements, setHudAchievements] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    document.documentElement.setAttribute('data-reduced-motion', reducedMotion ? 'true' : 'false');
  }, [reducedMotion]);

  useEffect(() => {
    storage.getJson('ui_prefs', null).then((p) => {
      if (p) {
        if (typeof p.reducedMotion === 'boolean') setReducedMotion(p.reducedMotion);
        if (typeof p.hapticsEnabled === 'boolean') setHapticsEnabled(p.hapticsEnabled);
        if (typeof p.sidebarCollapsed === 'boolean') setSidebarCollapsed(p.sidebarCollapsed);
        if (p.characterGender === 'male' || p.characterGender === 'female') {
          setCharacterGenderState(p.characterGender);
        }
        if (p.performanceMode === 'high' || p.performanceMode === 'balanced' || p.performanceMode === 'static') {
          setPerformanceModeState(p.performanceMode);
        }
      }
    });
  }, []);

  const saveUiPrefs = async (patch) => {
    const next = {
      reducedMotion,
      hapticsEnabled,
      sidebarCollapsed,
      characterGender,
      performanceMode,
      ...patch,
    };
    await storage.setJson('ui_prefs', next);
  };

  const triggerHaptic = useCallback((duration = 16) => {
    if (!hapticsEnabled) return;
    try {
      if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
        navigator.vibrate(duration);
      }
    } catch {
      // ignore on unsupported devices
    }
  }, [hapticsEnabled]);

  const refreshGameHud = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const [bootRes, aRes, skRes, achRes, nRes] = await Promise.allSettled([
        apiClient.get('/player/dashboard-bootstrap'),
        apiClient.get('/player/attributes'),
        apiClient.get('/skills/progress'),
        apiClient.get('/achievements'),
        apiClient.get('/notifications'),
      ]);
      const boot = bootRes.status === 'fulfilled' ? bootRes.value.data?.data : null;
      if (!boot && aRes.status !== 'fulfilled' && skRes.status !== 'fulfilled') {
        throw new Error('HUD unavailable');
      }
      const snap = {
        stats: boot?.stats || null,
        profileView: boot?.profileView || null,
        attributes: aRes.status === 'fulfilled' && Array.isArray(aRes.value.data?.data) ? aRes.value.data.data : [],
        skillsProgress: skRes.status === 'fulfilled' ? (skRes.value.data?.data || null) : null,
        achievements: achRes.status === 'fulfilled' && Array.isArray(achRes.value.data?.data) ? achRes.value.data.data : [],
        unreadCount: nRes.status === 'fulfilled' ? (nRes.value.data?.data?.unreadCount || 0) : 0,
      };
      if (snap.stats) setHudStats(snap.stats);
      if (snap.profileView) {
        setHudProfile(snap.profileView);
        const savedAvatar = snap.profileView?.profile?.avatarUrl;
        if (savedAvatar === 'avatar3d:female') {
          setCharacterGenderState('female');
        } else if (savedAvatar === 'avatar3d:male') {
          setCharacterGenderState('male');
        }
      }
      setHudAttributes(snap.attributes);
      setHudSkillsProgress(snap.skillsProgress);
      setHudAchievements(snap.achievements);
      setUnreadCount(snap.unreadCount);
      await storage.setJson('cached_game_hud', snap);
    } catch {
      const cached = await storage.getJson('cached_game_hud', null);
      if (cached) {
        setHudStats(cached.stats);
        setHudProfile(cached.profileView);
        setHudAttributes(cached.attributes || []);
        setHudSkillsProgress(cached.skillsProgress);
        setHudAchievements(cached.achievements || []);
        setUnreadCount(cached.unreadCount || 0);
      }
    }
  }, [isAuthenticated]);

  useEffect(() => {
    refreshGameHud();
  }, [refreshGameHud]);

  const triggerCharacterAction = useCallback((actionName = 'victory') => {
    setCharacterAction(actionName);
    setTimeout(() => setCharacterAction('idle'), 3200);
  }, []);

  const setCharacterGender = useCallback(async (nextGender, persistToProfile = true) => {
    const normalized = nextGender === 'female' ? 'female' : 'male';
    setCharacterGenderState(normalized);
    await saveUiPrefs({ characterGender: normalized });
    if (persistToProfile && isAuthenticated) {
      try {
        await apiClient.put('/player/profile', { avatarUrl: `avatar3d:${normalized}` });
        await refreshGameHud();
      } catch {
        // Offline or validation-guarded; local ui_prefs stays active
      }
    }
  }, [isAuthenticated, refreshGameHud]);

  const showReward = useCallback((reward) => {
    triggerHaptic(28);
    triggerCharacterAction(reward?.levelUp || reward?.leveledUp ? 'levelUp' : 'victory');
    setRewardPopup(reward);
  }, [triggerHaptic, triggerCharacterAction]);

  return (
    <GameUiContext.Provider
      value={{
        sidebarCollapsed,
        setSidebarCollapsed: (v) => {
          setSidebarCollapsed(v);
          saveUiPrefs({ sidebarCollapsed: v });
        },
        aiDockOpen,
        setAiDockOpen,
        rewardPopup,
        setRewardPopup,
        showReward,
        reducedMotion,
        setReducedMotion: (v) => {
          setReducedMotion(v);
          saveUiPrefs({ reducedMotion: v });
        },
        hapticsEnabled,
        setHapticsEnabled: (v) => {
          setHapticsEnabled(v);
          saveUiPrefs({ hapticsEnabled: v });
        },
        triggerHaptic,
        characterGender,
        setCharacterGender,
        performanceMode,
        setPerformanceMode: (v) => {
          setPerformanceModeState(v);
          saveUiPrefs({ performanceMode: v });
        },
        characterAction,
        triggerCharacterAction,
        hudStats,
        setHudStats,
        hudProfile,
        setHudProfile,
        hudAttributes,
        hudSkillsProgress,
        hudAchievements,
        unreadCount,
        refreshGameHud,
      }}
    >
      {children}
    </GameUiContext.Provider>
  );
}

export function useGameUi() {
  return useContext(GameUiContext);
}
