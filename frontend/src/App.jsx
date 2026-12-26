import React, { Suspense, lazy, useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import BackendConnectingPill from './components/BackendConnectingPill';
import GlobalLoadingScreen from './components/loading/GlobalLoadingScreen';
import PageLoading from './components/loading/PageLoading';
import ProtectedRoute from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import { ConnectionProvider } from './context/ConnectionContext';
import { ThemeProvider } from './context/ThemeContext';
import { GameUiProvider } from './context/GameUiContext';
import { OfflineProvider } from './context/OfflineContext';
import { ToastProvider, useToast } from './context/ToastContext';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import HomeDashboardPage from './pages/HomeDashboardPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import WelcomePage from './pages/WelcomePage';
import { initCapacitorShell } from './services/capacitorBridge';

// Route-level code splitting for secondary pages keeps initial JS payload small & fast
const AchievementsPage = lazy(() => import('./pages/AchievementsPage'));
const AiGameMasterPage = lazy(() => import('./pages/AiGameMasterPage'));
const AiLearningModesPage = lazy(() => import('./pages/AiLearningModesPage'));
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage'));
const AttributesPage = lazy(() => import('./pages/AttributesPage'));
const BossBattlesPage = lazy(() => import('./pages/BossBattlesPage'));
const BossRaidsPage = lazy(() => import('./pages/BossRaidsPage'));
const CareerPage = lazy(() => import('./pages/CareerPage'));
const DailyMissionsPage = lazy(() => import('./pages/DailyMissionsPage'));
const DailySchedulePage = lazy(() => import('./pages/DailySchedulePage'));
const InventoryPage = lazy(() => import('./pages/InventoryPage'));
const MainMissionsPage = lazy(() => import('./pages/MainMissionsPage'));
const MissionsPage = lazy(() => import('./pages/MissionsPage'));
const MonthlyMissionsPage = lazy(() => import('./pages/MonthlyMissionsPage'));
const NotificationsPage = lazy(() => import('./pages/NotificationsPage'));
const OnboardingPage = lazy(() => import('./pages/OnboardingPage'));
const PhysicalStatusPage = lazy(() => import('./pages/PhysicalStatusPage'));
const PlayerProfilePage = lazy(() => import('./pages/PlayerProfilePage'));
const PrivacyExportPage = lazy(() => import('./pages/PrivacyExportPage'));
const QuestDetailPage = lazy(() => import('./pages/QuestDetailPage'));
const ReadingQuestsPage = lazy(() => import('./pages/ReadingQuestsPage'));
const SettingsPage = lazy(() => import('./pages/SettingsPage'));
const SkillTreesPage = lazy(() => import('./pages/SkillTreesPage'));
const SplashPage = lazy(() => import('./pages/SplashPage'));
const TnpscExamCentrePage = lazy(() => import('./pages/TnpscExamCentrePage'));
const WeeklyMissionsPage = lazy(() => import('./pages/WeeklyMissionsPage'));
const WorkoutsPage = lazy(() => import('./pages/WorkoutsPage'));

function RouteLoadingFallback() {
  return (
    <div style={{ padding: '24px 16px', maxWidth: 960, margin: '0 auto' }}>
      <PageLoading compact cards={3} />
    </div>
  );
}

function CapacitorBackBridge() {
  const navigate = useNavigate();
  useEffect(() => {
    let cleanup = () => {};
    initCapacitorShell(navigate).then((fn) => {
      if (typeof fn === 'function') cleanup = fn;
    });
    return () => cleanup();
  }, [navigate]);
  return null;
}

function PushForegroundBridge() {
  const { addToast } = useToast();
  useEffect(() => {
    if (typeof navigator === 'undefined' || !('serviceWorker' in navigator)) return undefined;
    const onMessage = (event) => {
      const msg = event?.data;
      if (!msg) return;
      if (msg.type === 'LIFEQUEST_PUSH_FOREGROUND' && msg.payload) {
        addToast(`${msg.payload.title || 'LIFEQUEST'}: ${msg.payload.body || ''}`, 'info');
        window.dispatchEvent(new CustomEvent('lifequest:push-received', { detail: msg.payload }));
      } else if (msg.type === 'LIFEQUEST_PUSH_BACKGROUND' && msg.payload) {
        window.dispatchEvent(new CustomEvent('lifequest:push-received', { detail: msg.payload }));
      }
    };
    navigator.serviceWorker.addEventListener('message', onMessage);
    return () => navigator.serviceWorker.removeEventListener('message', onMessage);
  }, [addToast]);
  return null;
}

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
      <ConnectionProvider>
        <OfflineProvider>
          <GameUiProvider>
            <ToastProvider>
              <BrowserRouter>
                <CapacitorBackBridge />
                <PushForegroundBridge />
                <GlobalLoadingScreen />
                <BackendConnectingPill />
                <Suspense fallback={<RouteLoadingFallback />}>
                <Routes>
                  <Route path="/splash" element={<SplashPage />} />
                  <Route path="/" element={<WelcomePage />} />
                  <Route path="/register" element={<RegisterPage />} />
                  <Route path="/login" element={<LoginPage />} />
                  <Route path="/forgot-password" element={<ForgotPasswordPage />} />

                  <Route path="/onboarding" element={<ProtectedRoute><OnboardingPage /></ProtectedRoute>} />
                  <Route path="/dashboard" element={<ProtectedRoute><HomeDashboardPage /></ProtectedRoute>} />
                  <Route path="/profile" element={<ProtectedRoute><PlayerProfilePage /></ProtectedRoute>} />
                  <Route path="/attributes" element={<ProtectedRoute><AttributesPage /></ProtectedRoute>} />
                  <Route path="/missions" element={<ProtectedRoute><MissionsPage /></ProtectedRoute>} />
                  <Route path="/missions/main" element={<ProtectedRoute><MainMissionsPage /></ProtectedRoute>} />
                  <Route path="/missions/daily" element={<ProtectedRoute><DailyMissionsPage /></ProtectedRoute>} />
                  <Route path="/missions/weekly" element={<ProtectedRoute><WeeklyMissionsPage /></ProtectedRoute>} />
                  <Route path="/missions/monthly" element={<ProtectedRoute><MonthlyMissionsPage /></ProtectedRoute>} />
                  <Route path="/missions/boss" element={<ProtectedRoute><BossBattlesPage /></ProtectedRoute>} />
                  <Route path="/missions/bosses" element={<ProtectedRoute><BossBattlesPage /></ProtectedRoute>} />
                  <Route path="/boss-raids" element={<ProtectedRoute><BossRaidsPage /></ProtectedRoute>} />
                  <Route path="/missions/:id" element={<ProtectedRoute><QuestDetailPage /></ProtectedRoute>} />
                  <Route path="/skills" element={<ProtectedRoute><SkillTreesPage /></ProtectedRoute>} />
                  <Route path="/syllabus" element={<ProtectedRoute><SkillTreesPage /></ProtectedRoute>} />
                  <Route path="/achievements" element={<ProtectedRoute><AchievementsPage /></ProtectedRoute>} />
                  <Route path="/inventory" element={<ProtectedRoute><InventoryPage /></ProtectedRoute>} />
                  <Route path="/workouts" element={<ProtectedRoute><WorkoutsPage /></ProtectedRoute>} />
                  <Route path="/physical" element={<ProtectedRoute><PhysicalStatusPage /></ProtectedRoute>} />
                  <Route path="/training" element={<ProtectedRoute><PhysicalStatusPage /></ProtectedRoute>} />
                  <Route path="/ai" element={<ProtectedRoute><AiGameMasterPage /></ProtectedRoute>} />
                  <Route path="/ai/modes" element={<ProtectedRoute><AiLearningModesPage /></ProtectedRoute>} />
                  <Route path="/analytics" element={<ProtectedRoute><AnalyticsPage /></ProtectedRoute>} />
                  <Route path="/career" element={<ProtectedRoute><CareerPage /></ProtectedRoute>} />
                  <Route path="/schedule" element={<ProtectedRoute><DailySchedulePage /></ProtectedRoute>} />
                  <Route path="/reading-quests" element={<ProtectedRoute><ReadingQuestsPage /></ProtectedRoute>} />
                  <Route path="/tnpsc" element={<ProtectedRoute><TnpscExamCentrePage /></ProtectedRoute>} />
                  <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
                  <Route path="/settings" element={<ProtectedRoute><SettingsPage /></ProtectedRoute>} />
                  <Route path="/privacy" element={<ProtectedRoute><PrivacyExportPage /></ProtectedRoute>} />

                  <Route path="*" element={<Navigate to="/" replace />} />
                </Routes>
              </Suspense>
            </BrowserRouter>
          </ToastProvider>
        </GameUiProvider>
      </OfflineProvider>
      </ConnectionProvider>
    </AuthProvider>
    </ThemeProvider>
  );
}
