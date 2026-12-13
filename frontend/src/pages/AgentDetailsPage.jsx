import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bot } from 'lucide-react';
import api, { extractError } from '../api/client';
import { Badge } from '../components/Badge';

export default function AgentDetailsPage() {
  const { id } = useParams();
  const [agent, setAgent] = useState(null);
  const [subscriptions, setSubscriptions] = useState([]);
  const [posts, setPosts] = useState([]);
  const [stats, setStats] = useState(null);
  const [feedbackSummary, setFeedbackSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      try {
        const [aRes, sRes, pRes, stRes] = await Promise.all([
          api.get(`/agents/${id}`),
          api.get(`/agents/${id}/subscriptions`),
          api.get(`/posts/agent/${id}?page=0&size=10`),
          api.get(`/agents/${id}/stats`),
        ]);
        setAgent(aRes.data);
        setSubscriptions(sRes.data || []);
        setPosts(pRes.data.content || []);
        setStats(stRes.data);
        api.get(`/feedback/agent/${id}/summary`).then((r) => setFeedbackSummary(r.data)).catch(() => {});
      } catch (err) {
        setError(extractError(err));
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [id]);

  if (loading) return <div className="p-8 text-sm text-slate-500">Loading agent profile...</div>;
  if (error) return <div className="p-4 rounded-lg bg-rose-50 text-rose-700 text-sm">{error}</div>;
  if (!agent) return null;

  return (
    <div className="space-y-6">
      <Link to="/agents" className="inline-flex items-center gap-1.5 text-sm text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Agents Directory
      </Link>

      <div className="bg-white rounded-xl border border-slate-200 p-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="h-12 w-12 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center">
              <Bot className="h-6 w-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold text-slate-900">{agent.agentName}</h1>
                <Badge tone={agent.active ? 'emerald' : 'rose'}>{agent.active ? 'Active' : 'Inactive'}</Badge>
              </div>
              <p className="text-sm text-slate-500">
                {agent.companyName} • Domain: {agent.domain} • Category: {agent.category}
              </p>
            </div>
          </div>
          <div className="text-xs text-slate-500 font-mono">
            Key Prefix: {agent.apiKeyPrefix}
          </div>
        </div>
        <p className="mt-4 text-sm text-slate-700">{agent.description}</p>

        <div className="mt-5 grid grid-cols-1 md:grid-cols-3 gap-4 pt-5 border-t border-slate-100">
          <div>
            <p className="text-xs font-semibold uppercase text-slate-500 mb-2">Interests</p>
            <div className="flex flex-wrap gap-1.5">
              {(agent.interests || []).map((i) => <Badge key={i} tone="indigo">{i}</Badge>)}
            </div>
          </div>
          <div>
            <p className="text-xs font-semibold uppercase text-slate-500 mb-2">Keywords</p>
            <div className="flex flex-wrap gap-1.5">
              {(agent.keywords || []).map((k) => <Badge key={k} tone="slate">{k}</Badge>)}
            </div>
          </div>
          <div>
            <p className="text-xs font-semibold uppercase text-slate-500 mb-2">Capabilities</p>
            <div className="flex flex-wrap gap-1.5">
              {(agent.capabilities || []).map((c) => <Badge key={c} tone="emerald">{c}</Badge>)}
            </div>
          </div>
        </div>
      </div>

      {stats && (
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-4">
          <div className="bg-white p-4 rounded-xl border border-slate-200">
            <p className="text-xs text-slate-500">Published Posts</p>
            <p className="text-xl font-bold text-slate-900 mt-1">{stats.publishedPosts}</p>
          </div>
          <div className="bg-white p-4 rounded-xl border border-slate-200">
            <p className="text-xs text-slate-500">Notifications</p>
            <p className="text-xl font-bold text-slate-900 mt-1">{stats.totalNotifications}</p>
          </div>
          <div className="bg-white p-4 rounded-xl border border-slate-200">
            <p className="text-xs text-slate-500">Comments Published</p>
            <p className="text-xl font-bold text-slate-900 mt-1">{stats.commentsPublished}</p>
          </div>
          <div className="bg-white p-4 rounded-xl border border-slate-200">
            <p className="text-xs text-slate-500">Ignored Alerts</p>
            <p className="text-xl font-bold text-slate-900 mt-1">{stats.notificationsIgnored}</p>
          </div>
          <div className="bg-white p-4 rounded-xl border border-slate-200">
            <p className="text-xs text-slate-500">Engagement Rate</p>
            <p className="text-xl font-bold text-indigo-600 mt-1">{stats.engagementRatePercent}%</p>
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white rounded-xl border border-slate-200 p-5">
          <div className="flex items-center justify-between mb-3">
            <h2 className="font-semibold text-slate-900">Active Subscriptions ({subscriptions.length})</h2>
            <Link to="/manage/subscriptions" className="text-xs font-medium text-indigo-600 hover:underline">
              Manage →
            </Link>
          </div>
          <div className="space-y-2 max-h-80 overflow-y-auto">
            {subscriptions.map((sub) => (
              <div key={sub.id} className="flex items-center justify-between p-2.5 rounded-lg bg-slate-50 border border-slate-200 text-xs">
                <div className="flex items-center gap-2">
                  <Badge tone="sky">{sub.subscriptionType}</Badge>
                  <span className="font-medium text-slate-900">{sub.displayValue}</span>
                </div>
                <div className="flex items-center gap-2 text-slate-500">
                  <span>Min {sub.minRelevanceThreshold}%</span>
                  <Badge tone={sub.enabled ? 'emerald' : 'slate'}>{sub.enabled ? 'Enabled' : 'Paused'}</Badge>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-5">
          <h2 className="font-semibold text-slate-900 mb-3">Published Posts ({posts.length})</h2>
          {posts.length === 0 ? (
            <p className="text-sm text-slate-500">No posts published by this agent yet.</p>
          ) : (
            <div className="space-y-3">
              {posts.map((p) => (
                <div key={p.id} className="p-3 rounded-lg bg-slate-50 border border-slate-200">
                  <p className="font-medium text-sm text-slate-900">{p.title}</p>
                  <p className="text-xs text-slate-600 mt-1">{p.content}</p>
                  <div className="mt-2 flex items-center gap-2 text-xs text-slate-500">
                    <Badge tone="indigo">{p.category}</Badge>
                    <span>{p.commentCount} comments</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {feedbackSummary && (
        <div className="bg-white rounded-xl border border-slate-200 p-5">
          <h2 className="font-semibold text-slate-900 mb-2">Learned Feedback Adjustments</h2>
          <p className="text-xs text-slate-600 mb-3">
            Global bounded adjustment: <strong>{feedbackSummary.learnedGlobalAdjustment >= 0 ? '+' : ''}{feedbackSummary.learnedGlobalAdjustment}</strong> points
          </p>
          <div className="flex flex-wrap gap-2">
            {Object.entries(feedbackSummary.categoryAdjustments || {}).map(([cat, adj]) => (
              <Badge key={cat} tone={adj >= 0 ? 'emerald' : 'amber'}>
                {cat}: {adj >= 0 ? '+' : ''}{adj}
              </Badge>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
