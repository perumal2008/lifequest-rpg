import React, { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import { GameUiProvider } from './context/GameUiContext';
import { OfflineProvider } from './context/OfflineContext';
import { ToastProvider } from './context/ToastContext';
import AchievementsPage from './pages/AchievementsPage';
import AiGameMasterPage from './pages/AiGameMasterPage';
import AiLearningModesPage from './pages/AiLearningModesPage';
import AnalyticsPage from './pages/AnalyticsPage';
import AttributesPage from './pages/AttributesPage';
import BossBattlesPage from './pages/BossBattlesPage';
import CareerPage from './pages/CareerPage';
import DailyMissionsPage from './pages/DailyMissionsPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import HomeDashboardPage from './pages/HomeDashboardPage';
import InventoryPage from './pages/InventoryPage';
import LoginPage from './pages/LoginPage';
import MainMissionsPage from './pages/MainMissionsPage';
import MissionsPage from './pages/MissionsPage';
import MonthlyMissionsPage from './pages/MonthlyMissionsPage';
import NotificationsPage from './pages/NotificationsPage';
import OnboardingPage from './pages/OnboardingPage';
import PhysicalStatusPage from './pages/PhysicalStatusPage';
import PlayerProfilePage from './pages/PlayerProfilePage';
import PrivacyExportPage from './pages/PrivacyExportPage';
import QuestDetailPage from './pages/QuestDetailPage';
import ReadingQuestsPage from './pages/ReadingQuestsPage';
import RegisterPage from './pages/RegisterPage';
import SettingsPage from './pages/SettingsPage';
import SkillTreesPage from './pages/SkillTreesPage';
import SplashPage from './pages/SplashPage';
import WeeklyMissionsPage from './pages/WeeklyMissionsPage';
import WelcomePage from './pages/WelcomePage';
import WorkoutsPage from './pages/WorkoutsPage';
import { initCapacitorShell } from './services/capacitorBridge';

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

export default function App() {
  return (
    <AuthProvider>
      <OfflineProvider>
        <GameUiProvider>
          <ToastProvider>
            <BrowserRouter>
              <CapacitorBackBridge />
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
                <Route path="/reading-quests" element={<ProtectedRoute><ReadingQuestsPage /></ProtectedRoute>} />
                <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
                <Route path="/settings" element={<ProtectedRoute><SettingsPage /></ProtectedRoute>} />
                <Route path="/privacy" element={<ProtectedRoute><PrivacyExportPage /></ProtectedRoute>} />

                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </BrowserRouter>
          </ToastProvider>
        </GameUiProvider>
      </OfflineProvider>
    </AuthProvider>
  );
}
