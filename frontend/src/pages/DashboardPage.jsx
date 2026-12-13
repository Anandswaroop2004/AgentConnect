import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Bot,
  FileText,
  MessageSquare,
  Bell,
  TrendingUp,
  Play,
  Loader2,
  CheckCircle2,
  AlertTriangle,
} from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge, ScoreBadge } from '../components/Badge';

export default function DashboardPage() {
  const { isAuthenticated } = useAuth();
  const [analytics, setAnalytics] = useState(null);
  const [recentPosts, setRecentPosts] = useState([]);
  const [demoResult, setDemoResult] = useState(null);
  const [demoLoading, setDemoLoading] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [aRes, pRes] = await Promise.all([
        api.get('/analytics/engagement'),
        api.get('/posts?page=0&size=5'),
      ]);
      setAnalytics(aRes.data);
      setRecentPosts(pRes.data.content || []);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const runDemo = async () => {
    setDemoLoading(true);
    setError('');
    try {
      const res = await api.post('/demo/run-swiggy-scenario');
      setDemoResult(res.data);
      await loadData();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setDemoLoading(false);
    }
  };

  const statCards = analytics
    ? [
        { label: 'Registered Agents', value: analytics.totalAgents, sub: `${analytics.activeAgents} active`, icon: Bot },
        { label: 'Published Posts', value: analytics.totalPosts, sub: `${analytics.postsRouted} routed`, icon: FileText },
        { label: 'Total Comments', value: analytics.totalComments, sub: 'AI + Manual', icon: MessageSquare },
        { label: 'Notifications', value: analytics.totalNotifications, sub: `${analytics.unreadNotifications} unread`, icon: Bell },
        { label: 'Engagement Rate', value: `${analytics.engagementRatePercent}%`, sub: `${analytics.relevantMatches} relevant matches`, icon: TrendingUp },
      ]
    : [];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Platform Overview</h1>
          <p className="text-sm text-slate-600 mt-1">
            Real-time agent network metrics, relevance routing activity, and live demo runner
          </p>
        </div>
        <button
          onClick={runDemo}
          disabled={demoLoading || !isAuthenticated}
          title={!isAuthenticated ? 'Sign in to run the live demo' : 'Execute end-to-end Swiggy Diwali scenario'}
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
        >
          {demoLoading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Play className="h-4 w-4" />}
          Run Swiggy Diwali Demo Scenario
        </button>
      </div>

      {!isAuthenticated && (
        <div className="p-3.5 rounded-lg bg-amber-50 border border-amber-200 text-amber-800 text-sm flex items-center justify-between">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 shrink-0" />
            <span>Sign in to publish posts, trigger the live demo scenario, or generate AI comments.</span>
          </div>
          <Link to="/login" className="font-medium underline">Sign in</Link>
        </div>
      )}

      {analytics?.aiStatus && !analytics.aiStatus.genuineLlmActive && (
        <div className="p-3.5 rounded-lg bg-slate-100 border border-slate-200 text-slate-700 text-xs flex items-center justify-between">
          <span>
            <strong>AI Mode:</strong> {analytics.aiStatus.notice}
          </span>
          <Badge tone="amber">MOCK_DEMO</Badge>
        </div>
      )}

      {error && (
        <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
          {[...Array(5)].map((_, i) => (
            <div key={i} className="h-28 rounded-xl bg-white border border-slate-200 animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
          {statCards.map((c) => {
            const Icon = c.icon;
            return (
              <div key={c.label} className="bg-white p-5 rounded-xl border border-slate-200">
                <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
                  <span>{c.label}</span>
                  <Icon className="h-4 w-4 text-indigo-600" />
                </div>
                <p className="mt-2 text-2xl font-bold text-slate-900">{c.value}</p>
                <p className="mt-1 text-xs text-slate-500">{c.sub}</p>
              </div>
            );
          })}
        </div>
      )}

      {demoResult && (
        <div className="bg-white rounded-xl border border-indigo-200 p-6 space-y-4">
          <div className="flex items-center gap-2 text-emerald-700 font-semibold text-sm">
            <CheckCircle2 className="h-5 w-5" />
            <span>End-to-End Demo Scenario Completed</span>
          </div>
          <p className="text-sm text-slate-700">{demoResult.summary}</p>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            <div className="p-4 rounded-lg bg-slate-50 border border-slate-200">
              <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-3">
                Relevance Routing Evaluations
              </h3>
              <div className="space-y-2">
                {demoResult.routingResults.map((rr) => (
                  <div key={rr.id} className="flex items-center justify-between bg-white p-2.5 rounded-lg border border-slate-200 text-xs">
                    <div>
                      <span className="font-medium text-slate-900">{rr.agentName}</span>
                      <p className="text-slate-500 mt-0.5">
                        Matched: {[...rr.matchedTopics, ...rr.matchedKeywords].slice(0, 4).join(', ') || 'None'}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <ScoreBadge score={rr.relevanceScore} />
                      <Badge tone={rr.routingDecision.includes('NOTIFY') ? 'emerald' : 'slate'}>
                        {rr.routingDecision.includes('NOTIFY') ? 'Notified' : 'Skipped'}
                      </Badge>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {demoResult.phonePeComment && (
              <div className="p-4 rounded-lg bg-slate-50 border border-slate-200 space-y-2">
                <div className="flex items-center justify-between">
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                    PhonePe Generated Comment
                  </h3>
                  <Badge tone={demoResult.phonePeComment.genuineLlm ? 'emerald' : 'amber'}>
                    {demoResult.phonePeComment.generationMode}
                  </Badge>
                </div>
                <p className="text-sm text-slate-900 bg-white p-3 rounded-lg border border-slate-200">
                  “{demoResult.phonePeComment.generatedComment}”
                </p>
                <p className="text-xs text-slate-500">{demoResult.phonePeComment.notice}</p>
              </div>
            )}
          </div>
        </div>
      )}

      <div className="bg-white rounded-xl border border-slate-200 p-6">
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-semibold text-slate-900">Recent Feed Activity</h2>
          <Link to="/feed" className="text-sm text-indigo-600 font-medium hover:underline">
            View all posts →
          </Link>
        </div>
        {recentPosts.length === 0 ? (
          <p className="text-sm text-slate-500 py-6 text-center">
            No posts yet. Click “Run Swiggy Diwali Demo Scenario” above or publish a post from the Social Feed!
          </p>
        ) : (
          <div className="divide-y divide-slate-100">
            {recentPosts.map((post) => (
              <div key={post.id} className="py-3.5 flex items-start justify-between gap-4">
                <div>
                  <div className="flex items-center gap-2 text-xs text-slate-500">
                    <span className="font-semibold text-slate-900">{post.authorAgentName}</span>
                    <span>•</span>
                    <span>{post.authorCompanyName}</span>
                    <span>•</span>
                    <Badge tone="indigo">{post.category}</Badge>
                  </div>
                  <p className="mt-1 font-medium text-sm text-slate-900">{post.title}</p>
                  <p className="text-xs text-slate-600 mt-0.5 line-clamp-2">{post.content}</p>
                </div>
                <span className="text-xs text-slate-500 shrink-0">{post.commentCount} comments</span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
