import React, { useEffect, useMemo, useState } from 'react';
import {
  Archive,
  BookOpen,
  ChevronDown,
  ChevronRight,
  Edit3,
  GitBranch,
  Layers,
  MoreVertical,
  Plus,
  RefreshCw,
  RotateCcw,
  ShieldCheck,
  Sparkles,
  Trash2,
  ZoomIn,
  ZoomOut,
} from 'lucide-react';
import AppShell from '../components/AppShell';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import SkillTreeNode from '../components/SkillTreeNode';
import SkillIntelligencePanel from '../components/SkillIntelligencePanel';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { getSnapshot, isOfflineError, saveSnapshot } from '../services/offlineDb';
import { enqueueOfflineAction } from '../services/offlineQueue';

const EMPTY_CREATE = {
  skillName: '',
  description: '',
  learningGoal: '',
  currentKnowledgeLevel: 'BEGINNER',
  targetProficiencyLevel: 'INTERMEDIATE',
  availableLearningTime: '45 min/day',
  preferredLearningStyle: 'Hands-on practice & projects',
};

const STATUS_STYLE = {
  MASTERED: { fill: '#122938', stroke: 'var(--cyan-accent)', text: 'var(--text-accent-cyan)' },
  COMPLETED: { fill: '#0C2D23', stroke: '#32D69A', text: '#32D69A' },
  IN_PROGRESS: { fill: '#1C2442', stroke: '#9657FF', text: 'var(--text-accent-purple)' },
  AVAILABLE: { fill: '#1C2236', stroke: '#E8B84A', text: '#F7D479' },
  LOCKED: { fill: '#0D111A', stroke: '#3E4B66', text: '#66758F' },
};

export default function SkillTreesPage() {
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();

  const [mode, setMode] = useState('CUSTOM'); // CUSTOM | STANDARD
  const [customTrees, setCustomTrees] = useState([]);
  const [archivedTrees, setArchivedTrees] = useState([]);
  const [treeHistory, setTreeHistory] = useState([]);
  const [selectedTreeId, setSelectedTreeId] = useState(null);
  const [showArchived, setShowArchived] = useState(false);

  // Standard catalog state (preserved)
  const [skills, setSkills] = useState([]);
  const [progress, setProgress] = useState(null);
  const [activeTree, setActiveTree] = useState('COMPUTER_SCIENCE');
  const [selectedSkill, setSelectedSkill] = useState(null);

  // Zoom & Pan Canvas
  const [zoom, setZoom] = useState(1);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const [dragging, setDragging] = useState(false);
  const [dragOrigin, setDragOrigin] = useState({ x: 0, y: 0 });

  // Custom Tree Modals
  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState(EMPTY_CREATE);
  const [previewTree, setPreviewTree] = useState(null);
  const [generating, setGenerating] = useState(false);

  const [selectedCustomNode, setSelectedCustomNode] = useState(null);
  const [nodeEvidence, setNodeEvidence] = useState('');
  const [nodeMastered, setNodeMastered] = useState(false);
  const [questType, setQuestType] = useState('PRACTICE');
  const [editNodeForm, setEditNodeForm] = useState(null);

  const [renameModal, setRenameModal] = useState(null);
  const [branchModal, setBranchModal] = useState(null);
  const [addNodeModal, setAddNodeModal] = useState(null);
  const [regenPreview, setRegenPreview] = useState(null);
  const [deleteConfirm, setDeleteConfirm] = useState(null);
  const [openTreeMenuId, setOpenTreeMenuId] = useState(null);
  const [deleteDefaultSkillConfirm, setDeleteDefaultSkillConfirm] = useState(null);
  const [collapsedBranches, setCollapsedBranches] = useState({});

  // Standard catalog unlock state
  const [checkedMilestones, setCheckedMilestones] = useState([]);
  const [challengeSubmission, setChallengeSubmission] = useState('');
  const [assessmentAnswer, setAssessmentAnswer] = useState('');
  const [completionEvidence, setCompletionEvidence] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isCachedView, setIsCachedView] = useState(false);
  const { isOnline, refreshQueueCount } = useOffline();

  const loadAll = async () => {
    setInitialLoading(true);
    setLoadError('');
    try {
      const [ctRes, sRes, pRes] = await Promise.all([
        apiClient.get('/skill-trees?includeArchived=true'),
        apiClient.get('/skills'),
        apiClient.get('/skills/progress'),
      ]);
      const ctData = ctRes.data?.data || {};
      const activeList = Array.isArray(ctData.trees) ? ctData.trees : [];
      const archivedList = Array.isArray(ctData.archivedTrees) ? ctData.archivedTrees : [];
      const historyList = Array.isArray(ctData.history) ? ctData.history : [];
      const skillsList = sRes.data.data || [];
      const progressData = pRes.data.data;

      setCustomTrees(activeList);
      setArchivedTrees(archivedList);
      setTreeHistory(historyList);
      setSelectedTreeId((prev) => (prev && activeList.some((t) => t.id === prev) ? prev : (activeList[0]?.id || null)));

      setSkills(skillsList);
      setProgress(progressData);
      setIsCachedView(false);
      await saveSnapshot('skill_trees_bundle', {
        trees: activeList,
        archivedTrees: archivedList,
        history: historyList,
        skills: skillsList,
        progress: progressData,
      });
      refreshGameHud();
    } catch (err) {
      const cached = await getSnapshot('skill_trees_bundle');
      if (cached?.data) {
        const d = cached.data;
        const activeList = Array.isArray(d.trees) ? d.trees : [];
        setCustomTrees(activeList);
        setArchivedTrees(Array.isArray(d.archivedTrees) ? d.archivedTrees : []);
        setTreeHistory(Array.isArray(d.history) ? d.history : []);
        setSelectedTreeId((prev) => (prev && activeList.some((t) => t.id === prev) ? prev : (activeList[0]?.id || null)));
        setSkills(d.skills || []);
        setProgress(d.progress || null);
        setIsCachedView(true);
        setLoadError('');
      } else {
        const msg = extractErrorMessage(err);
        setLoadError(msg);
        if (!isOfflineError(err)) addToast(msg, 'error');
      }
    } finally {
      setInitialLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
    const onRetry = () => loadAll();
    const onSyncComplete = () => loadAll();
    window.addEventListener('lifequest:retry-connection', onRetry);
    window.addEventListener('lifequest:sync-complete', onSyncComplete);
    return () => {
      window.removeEventListener('lifequest:retry-connection', onRetry);
      window.removeEventListener('lifequest:sync-complete', onSyncComplete);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const currentCustomTree = useMemo(
    () => customTrees.find((t) => t.id === selectedTreeId) || customTrees[0] || null,
    [customTrees, selectedTreeId]
  );

  // Build graph coordinates for Custom Skill Tree
  const customGraph = useMemo(() => {
    if (!currentCustomTree?.branches) return { positions: {}, edges: [] };
    const positions = {};
    const branches = currentCustomTree.branches || [];
    const colWidth = Math.max(210, 820 / Math.max(1, branches.length));
    branches.forEach((b, bIdx) => {
      const x = colWidth * bIdx + colWidth / 2;
      (b.nodes || []).forEach((n, nIdx) => {
        const y = 66 + nIdx * 86;
        positions[n.nodeId] = { x, y, node: n, branch: b };
      });
    });
    const edges = [];
    Object.values(positions).forEach(({ node }) => {
      (node.prerequisites || []).forEach((pre) => {
        if (positions[pre]) edges.push({ from: positions[pre], to: positions[node.nodeId], node });
      });
    });
    return { positions, edges };
  }, [currentCustomTree]);

  // Standard catalog helpers
  const trees = progress?.trees || [];
  const treeSkills = useMemo(() => skills.filter((s) => s.treeCategory === activeTree), [skills, activeTree]);
  const svgGraph = useMemo(() => {
    const byTier = { 1: [], 2: [], 3: [], 4: [] };
    treeSkills.forEach((s) => {
      const t = Math.min(4, Math.max(1, s.tier || 1));
      byTier[t].push(s);
    });
    const positions = {};
    Object.entries(byTier).forEach(([tierStr, list]) => {
      const tier = Number(tierStr);
      const y = 60 + (tier - 1) * 95;
      const count = list.length || 1;
      list.forEach((node, idx) => {
        const x = ((idx + 1) * 820) / (count + 1);
        positions[node.code] = { x, y, node };
      });
    });
    return positions;
  }, [treeSkills]);

  // --- Custom Tree Actions ---
  const handleGeneratePreview = async (e) => {
    e.preventDefault();
    if (createForm.skillName.trim().length < 2) {
      addToast('Enter a skill name (min 2 chars).', 'warning');
      return;
    }
    setGenerating(true);
    try {
      const res = await apiClient.post('/skill-trees/generate-preview', createForm);
      setPreviewTree(res.data?.data || null);
      addToast('AI Skill Tree preview ready! Inspect branches before saving (0 XP).', 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setGenerating(false);
    }
  };

  const handleSaveTree = async (usePreview) => {
    setSubmitting(true);
    try {
      const payload = usePreview && previewTree
        ? previewTree
        : {
            name: createForm.skillName,
            description: createForm.description,
            learningGoal: createForm.learningGoal,
            currentKnowledgeLevel: createForm.currentKnowledgeLevel,
            targetProficiencyLevel: createForm.targetProficiencyLevel,
            availableLearningTime: createForm.availableLearningTime,
            preferredLearningStyle: createForm.preferredLearningStyle,
            aiGenerated: false,
          };
      const res = await apiClient.post('/skill-trees', payload);
      const created = res.data?.data;
      setCreateOpen(false);
      setCreateForm(EMPTY_CREATE);
      setPreviewTree(null);
      if (created?.id) setSelectedTreeId(created.id);
      setMode('CUSTOM');
      addToast(`Created Skill Tree "${created?.name || payload.name}" (0 XP until nodes are completed).`, 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleImportPredefined = async (category) => {
    setSubmitting(true);
    try {
      const res = await apiClient.post(`/skill-trees/import-predefined/${encodeURIComponent(category)}`);
      const created = res.data?.data;
      if (created?.id) setSelectedTreeId(created.id);
      setMode('CUSTOM');
      addToast(`Imported customizable copy of ${created?.name || category}.`, 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRenameSubmit = async (e) => {
    e.preventDefault();
    if (!renameModal) return;
    setSubmitting(true);
    try {
      await apiClient.put(`/skill-trees/${renameModal.id}`, {
        name: renameModal.name,
        description: renameModal.description,
      });
      setRenameModal(null);
      addToast('Skill tree updated.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleAddBranch = async (e) => {
    e.preventDefault();
    if (!branchModal || !currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${currentCustomTree.id}/branches`, branchModal);
      setBranchModal(null);
      addToast('Branch added.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteBranch = async (branchId) => {
    if (!currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.delete(`/skill-trees/${currentCustomTree.id}/branches/${encodeURIComponent(branchId)}`);
      addToast('Branch deleted.', 'info');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegenerateBranch = async (branchId) => {
    if (!currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${currentCustomTree.id}/branches/${encodeURIComponent(branchId)}/regenerate`, {});
      addToast('Branch regenerated (completed & manual nodes preserved).', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleAddNode = async (e) => {
    e.preventDefault();
    if (!addNodeModal || !currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${currentCustomTree.id}/nodes`, addNodeModal);
      setAddNodeModal(null);
      addToast('Skill node added.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleUpdateNode = async (e) => {
    e.preventDefault();
    if (!editNodeForm || !currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.put(`/skill-trees/${currentCustomTree.id}/nodes/${encodeURIComponent(editNodeForm.nodeId)}`, editNodeForm);
      setEditNodeForm(null);
      setSelectedCustomNode(null);
      addToast('Skill node updated (marked manual so AI regeneration preserves it).', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteNode = async (nodeId) => {
    if (!currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.delete(`/skill-trees/${currentCustomTree.id}/nodes/${encodeURIComponent(nodeId)}`);
      setSelectedCustomNode(null);
      addToast('Skill node removed.', 'info');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleCompleteCustomNode = async (e) => {
    e.preventDefault();
    if (!selectedCustomNode || !currentCustomTree) return;
    setSubmitting(true);
    try {
      const res = await apiClient.post(
        `/skill-trees/${currentCustomTree.id}/nodes/${encodeURIComponent(selectedCustomNode.nodeId)}/complete`,
        { evidence: nodeEvidence, mastered: nodeMastered }
      );
      const tx = res.data?.data?.xpTransaction;
      showReward({
        badge: nodeMastered ? 'SKILL MASTERED' : 'SKILL COMPLETED',
        title: selectedCustomNode.skillName,
        subtitle: `Verified mastery in ${currentCustomTree.name}. Dependent skills unlocked!`,
        xp: tx?.xpAmount || selectedCustomNode.xpReward,
        achievements: res.data?.data?.newlyUnlockedAchievements || [],
      });
      setSelectedCustomNode(null);
      setNodeEvidence('');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleAddToQuests = async (node) => {
    if (!currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.post(
        `/skill-trees/${currentCustomTree.id}/nodes/${encodeURIComponent(node.nodeId)}/add-to-quests`,
        { questType }
      );
      addToast(`Added ${questType} quest for "${node.skillName}" to Quest Board.`, 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegeneratePreview = async () => {
    if (!currentCustomTree) return;
    setGenerating(true);
    try {
      const res = await apiClient.post(`/skill-trees/${currentCustomTree.id}/regenerate`, { apply: false });
      setRegenPreview(res.data?.data || null);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setGenerating(false);
    }
  };

  const handleApplyRegenerate = async () => {
    if (!currentCustomTree) return;
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${currentCustomTree.id}/regenerate`, { apply: true });
      setRegenPreview(null);
      addToast('Tree regenerated while preserving completed & manual nodes.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleArchiveTree = async (treeId) => {
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${treeId}/archive`);
      addToast('Skill tree archived cleanly. Historical XP preserved.', 'info');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRestoreTree = async (treeId) => {
    setSubmitting(true);
    try {
      await apiClient.post(`/skill-trees/${treeId}/restore`);
      addToast('Skill tree restored.', 'success');
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const openDeleteStandardTreeDialog = (tree) => {
    setOpenTreeMenuId(null);
    setDeleteConfirm({
      isStandard: true,
      treeCategory: tree.treeCategory,
      treeName: tree.displayName || tree.treeCategory,
      branchCount: 1,
      nodeCount: tree.total || 0,
      completedCount: tree.unlocked || 0,
    });
  };

  const openDeleteDialog = async (tree) => {
    setOpenTreeMenuId(null);
    try {
      const res = await apiClient.delete(`/skill-trees/${tree.id}?confirmed=false`);
      setDeleteConfirm(res.data?.data || {
        treeId: tree.id,
        treeName: tree.name,
        branchCount: (tree.branches || []).length,
        nodeCount: (tree.branches || []).reduce((s, b) => s + (b.nodes || []).length, 0),
        completedCount: 0,
      });
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteConfirm) return;
    setSubmitting(true);
    try {
      if (deleteConfirm.isStandard) {
        await apiClient.delete(`/skills/trees/${encodeURIComponent(deleteConfirm.treeCategory)}`);
      } else {
        await apiClient.delete(`/skill-trees/${deleteConfirm.treeId}?confirmed=true`);
      }
      addToast(`Deleted "${deleteConfirm.treeName}". Historical XP, achievements & quests preserved.`, 'info');
      setDeleteConfirm(null);
      setSelectedTreeId(null);
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleConfirmDeleteDefaultSkill = async () => {
    if (!deleteDefaultSkillConfirm) return;
    setSubmitting(true);
    try {
      await apiClient.delete(`/skills/${encodeURIComponent(deleteDefaultSkillConfirm.code)}`);
      addToast(`Deleted "${deleteDefaultSkillConfirm.name}". Historical XP preserved.`, 'info');
      setDeleteDefaultSkillConfirm(null);
      if (selectedSkill?.code === deleteDefaultSkillConfirm.code) setSelectedSkill(null);
      await loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const openUnlock = (skill) => {
    setSelectedSkill(skill);
    setCheckedMilestones(skill.learningMilestones || []);
    setChallengeSubmission('');
    setAssessmentAnswer('');
    setCompletionEvidence('');
  };

  const handleUnlock = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    const payload = {
      completedMilestones: checkedMilestones,
      challengeSubmission,
      assessmentAnswer,
      completionEvidence,
    };
    const queueOfflineUnlock = async () => {
      await enqueueOfflineAction({
        type: 'SKILL_UNLOCK',
        skillCode: selectedSkill.code,
        payload,
      });
      setSkills((prev) => prev.map((s) => (s.code === selectedSkill.code ? { ...s, unlocked: true, pendingSync: true } : s)));
      await refreshQueueCount();
      setSelectedSkill(null);
      addToast('Offline: skill unlock queued for sync.', 'info');
    };
    if (!isOnline) {
      await queueOfflineUnlock();
      setSubmitting(false);
      return;
    }
    try {
      const res = await apiClient.post(`/skills/${selectedSkill.code}/unlock`, payload);
      const tx = res.data.data?.xpTransaction;
      showReward({
        badge: 'SKILL NODE UNLOCKED',
        title: selectedSkill.name,
        subtitle: `Verified practical mastery in ${selectedSkill.treeDisplayName}.`,
        xp: tx?.xpAmount || selectedSkill.xpReward,
        achievements: res.data.data?.newlyUnlockedAchievements || [],
      });
      setSelectedSkill(null);
      loadAll();
    } catch (err) {
      if (isOfflineError(err)) {
        await queueOfflineUnlock();
      } else {
        addToast(extractErrorMessage(err), 'error');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppShell title="AI & Custom Skill Trees">
      {isCachedView && (
        <div className="lq-cached-banner" role="status" style={{ marginBottom: 10 }}>
          <span>Cached offline view</span>
          <span>· Skill unlocks made offline will sync automatically</span>
        </div>
      )}
      <div className="rpg-card blue-frame" style={{ marginBottom: 14, display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, alignItems: 'center' }}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button type="button" className={`btn btn-sm ${mode === 'CUSTOM' ? 'btn-cyan' : ''}`} onClick={() => setMode('CUSTOM')}>
            <Sparkles size={14} /> My AI & Custom Trees ({customTrees.length})
          </button>
          <button type="button" className={`btn btn-sm ${mode === 'STANDARD' ? 'btn-arcane' : ''}`} onClick={() => setMode('STANDARD')}>
            <Layers size={14} /> Standard Catalog ({progress?.totalUnlocked || 0}/{progress?.totalSkills || 76})
          </button>
          <button type="button" className="btn btn-sm" onClick={() => setShowArchived((s) => !s)}>
            <Archive size={14} /> Archived ({archivedTrees.length})
          </button>
        </div>

        <button
          type="button"
          className="btn btn-cyan"
          onClick={() => { setCreateForm(EMPTY_CREATE); setPreviewTree(null); setCreateOpen(true); }}
        >
          <Plus size={15} /> + CREATE SKILL TREE
        </button>
      </div>

      {loadError && customTrees.length === 0 && skills.length === 0 && (
        <div style={{ marginBottom: 14 }}>
          <ConnectionError message={loadError} onRetry={loadAll} retrying={initialLoading} />
        </div>
      )}

      {initialLoading && customTrees.length === 0 && skills.length === 0 && (
        <div style={{ marginBottom: 14 }}>
          <PageLoading
            title="Loading Skill Progression Trees…"
            subtitle="Synchronizing custom AI trees, branches, and mastered nodes."
            cards={3}
            compact
          />
        </div>
      )}

      {showArchived && (
        <div className="rpg-card" style={{ marginBottom: 14 }}>
          <h4 className="rpg-title" style={{ margin: '0 0 10px', color: 'var(--text-accent-purple)' }}>Archived Skill Trees</h4>
          {archivedTrees.length === 0 ? (
            <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>No archived trees.</div>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              {archivedTrees.map((at) => (
                <div key={at.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', padding: '8px 10px', borderRadius: 8, background: '#070B14' }}>
                  <div>
                    <strong>{at.name}</strong>
                    <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>{at.branches?.length || 0} branches · Archived</div>
                  </div>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <button type="button" className="btn btn-sm btn-cyan" onClick={() => handleRestoreTree(at.id)}>Restore</button>
                    <button type="button" className="btn btn-sm btn-danger" onClick={() => openDeleteDialog(at)}>Delete</button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {mode === 'CUSTOM' && (
        <>
          {customTrees.length === 0 ? (
            <div className="rpg-card arcane-frame" style={{ textAlign: 'center', padding: 30 }}>
              <Sparkles size={30} color="#24CEFF" />
              <h3 className="rpg-title" style={{ color: 'var(--text-primary)', marginTop: 10 }}>Design Any Skill Tree with AI</h3>
              <p style={{ color: '#9EB8D6', maxWidth: 520, margin: '8px auto 16px', fontSize: 13.5 }}>
                Enter Cybersecurity, Japanese Language, Python Programming, TNPSC Group 4, Video Editing, or any personal goal — AI builds structured branches, prerequisites, practical tasks, and milestones.
              </p>
              <button
                type="button"
                className="btn btn-cyan"
                onClick={() => { setCreateForm(EMPTY_CREATE); setPreviewTree(null); setCreateOpen(true); }}
              >
                <Plus size={15} /> + CREATE SKILL TREE
              </button>
            </div>
          ) : (
            <>
              <div className="grid-3" style={{ gap: 10, marginBottom: 14 }}>
                {customTrees.map((t) => {
                  const total = (t.branches || []).reduce((s, b) => s + (b.nodes || []).length, 0);
                  const done = (t.branches || []).reduce((s, b) => s + (b.nodes || []).filter((n) => n.status === 'COMPLETED' || n.status === 'MASTERED').length, 0);
                  const isSelected = currentCustomTree?.id === t.id;
                  const menuKey = `custom-${t.id}`;
                  return (
                    <div
                      key={t.id}
                      className={`rpg-card skill-tree-card ${isSelected ? 'arcane-frame' : ''}`}
                      onClick={() => { setSelectedTreeId(t.id); setZoom(1); setPan({ x: 0, y: 0 }); setOpenTreeMenuId(null); }}
                    >
                      <button
                        type="button"
                        className="btn btn-sm btn-danger tree-card-delete-btn"
                        aria-label={`Delete Tree ${t.name}`}
                        onClick={(e) => { e.stopPropagation(); openDeleteDialog(t); }}
                      >
                        <Trash2 size={13} /> Delete Tree
                      </button>

                      <div className="tree-card-mobile-menu-wrap" onClick={(e) => e.stopPropagation()}>
                        <button
                          type="button"
                          className="btn btn-sm tree-card-menu-trigger"
                          aria-label={`Manage ${t.name}`}
                          aria-expanded={openTreeMenuId === menuKey}
                          onClick={() => setOpenTreeMenuId((prev) => (prev === menuKey ? null : menuKey))}
                        >
                          <MoreVertical size={15} />
                        </button>
                        {openTreeMenuId === menuKey && (
                          <div className="tree-card-menu-dropdown">
                            <button
                              type="button"
                              className="btn btn-sm btn-danger"
                              style={{ width: '100%', justifyContent: 'flex-start' }}
                              onClick={() => openDeleteDialog(t)}
                            >
                              <Trash2 size={13} /> Delete Tree
                            </button>
                          </div>
                        )}
                      </div>

                      <div
                        role="button"
                        tabIndex={0}
                        style={{ paddingRight: 44 }}
                        onKeyDown={(e) => {
                          if (e.key === 'Enter' || e.key === ' ') {
                            e.preventDefault();
                            setSelectedTreeId(t.id);
                          }
                        }}
                      >
                        <strong style={{ fontSize: 14.5, color: isSelected ? 'var(--cyan-accent)' : 'var(--text-primary)' }}>
                          {t.name}
                        </strong>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>
                          {done}/{total} skills completed · {t.branches?.length || 0} branches
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>

              {currentCustomTree && (
                <>
                  <div className="rpg-card arcane-frame" style={{ overflow: 'hidden', marginBottom: 14 }}>
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
                      <div>
                        <h3 className="rpg-title" style={{ fontSize: 18, color: 'var(--text-primary)', display: 'flex', alignItems: 'center', gap: 8, margin: 0 }}>
                          <GitBranch size={18} color="#24CEFF" /> {currentCustomTree.name}
                          <span className="badge badge-arcane" style={{ fontSize: 10 }}>{currentCustomTree.sourceType}</span>
                        </h3>
                        <div style={{ fontSize: 12.5, color: '#9EB8D6', marginTop: 4 }}>{currentCustomTree.description}</div>
                      </div>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                        <button type="button" className="btn btn-sm" onClick={() => setRenameModal({ id: currentCustomTree.id, name: currentCustomTree.name, description: currentCustomTree.description || '' })}>
                          <Edit3 size={13} /> Rename
                        </button>
                        <button type="button" className="btn btn-sm" onClick={() => setBranchModal({ name: '', description: '' })}>
                          <Plus size={13} /> Branch
                        </button>
                        <button type="button" className="btn btn-sm btn-cyan" onClick={() => setAddNodeModal({ branchId: currentCustomTree.branches?.[0]?.branchId || '', skillName: '', description: '', difficulty: 'BEGINNER', practicalTask: '', completionCriteria: '', xpReward: 25 })}>
                          <Plus size={13} /> Node
                        </button>
                        <button type="button" className="btn btn-sm btn-arcane" disabled={generating} onClick={handleRegeneratePreview}>
                          <RefreshCw size={13} /> {generating ? 'Generating...' : 'Regenerate'}
                        </button>
                        <button type="button" className="btn btn-sm" onClick={() => handleArchiveTree(currentCustomTree.id)}>
                          <Archive size={13} /> Archive
                        </button>
                        <button type="button" className="btn btn-sm btn-danger" onClick={() => openDeleteDialog(currentCustomTree)}>
                          <Trash2 size={13} /> Delete Tree
                        </button>
                      </div>
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8, flexWrap: 'wrap', gap: 8 }}>
                      <span style={{ fontSize: 11.5, color: '#8FB2D8' }}>
                        Drag to pan · Click any node to complete, edit, or add to Quests
                      </span>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button type="button" className="btn btn-sm" onClick={() => setZoom((z) => Math.max(0.6, Math.round((z - 0.15) * 100) / 100))} aria-label="Zoom out"><ZoomOut size={14} /></button>
                        <button type="button" className="btn btn-sm" onClick={() => setZoom((z) => Math.min(1.8, Math.round((z + 0.15) * 100) / 100))} aria-label="Zoom in"><ZoomIn size={14} /></button>
                        <button type="button" className="btn btn-sm" onClick={() => { setZoom(1); setPan({ x: 0, y: 0 }); }} aria-label="Reset view"><RotateCcw size={14} /></button>
                      </div>
                    </div>

                    <div
                      style={{ width: '100%', height: 370, background: '#07090E', borderRadius: 12, overflow: 'hidden', cursor: dragging ? 'grabbing' : 'grab', touchAction: 'none', border: '1px solid rgba(36, 206, 255, 0.25)' }}
                      onPointerDown={(e) => { setDragging(true); setDragOrigin({ x: e.clientX - pan.x, y: e.clientY - pan.y }); }}
                      onPointerMove={(e) => { if (dragging) setPan({ x: e.clientX - dragOrigin.x, y: e.clientY - dragOrigin.y }); }}
                      onPointerUp={() => setDragging(false)}
                      onPointerLeave={() => setDragging(false)}
                    >
                      <svg viewBox="0 0 840 420" style={{ width: '100%', height: '100%' }}>
                        <g transform={`translate(${pan.x}, ${pan.y}) scale(${zoom})`} style={{ transformOrigin: 'center center' }}>
                          {customGraph.edges.map(({ from, to, node }) => {
                            const done = node.status === 'COMPLETED' || node.status === 'MASTERED';
                            const ready = node.status === 'AVAILABLE' || node.status === 'IN_PROGRESS';
                            return (
                              <line
                                key={`${from.node.nodeId}->${node.nodeId}`}
                                x1={from.x} y1={from.y} x2={to.x} y2={to.y}
                                stroke={done ? '#32D69A' : ready ? 'var(--cyan-accent)' : '#2A364F'}
                                strokeWidth={done ? '2.4' : '1.7'}
                                strokeDasharray={done ? '' : '6,4'}
                              />
                            );
                          })}
                          {Object.values(customGraph.positions).map(({ x, y, node }) => {
                            const st = STATUS_STYLE[node.status] || STATUS_STYLE.AVAILABLE;
                            return (
                              <g
                                key={node.nodeId}
                                style={{ cursor: 'pointer', opacity: node.status === 'LOCKED' ? 0.65 : 1 }}
                                onClick={() => { setSelectedCustomNode(node); setNodeEvidence(''); setNodeMastered(false); setEditNodeForm(null); }}
                              >
                                <rect x={x - 86} y={y - 25} width="172" height="50" rx="10" fill={st.fill} stroke={st.stroke} strokeWidth="2" />
                                <text x={x} y={y - 4} textAnchor="middle" fill="#F3F6FC" fontSize="11.2" fontWeight="700">
                                  {node.skillName.length > 22 ? `${node.skillName.slice(0, 21)}…` : node.skillName}
                                </text>
                                <text x={x} y={y + 14} textAnchor="middle" fill={st.text} fontSize="9.2">
                                  {node.status} · +{node.xpReward} XP
                                </text>
                              </g>
                            );
                          })}
                        </g>
                      </svg>
                    </div>
                  </div>

                  <div style={{ display: 'grid', gap: 12 }}>
                    {(currentCustomTree.branches || []).map((br) => {
                      const isCollapsed = Boolean(collapsedBranches[br.branchId]);
                      return (
                        <div key={br.branchId} className="rpg-card">
                          <div className="card-header" style={{ marginBottom: isCollapsed ? 0 : 10, flexWrap: 'wrap', gap: 8 }}>
                            <button
                              type="button"
                              onClick={() => setCollapsedBranches((c) => ({ ...c, [br.branchId]: !isCollapsed }))}
                              style={{ background: 'none', border: 'none', color: 'var(--text-primary)', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 6, padding: 0, fontWeight: 700, fontSize: 15.5 }}
                            >
                              {isCollapsed ? <ChevronRight size={16} /> : <ChevronDown size={16} />}
                              {br.name} ({br.nodes?.length || 0} nodes)
                            </button>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <button type="button" className="btn btn-sm" onClick={() => setAddNodeModal({ branchId: br.branchId, skillName: '', description: '', difficulty: 'BEGINNER', practicalTask: '', completionCriteria: '', xpReward: 25 })}>
                                <Plus size={12} /> Node
                              </button>
                              <button type="button" className="btn btn-sm btn-arcane" onClick={() => handleRegenerateBranch(br.branchId)}>
                                <RefreshCw size={12} /> AI Branch
                              </button>
                              <button type="button" className="btn btn-sm btn-danger" onClick={() => handleDeleteBranch(br.branchId)}>
                                <Trash2 size={12} />
                              </button>
                            </div>
                          </div>
                          {!isCollapsed && (
                            <div className="grid-2" style={{ gap: 10 }}>
                              {(br.nodes || []).map((n) => (
                                <div
                                  key={n.nodeId}
                                  style={{ padding: 12, borderRadius: 10, background: 'rgba(0, 18, 46, 0.72)', border: `1px solid ${(STATUS_STYLE[n.status] || STATUS_STYLE.AVAILABLE).stroke}`, cursor: 'pointer' }}
                                  onClick={() => { setSelectedCustomNode(n); setNodeEvidence(''); setNodeMastered(false); setEditNodeForm(null); }}
                                >
                                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                                    <strong style={{ color: 'var(--text-primary)', fontSize: 14 }}>{n.skillName}</strong>
                                    <span className="badge badge-cyan" style={{ fontSize: 10 }}>{n.status}</span>
                                  </div>
                                  <div style={{ fontSize: 12, color: '#9EB8D6', marginTop: 4 }}>{n.description}</div>
                                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 8, fontSize: 11 }}>
                                    <span className="badge">{n.difficulty}</span>
                                    <span className="badge badge-gold">+{n.xpReward} XP</span>
                                    {n.linkedMissionId && <span className="badge badge-emerald">In Quests</span>}
                                    {n.manualEdited && <span className="badge badge-arcane">Edited</span>}
                                  </div>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </>
          )}

          {treeHistory.length > 0 && (
            <div className="rpg-card" style={{ marginTop: 14 }}>
              <h4 className="rpg-title" style={{ margin: '0 0 8px', color: 'var(--text-accent-cyan)', fontSize: 14 }}>
                Skill Tree History & Preserved Records
              </h4>
              <div style={{ display: 'grid', gap: 6, fontSize: 12 }}>
                {treeHistory.slice(0, 6).map((h) => (
                  <div key={h.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 8, color: '#9EB8D6' }}>
                    <span><strong>{h.treeName}</strong> · {h.eventType} ({h.completedNodeCount}/{h.nodeCount} completed)</span>
                    <span className="mono">{new Date(h.recordedAt).toLocaleDateString()}</span>
                  </div>
                ))}
              </div>
            </div>
          )}
        </>
      )}

      {mode === 'STANDARD' && (
        <>
          <div className="alert alert-info" style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, alignItems: 'center' }}>
            <span>Standard Skill Trees remain intact. You can unlock nodes directly or clone any tree to customize/delete freely.</span>
            <button type="button" className="btn btn-sm btn-cyan" disabled={submitting} onClick={() => handleImportPredefined(activeTree)}>
              <Plus size={13} /> Customize Copy of {activeTree}
            </button>
          </div>

          <div className="grid-3" style={{ gap: 10, marginBottom: 14 }}>
            {trees.map((t) => {
              const isSelected = activeTree === t.treeCategory;
              const menuKey = `std-${t.treeCategory}`;
              return (
                <div
                  key={t.treeCategory}
                  className={`rpg-card skill-tree-card ${isSelected ? 'arcane-frame' : ''}`}
                  onClick={() => { setActiveTree(t.treeCategory); setZoom(1); setPan({ x: 0, y: 0 }); setOpenTreeMenuId(null); }}
                >
                  <button
                    type="button"
                    className="btn btn-sm btn-danger tree-card-delete-btn"
                    aria-label={`Delete Tree ${t.displayName}`}
                    onClick={(e) => { e.stopPropagation(); openDeleteStandardTreeDialog(t); }}
                  >
                    <Trash2 size={13} /> Delete Tree
                  </button>

                  <div className="tree-card-mobile-menu-wrap" onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      className="btn btn-sm tree-card-menu-trigger"
                      aria-label={`Manage ${t.displayName}`}
                      aria-expanded={openTreeMenuId === menuKey}
                      onClick={() => setOpenTreeMenuId((prev) => (prev === menuKey ? null : menuKey))}
                    >
                      <MoreVertical size={15} />
                    </button>
                    {openTreeMenuId === menuKey && (
                      <div className="tree-card-menu-dropdown">
                        <button
                          type="button"
                          className="btn btn-sm btn-danger"
                          style={{ width: '100%', justifyContent: 'flex-start' }}
                          onClick={() => openDeleteStandardTreeDialog(t)}
                        >
                          <Trash2 size={13} /> Delete Tree
                        </button>
                      </div>
                    )}
                  </div>

                  <div
                    role="button"
                    tabIndex={0}
                    style={{ paddingRight: 44 }}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        setActiveTree(t.treeCategory);
                      }
                    }}
                  >
                    <strong style={{ fontSize: 14.5, color: isSelected ? 'var(--cyan-accent)' : 'var(--text-primary)' }}>
                      {t.displayName}
                    </strong>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>
                      {t.unlocked}/{t.total} skills unlocked
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="rpg-card arcane-frame" style={{ overflow: 'hidden', marginBottom: 14 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--arcane-400)', display: 'flex', alignItems: 'center', gap: 8 }}>
                <GitBranch size={17} /> {trees.find((t) => t.treeCategory === activeTree)?.displayName || activeTree} Constellation
              </h3>
              <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                <span className="badge badge-gold">{progress?.totalUnlocked || 0}/{progress?.totalSkills || 76} Unlocked</span>
                <button className="btn btn-sm" onClick={() => setZoom((z) => Math.max(0.65, Math.round((z - 0.15) * 100) / 100))} aria-label="Zoom out"><ZoomOut size={14} /></button>
                <button className="btn btn-sm" onClick={() => setZoom((z) => Math.min(1.6, Math.round((z + 0.15) * 100) / 100))} aria-label="Zoom in"><ZoomIn size={14} /></button>
                <button className="btn btn-sm" onClick={() => { setZoom(1); setPan({ x: 0, y: 0 }); }} aria-label="Reset view"><RotateCcw size={14} /></button>
              </div>
            </div>
            <div
              style={{ width: '100%', height: 360, background: '#07090E', borderRadius: 12, overflow: 'hidden', cursor: dragging ? 'grabbing' : 'grab', touchAction: 'none' }}
              onPointerDown={(e) => { setDragging(true); setDragOrigin({ x: e.clientX - pan.x, y: e.clientY - pan.y }); }}
              onPointerMove={(e) => { if (dragging) setPan({ x: e.clientX - dragOrigin.x, y: e.clientY - dragOrigin.y }); }}
              onPointerUp={() => setDragging(false)}
              onPointerLeave={() => setDragging(false)}
            >
              <svg viewBox="0 0 820 420" style={{ width: '100%', height: '100%' }}>
                <g transform={`translate(${pan.x}, ${pan.y}) scale(${zoom})`} style={{ transformOrigin: 'center center' }}>
                  {treeSkills.map((node) =>
                    (node.prerequisites || []).map((preCode) => {
                      const from = svgGraph[preCode];
                      const to = svgGraph[node.code];
                      if (!from || !to) return null;
                      const lit = node.status === 'UNLOCKED';
                      return <line key={`${preCode}->${node.code}`} x1={from.x} y1={from.y} x2={to.x} y2={to.y} stroke={lit ? '#32D69A' : node.prerequisitesMet ? '#E8B84A' : '#283247'} strokeWidth={lit ? '2.5' : '1.8'} strokeDasharray={lit ? '' : '6,4'} />;
                    })
                  )}
                  {Object.values(svgGraph).map(({ x, y, node }) => {
                    const unlocked = node.status === 'UNLOCKED';
                    const ready = node.prerequisitesMet;
                    return (
                      <g key={node.code} style={{ cursor: 'pointer', opacity: unlocked || ready ? 1 : 0.62 }} onClick={() => openUnlock(node)}>
                        <rect x={x - 84} y={y - 24} width="168" height="48" rx="11" fill={unlocked ? '#0C2D23' : ready ? '#1C2236' : '#0D111A'} stroke={unlocked ? '#32D69A' : ready ? '#E8B84A' : '#3E4B66'} strokeWidth={unlocked ? '2.4' : '1.8'} />
                        <text x={x} y={y - 3} textAnchor="middle" fill="#F3F6FC" fontSize="11.5" fontWeight="700">{node.name.length > 21 ? `${node.name.slice(0, 20)}…` : node.name}</text>
                        <text x={x} y={y + 14} textAnchor="middle" fill={unlocked ? '#32D69A' : ready ? '#F7D479' : '#66758F'} fontSize="9.5">{unlocked ? 'UNLOCKED' : ready ? `READY · +${node.xpReward} XP` : `PREREQS: ${node.prerequisites?.length || 0}`}</text>
                      </g>
                    );
                  })}
                </g>
              </svg>
            </div>
          </div>

          <div className="grid-2">
            {treeSkills.map((skill) => (
              <SkillTreeNode
                key={skill.code}
                skill={skill}
                onSelect={openUnlock}
                onDelete={(sk) => setDeleteDefaultSkillConfirm(sk)}
              />
            ))}
          </div>
        </>
      )}

      {createOpen && (
        <div className="modal-backdrop" onClick={() => setCreateOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 680 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--cyan-accent)', margin: 0 }}>Create Custom or AI Skill Tree</h3>
              <button type="button" className="btn btn-sm" onClick={() => setCreateOpen(false)}>Close</button>
            </div>
            <form onSubmit={handleGeneratePreview} style={{ display: 'grid', gap: 10 }}>
              <input className="input" required placeholder="Main skill name (e.g. Cybersecurity, Japanese Language, Python, TNPSC Group 4)" value={createForm.skillName} onChange={(e) => setCreateForm({ ...createForm, skillName: e.target.value })} />
              <input className="input" placeholder="Short description (optional)" value={createForm.description} onChange={(e) => setCreateForm({ ...createForm, description: e.target.value })} />
              <input className="input" placeholder="Learning goal (e.g. Build web pentesting fundamentals)" value={createForm.learningGoal} onChange={(e) => setCreateForm({ ...createForm, learningGoal: e.target.value })} />
              <div className="grid-3" style={{ gap: 8 }}>
                <select className="select" value={createForm.currentKnowledgeLevel} onChange={(e) => setCreateForm({ ...createForm, currentKnowledgeLevel: e.target.value })}>
                  <option value="BEGINNER">Current: Beginner</option>
                  <option value="INTERMEDIATE">Current: Intermediate</option>
                  <option value="ADVANCED">Current: Advanced</option>
                </select>
                <select className="select" value={createForm.targetProficiencyLevel} onChange={(e) => setCreateForm({ ...createForm, targetProficiencyLevel: e.target.value })}>
                  <option value="INTERMEDIATE">Target: Intermediate</option>
                  <option value="ADVANCED">Target: Advanced</option>
                  <option value="MASTERY">Target: Mastery</option>
                </select>
                <input className="input" placeholder="Available time (e.g. 45 min/day)" value={createForm.availableLearningTime} onChange={(e) => setCreateForm({ ...createForm, availableLearningTime: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <button type="submit" className="btn btn-arcane" disabled={generating}>
                  <Sparkles size={14} /> {generating ? 'Generating AI Preview...' : 'Generate AI Tree Preview'}
                </button>
                <button type="button" className="btn" disabled={submitting} onClick={() => handleSaveTree(false)}>
                  Create Manual Blank Tree
                </button>
              </div>
            </form>

            {previewTree && (
              <div style={{ marginTop: 14, padding: 12, borderRadius: 10, background: '#061124', border: '1px solid rgba(36, 206, 255, 0.45)' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                  <strong style={{ color: 'var(--text-accent-cyan)' }}>AI Preview ({previewTree.branches?.length || 0} branches · provider: {previewTree.providerUsed})</strong>
                  <button type="button" className="btn btn-sm btn-cyan" disabled={submitting} onClick={() => handleSaveTree(true)}>
                    Save This Skill Tree (0 XP)
                  </button>
                </div>
                <div style={{ display: 'grid', gap: 8, maxHeight: 240, overflowY: 'auto' }}>
                  {(previewTree.branches || []).map((b) => (
                    <div key={b.branchId} style={{ fontSize: 12 }}>
                      <strong style={{ color: '#FFD36A' }}>{b.name}</strong>
                      <div style={{ color: 'var(--text-secondary)' }}>
                        {(b.nodes || []).map((n) => `${n.skillName} [${n.difficulty}]`).join(' → ')}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {selectedCustomNode && !editNodeForm && (
        <SkillIntelligencePanel
          sourceType="CUSTOM"
          treeId={selectedTreeId}
          refId={selectedCustomNode.nodeId}
          onClose={() => setSelectedCustomNode(null)}
          onProgressUpdated={loadAll}
          onNavigateSkill={(prereq) => {
            if (prereq.sourceType === 'CUSTOM') {
              const tree = customTrees.find((t) => t.id === (prereq.treeId || selectedTreeId));
              const found = tree?.branches?.flatMap((b) => b.nodes || []).find((n) => n.nodeId === prereq.codeOrNodeId);
              if (found) setSelectedCustomNode(found);
            }
          }}
          customActions={{
            linkedMissionId: selectedCustomNode.linkedMissionId,
            onAddToQuests: () => handleAddToQuests(selectedCustomNode),
            onEdit: () => setEditNodeForm({ ...selectedCustomNode }),
            onDelete: () => handleDeleteNode(selectedCustomNode.nodeId),
          }}
        />
      )}

      {selectedCustomNode && editNodeForm && (
        <div className="modal-backdrop" onClick={() => setSelectedCustomNode(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 560 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--cyan-accent)', margin: 0 }}>{selectedCustomNode.skillName}</h3>
              <button type="button" className="btn btn-sm" onClick={() => setSelectedCustomNode(null)}>Close</button>
            </div>
            <form onSubmit={handleUpdateNode} style={{ display: 'grid', gap: 8 }}>
                <input className="input" required value={editNodeForm.skillName} onChange={(e) => setEditNodeForm({ ...editNodeForm, skillName: e.target.value })} placeholder="Skill name" />
                <textarea className="textarea" value={editNodeForm.description || ''} onChange={(e) => setEditNodeForm({ ...editNodeForm, description: e.target.value })} placeholder="Description" />
                <select className="select" value={editNodeForm.difficulty || 'BEGINNER'} onChange={(e) => setEditNodeForm({ ...editNodeForm, difficulty: e.target.value })}>
                  <option value="BEGINNER">BEGINNER</option>
                  <option value="INTERMEDIATE">INTERMEDIATE</option>
                  <option value="ADVANCED">ADVANCED</option>
                  <option value="EXPERT">EXPERT</option>
                </select>
                <input className="input" value={editNodeForm.practicalTask || ''} onChange={(e) => setEditNodeForm({ ...editNodeForm, practicalTask: e.target.value })} placeholder="Practical task" />
                <input className="input" value={editNodeForm.completionCriteria || ''} onChange={(e) => setEditNodeForm({ ...editNodeForm, completionCriteria: e.target.value })} placeholder="Completion criteria" />
                <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                  <button type="button" className="btn" onClick={() => setEditNodeForm(null)}>Cancel</button>
                  <button type="submit" className="btn btn-cyan" disabled={submitting}>Save Node</button>
                </div>
              </form>
          </div>
        </div>
      )}

      {renameModal && (
        <div className="modal-backdrop" onClick={() => setRenameModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 440 }}>
            <h3 className="rpg-title" style={{ color: 'var(--cyan-accent)', marginTop: 0 }}>Rename & Edit Tree</h3>
            <form onSubmit={handleRenameSubmit} style={{ display: 'grid', gap: 8 }}>
              <input className="input" required value={renameModal.name} onChange={(e) => setRenameModal({ ...renameModal, name: e.target.value })} />
              <textarea className="textarea" value={renameModal.description} onChange={(e) => setRenameModal({ ...renameModal, description: e.target.value })} />
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setRenameModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-cyan" disabled={submitting}>Save</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {branchModal && (
        <div className="modal-backdrop" onClick={() => setBranchModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 440 }}>
            <h3 className="rpg-title" style={{ color: 'var(--cyan-accent)', marginTop: 0 }}>Add Learning Branch</h3>
            <form onSubmit={handleAddBranch} style={{ display: 'grid', gap: 8 }}>
              <input className="input" required placeholder="Branch name" value={branchModal.name} onChange={(e) => setBranchModal({ ...branchModal, name: e.target.value })} />
              <input className="input" placeholder="Description" value={branchModal.description} onChange={(e) => setBranchModal({ ...branchModal, description: e.target.value })} />
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setBranchModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-cyan" disabled={submitting}>Add Branch</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {addNodeModal && (
        <div className="modal-backdrop" onClick={() => setAddNodeModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 460 }}>
            <h3 className="rpg-title" style={{ color: 'var(--cyan-accent)', marginTop: 0 }}>Add Skill Node</h3>
            <form onSubmit={handleAddNode} style={{ display: 'grid', gap: 8 }}>
              <input className="input" required placeholder="Skill node name" value={addNodeModal.skillName} onChange={(e) => setAddNodeModal({ ...addNodeModal, skillName: e.target.value })} />
              <textarea className="textarea" placeholder="Description" value={addNodeModal.description} onChange={(e) => setAddNodeModal({ ...addNodeModal, description: e.target.value })} />
              <select className="select" value={addNodeModal.difficulty} onChange={(e) => setAddNodeModal({ ...addNodeModal, difficulty: e.target.value })}>
                <option value="BEGINNER">BEGINNER</option>
                <option value="INTERMEDIATE">INTERMEDIATE</option>
                <option value="ADVANCED">ADVANCED</option>
              </select>
              <input className="input" placeholder="Practical task" value={addNodeModal.practicalTask} onChange={(e) => setAddNodeModal({ ...addNodeModal, practicalTask: e.target.value })} />
              <input className="input" placeholder="Completion criteria" value={addNodeModal.completionCriteria} onChange={(e) => setAddNodeModal({ ...addNodeModal, completionCriteria: e.target.value })} />
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setAddNodeModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-cyan" disabled={submitting}>Add Node</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {regenPreview && (
        <div className="modal-backdrop" onClick={() => setRegenPreview(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 520 }}>
            <h3 className="rpg-title" style={{ color: 'var(--text-accent-purple)', marginTop: 0 }}>Approve Tree Regeneration</h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              <strong>Preserved Completed/Manual Nodes ({regenPreview.preservedCount || 0}):</strong>{' '}
              {(regenPreview.preservedNodes || []).length ? regenPreview.preservedNodes.join(', ') : 'None yet'}
            </p>
            <p style={{ fontSize: 13, color: 'var(--text-accent-cyan)' }}>
              <strong>New / Updated Nodes ({regenPreview.addedNodes?.length || 0}):</strong>{' '}
              {(regenPreview.addedNodes || []).slice(0, 8).join(', ')}
            </p>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <button type="button" className="btn" onClick={() => setRegenPreview(null)}>Cancel</button>
              <button type="button" className="btn btn-cyan" disabled={submitting} onClick={handleApplyRegenerate}>Approve & Apply</button>
            </div>
          </div>
        </div>
      )}

      {deleteConfirm && (
        <div className="modal-backdrop" onClick={() => setDeleteConfirm(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 460 }}>
            <h3 className="rpg-title" style={{ color: 'var(--red)', marginTop: 0 }}>Confirm Permanent Deletion</h3>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', display: 'grid', gap: 6, marginBottom: 12 }}>
              <div><strong>Skill Tree:</strong> {deleteConfirm.treeName}</div>
              <div><strong>Number of Skills:</strong> {deleteConfirm.nodeCount} skills</div>
              {!deleteConfirm.isStandard && (
                <div><strong>Branches:</strong> {deleteConfirm.branchCount} · <strong>Completed:</strong> {deleteConfirm.completedCount}</div>
              )}
              <div className="alert alert-info" style={{ margin: '6px 0 0' }}>
                Unrelated trees, historical XP transactions, achievements, and completed quests are <strong>100% preserved</strong>.
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <button type="button" className="btn" onClick={() => setDeleteConfirm(null)}>Cancel</button>
              <button type="button" className="btn btn-danger" disabled={submitting} onClick={handleConfirmDelete}>
                Permanently Delete Tree
              </button>
            </div>
          </div>
        </div>
      )}

      {deleteDefaultSkillConfirm && (
        <div className="modal-backdrop" onClick={() => setDeleteDefaultSkillConfirm(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 440 }}>
            <h3 className="rpg-title" style={{ color: 'var(--red)', marginTop: 0 }}>Confirm Skill Deletion</h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              Delete <strong>{deleteDefaultSkillConfirm.name}</strong> from your skill tree? Historical XP records remain intact and dependent prerequisites will be updated safely.
            </p>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <button type="button" className="btn" onClick={() => setDeleteDefaultSkillConfirm(null)}>Cancel</button>
              <button type="button" className="btn btn-danger" disabled={submitting} onClick={handleConfirmDeleteDefaultSkill}>
                Delete Skill
              </button>
            </div>
          </div>
        </div>
      )}

      {selectedSkill && (
        <SkillIntelligencePanel
          sourceType="STANDARD"
          treeId={null}
          refId={selectedSkill.code}
          onClose={() => setSelectedSkill(null)}
          onProgressUpdated={loadAll}
          onNavigateSkill={(prereq) => {
            if (prereq.sourceType === 'STANDARD') {
              const found = skills.find((s) => s.code === prereq.codeOrNodeId);
              setSelectedSkill(found || { code: prereq.codeOrNodeId, name: prereq.name });
            }
          }}
          standardActions={{
            onDelete: () => setDeleteDefaultSkillConfirm(selectedSkill),
          }}
        />
      )}
    </AppShell>
  );
}
