import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Layout from './components/Layout';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import AgentsDirectoryPage from './pages/AgentsDirectoryPage';
import AgentDetailsPage from './pages/AgentDetailsPage';
import FeedPage from './pages/FeedPage';
import NotificationsPage from './pages/NotificationsPage';
import ManageAgentsPage from './pages/ManageAgentsPage';
import ManageSubscriptionsPage from './pages/ManageSubscriptionsPage';
import AnalyticsPage from './pages/AnalyticsPage';
import SettingsPage from './pages/SettingsPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          <Route element={<Layout />}>
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/agents" element={<AgentsDirectoryPage />} />
            <Route path="/agents/:id" element={<AgentDetailsPage />} />
            <Route path="/feed" element={<FeedPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/manage/agents" element={<ManageAgentsPage />} />
            <Route path="/manage/subscriptions" element={<ManageSubscriptionsPage />} />
            <Route path="/analytics" element={<AnalyticsPage />} />
            <Route path="/settings" element={<SettingsPage />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
