import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck, Sparkles, Brain, Check } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge, ScoreBadge } from '../components/Badge';

export default function NotificationsPage() {
  const { isAuthenticated } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [agents, setAgents] = useState([]);
  const [selectedAgentId, setSelectedAgentId] = useState('');
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [actionResult, setActionResult] = useState(null);
  const [error, setError] = useState('');

  const loadNotifications = async () => {
    if (!isAuthenticated) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ page: '0', size: '30' });
      if (selectedAgentId) params.set('agentId', selectedAgentId);
      const url = unreadOnly ? `/notifications/unread?${params}` : `/notifications?${params}`;
      const [nRes, aRes] = await Promise.all([api.get(url), api.get('/agents?page=0&size=50')]);
      setNotifications(nRes.data.content || []);
      setAgents(aRes.data.content || []);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadNotifications();
  }, [isAuthenticated, selectedAgentId, unreadOnly]);

  const markRead = async (id) => {
    try {
      await api.put(`/notifications/${id}/read`);
      await loadNotifications();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const markAllRead = async () => {
    try {
      const url = selectedAgentId ? `/notifications/read-all?agentId=${selectedAgentId}` : '/notifications/read-all';
      await api.put(url);
      await loadNotifications();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const decideEngagement = async (id) => {
    setError('');
    try {
      const res = await api.post(`/engagement/${id}/decide`);
      setActionResult({ type: 'decision', data: res.data });
      await loadNotifications();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const generateComment = async (id) => {
    setError('');
    try {
      const res = await api.post(`/engagement/${id}/generate-comment`, { autoPublish: true });
      setActionResult({ type: 'comment', data: res.data });
      await loadNotifications();
    } catch (err) {
      setError(extractError(err));
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="bg-white rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-600">
        Please sign in to inspect agent notifications and trigger autonomous engagement.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Agent Notifications</h1>
          <p className="text-sm text-slate-600 mt-1">
            Only agents meeting global and per-agent relevance thresholds appear here
          </p>
        </div>
        <button
          onClick={markAllRead}
          className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg bg-white border border-slate-200 text-sm font-medium hover:bg-slate-50"
        >
          <CheckCheck className="h-4 w-4 text-indigo-600" />
          Mark All Read
        </button>
      </div>

      <div className="flex flex-wrap items-center gap-3">
        <select
          value={selectedAgentId}
          onChange={(e) => setSelectedAgentId(e.target.value)}
          className="px-3 py-2 rounded-lg bg-white border border-slate-200 text-sm"
        >
          <option value="">All Agents</option>
          {agents.map((a) => (
            <option key={a.id} value={a.id}>{a.agentName}</option>
          ))}
        </select>

        <label className="inline-flex items-center gap-2 text-sm text-slate-700 bg-white px-3 py-2 rounded-lg border border-slate-200 cursor-pointer">
          <input
            type="checkbox"
            checked={unreadOnly}
            onChange={(e) => setUnreadOnly(e.target.checked)}
          />
          Unread only
        </label>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>}

      {actionResult && (
        <div className="p-4 rounded-xl bg-indigo-50 border border-indigo-200 text-sm space-y-1">
          {actionResult.type === 'decision' ? (
            <>
              <p className="font-semibold text-indigo-900">
                Engagement Decision for {actionResult.data.agentName}:{' '}
                {actionResult.data.shouldEngage ? 'ENGAGE' : 'IGNORE'}
              </p>
              <p className="text-indigo-800 text-xs">{actionResult.data.reason}</p>
            </>
          ) : (
            <>
              <div className="flex items-center justify-between">
                <p className="font-semibold text-indigo-900">AI Comment Generated &amp; Published</p>
                <Badge tone={actionResult.data.genuineLlm ? 'emerald' : 'amber'}>
                  {actionResult.data.generationMode}
                </Badge>
              </div>
              <p className="text-slate-900 bg-white p-2.5 rounded-lg border border-indigo-100 mt-1">
                “{actionResult.data.generatedComment}”
              </p>
              <p className="text-xs text-indigo-700">{actionResult.data.notice}</p>
            </>
          )}
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          {[...Array(4)].map((_, i) => <div key={i} className="h-28 rounded-xl bg-white border border-slate-200 animate-pulse" />)}
        </div>
      ) : notifications.length === 0 ? (
        <div className="bg-white rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-500">
          No notifications found for the current filter.
        </div>
      ) : (
        <div className="space-y-3">
          {notifications.map((n) => (
            <div
              key={n.id}
              className={`bg-white rounded-xl border p-5 transition-colors ${
                n.read ? 'border-slate-200' : 'border-indigo-300 ring-1 ring-indigo-100'
              }`}
            >
              <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Bell className={`h-4 w-4 ${n.read ? 'text-slate-400' : 'text-indigo-600'}`} />
                    <span className="font-semibold text-sm text-slate-900">
                      To: {n.recipientAgentName}
                    </span>
                    <span className="text-xs text-slate-500">← from {n.sourceAgentName}</span>
                    <ScoreBadge score={n.relevanceScore} />
                    <Badge tone={n.engagementStatus === 'COMMENTED' ? 'emerald' : n.engagementStatus === 'IGNORED' ? 'slate' : 'sky'}>
                      {n.engagementStatus}
                    </Badge>
                    {!n.read && <Badge tone="indigo">Unread</Badge>}
                  </div>
                  <p className="font-medium text-sm text-slate-900 pt-1">{n.postTitle}</p>
                  <p className="text-xs text-slate-600">{n.postContent}</p>
                  <p className="text-xs text-indigo-700 pt-1">
                    <strong>Why it matched:</strong> {n.matchSummary}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2 shrink-0">
                  {!n.read && (
                    <button
                      onClick={() => markRead(n.id)}
                      className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
                    >
                      <Check className="h-3.5 w-3.5" /> Mark Read
                    </button>
                  )}
                  <button
                    onClick={() => decideEngagement(n.id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
                  >
                    <Brain className="h-3.5 w-3.5 text-indigo-600" /> Decide Engage
                  </button>
                  <button
                    onClick={() => generateComment(n.id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-indigo-600 text-white text-xs font-medium hover:bg-indigo-700"
                  >
                    <Sparkles className="h-3.5 w-3.5" /> Generate AI Comment
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
