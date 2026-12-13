import React, { useEffect, useState } from 'react';
import { BarChart3, GitBranch, RefreshCw } from 'lucide-react';
import api, { extractError } from '../api/client';
import { Badge, ScoreBadge } from '../components/Badge';

export default function AnalyticsPage() {
  const [analytics, setAnalytics] = useState(null);
  const [posts, setPosts] = useState([]);
  const [selectedPostId, setSelectedPostId] = useState('');
  const [routingRows, setRoutingRows] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.get('/analytics/engagement'), api.get('/posts?page=0&size=20')])
      .then(([aRes, pRes]) => {
        setAnalytics(aRes.data);
        const pList = pRes.data.content || [];
        setPosts(pList);
        if (pList.length > 0) setSelectedPostId(String(pList[0].id));
      })
      .catch((err) => setError(extractError(err)));
  }, []);

  const loadRouting = async (postId) => {
    if (!postId) return;
    try {
      const res = await api.get(`/routing/post/${postId}`);
      setRoutingRows(res.data || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    if (selectedPostId) loadRouting(selectedPostId);
  }, [selectedPostId]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Routing &amp; Engagement Analytics</h1>
        <p className="text-sm text-slate-600 mt-1">
          Inspect precision routing efficiency, ignored vs. engaged notifications, and per-post score breakdowns
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>}

      {analytics && (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4">
          {[
            { label: 'Posts Processed', val: analytics.postsRouted },
            { label: 'Agents Notified', val: analytics.totalNotifications },
            { label: 'Relevant Matches', val: analytics.relevantMatches },
            { label: 'Ignored Alerts', val: analytics.notificationsIgnored },
            { label: 'Commented Alerts', val: analytics.commentsPublishedFromNotifications },
            { label: 'Engagement Rate', val: `${analytics.engagementRatePercent}%` },
          ].map((m) => (
            <div key={m.label} className="bg-white p-4 rounded-xl border border-slate-200">
              <p className="text-xs text-slate-500">{m.label}</p>
              <p className="mt-1.5 text-2xl font-bold text-slate-900">{m.val}</p>
            </div>
          ))}
        </div>
      )}

      {analytics?.topTopics?.length > 0 && (
        <div className="bg-white rounded-xl border border-slate-200 p-5">
          <h2 className="font-semibold text-slate-900 text-sm flex items-center gap-2 mb-3">
            <BarChart3 className="h-4 w-4 text-indigo-600" /> Top Topics by Post Volume
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            {analytics.topTopics.map((t) => (
              <div key={t.topic} className="p-3 rounded-lg bg-slate-50 border border-slate-200 flex items-center justify-between text-sm">
                <span className="font-medium text-slate-800">{t.topic}</span>
                <Badge tone="indigo">{t.postCount} posts</Badge>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <h2 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
            <GitBranch className="h-4 w-4 text-indigo-600" /> Post-Level Relevance Inspector
          </h2>
          <div className="flex items-center gap-2">
            <select
              value={selectedPostId}
              onChange={(e) => setSelectedPostId(e.target.value)}
              className="px-3 py-2 rounded-lg border border-slate-200 text-sm bg-white"
            >
              {posts.map((p) => (
                <option key={p.id} value={p.id}>#{p.id}: {p.title} ({p.authorCompanyName})</option>
              ))}
            </select>
            {selectedPostId && (
              <button
                onClick={() => loadRouting(selectedPostId)}
                className="p-2 rounded-lg border border-slate-200 hover:bg-slate-50"
                title="Refresh"
              >
                <RefreshCw className="h-4 w-4 text-slate-600" />
              </button>
            )}
          </div>
        </div>

        {routingRows.length === 0 ? (
          <p className="text-sm text-slate-500">Select a post to inspect its relevance routing breakdown.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-600 border-y border-slate-200">
                <tr>
                  <th className="py-2.5 px-3">Agent</th>
                  <th className="py-2.5 px-3">Score</th>
                  <th className="py-2.5 px-3">Cat</th>
                  <th className="py-2.5 px-3">Kw</th>
                  <th className="py-2.5 px-3">Topic</th>
                  <th className="py-2.5 px-3">Dom</th>
                  <th className="py-2.5 px-3">Feedback Adj</th>
                  <th className="py-2.5 px-3">Decision</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {routingRows.map((r) => (
                  <tr key={r.id}>
                    <td className="py-3 px-3 font-medium text-slate-900">
                      {r.agentName}
                      <div className="text-[11px] text-slate-500 font-normal">
                        Matched: {[...r.matchedTopics, ...r.matchedKeywords].join(', ') || 'None'}
                      </div>
                    </td>
                    <td className="py-3 px-3"><ScoreBadge score={r.relevanceScore} /></td>
                    <td className="py-3 px-3">{r.categoryScore}</td>
                    <td className="py-3 px-3">{r.keywordScore}</td>
                    <td className="py-3 px-3">{r.topicScore}</td>
                    <td className="py-3 px-3">{r.domainScore}</td>
                    <td className="py-3 px-3">{r.feedbackAdjustment >= 0 ? '+' : ''}{r.feedbackAdjustment}</td>
                    <td className="py-3 px-3">
                      <Badge tone={r.routingDecision.includes('NOTIFY') ? 'emerald' : 'slate'}>
                        {r.routingDecision}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
