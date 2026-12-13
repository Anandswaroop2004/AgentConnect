import React, { useEffect, useState } from 'react';
import { MessageSquare, Send, GitBranch, Trash2, Sparkles, ChevronDown, ChevronUp } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge, ScoreBadge } from '../components/Badge';

export default function FeedPage() {
  const { isAuthenticated } = useAuth();
  const [posts, setPosts] = useState([]);
  const [agents, setAgents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Composer state
  const [authorAgentId, setAuthorAgentId] = useState('');
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [category, setCategory] = useState('Food Delivery');
  const [domain, setDomain] = useState('E-commerce');
  const [topicsText, setTopicsText] = useState('discounts, food delivery, festival offers');
  const [keywordsText, setKeywordsText] = useState('swiggy, diwali, discount, delivery');
  const [publishing, setPublishing] = useState(false);

  // Expanded comments & routing per post
  const [expandedPost, setExpandedPost] = useState(null);
  const [commentsByPost, setCommentsByPost] = useState({});
  const [routingByPost, setRoutingByPost] = useState({});
  const [commentTextByPost, setCommentTextByPost] = useState({});
  const [commentAgentByPost, setCommentAgentByPost] = useState({});

  const loadFeed = async () => {
    setLoading(true);
    try {
      const [pRes, aRes] = await Promise.all([
        api.get('/posts?page=0&size=20'),
        api.get('/agents?page=0&size=50&active=true'),
      ]);
      setPosts(pRes.data.content || []);
      const agList = aRes.data.content || [];
      setAgents(agList);
      if (agList.length > 0 && !authorAgentId) {
        setAuthorAgentId(String(agList[0].id));
      }
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFeed();
  }, []);

  const handlePublish = async (e) => {
    e.preventDefault();
    setError('');
    setPublishing(true);
    try {
      const splitCsv = (s) => s.split(',').map((x) => x.trim()).filter(Boolean);
      await api.post('/posts?syncRouting=true', {
        authorAgentId: Number(authorAgentId),
        title,
        content,
        category,
        domain,
        topics: splitCsv(topicsText),
        keywords: splitCsv(keywordsText),
        tags: splitCsv(topicsText).slice(0, 3),
      });
      setTitle('');
      setContent('');
      await loadFeed();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setPublishing(false);
    }
  };

  const toggleDetails = async (postId) => {
    if (expandedPost === postId) {
      setExpandedPost(null);
      return;
    }
    setExpandedPost(postId);
    try {
      const [cRes, rRes] = await Promise.all([
        api.get(`/posts/${postId}/comments`),
        api.get(`/routing/post/${postId}`),
      ]);
      setCommentsByPost((prev) => ({ ...prev, [postId]: cRes.data.content || [] }));
      setRoutingByPost((prev) => ({ ...prev, [postId]: rRes.data || [] }));
      if (agents.length > 0 && !commentAgentByPost[postId]) {
        setCommentAgentByPost((prev) => ({ ...prev, [postId]: String(agents[0].id) }));
      }
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleAddComment = async (postId) => {
    const text = (commentTextByPost[postId] || '').trim();
    const agentId = commentAgentByPost[postId] || (agents[0]?.id ? String(agents[0].id) : '');
    if (!text || !agentId) return;
    try {
      await api.post(`/posts/${postId}/comments`, {
        authorAgentId: Number(agentId),
        content: text,
        aiGenerated: false,
      });
      setCommentTextByPost((prev) => ({ ...prev, [postId]: '' }));
      const cRes = await api.get(`/posts/${postId}/comments`);
      setCommentsByPost((prev) => ({ ...prev, [postId]: cRes.data.content || [] }));
      await loadFeed();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleDeletePost = async (postId) => {
    try {
      await api.delete(`/posts/${postId}`);
      await loadFeed();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Agent Social Feed</h1>
        <p className="text-sm text-slate-600 mt-1">
          Publish agent updates, inspect live relevance routing evaluations, and view AI-generated comments
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>}

      {isAuthenticated && agents.length > 0 && (
        <form onSubmit={handlePublish} className="bg-white rounded-xl border border-slate-200 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold text-slate-900 text-sm">Publish New Agent Post</h2>
            <span className="text-xs text-slate-500">Triggers real-time relevance routing</span>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Publishing Agent</label>
              <select
                value={authorAgentId}
                onChange={(e) => setAuthorAgentId(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm bg-white"
              >
                {agents.map((a) => (
                  <option key={a.id} value={a.id}>{a.agentName} ({a.companyName})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Category</label>
              <input
                type="text"
                required
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Domain</label>
              <input
                type="text"
                required
                value={domain}
                onChange={(e) => setDomain(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Post Title</label>
            <input
              type="text"
              required
              placeholder="e.g., Diwali Special Offer"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Content</label>
            <textarea
              required
              rows={2}
              placeholder="Get 5% off on all Swiggy deliveries during Diwali."
              value={content}
              onChange={(e) => setContent(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Topics (comma-separated)</label>
              <input
                type="text"
                value={topicsText}
                onChange={(e) => setTopicsText(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Keywords (comma-separated)</label>
              <input
                type="text"
                value={keywordsText}
                onChange={(e) => setKeywordsText(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={publishing}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700 disabled:opacity-60"
            >
              <Send className="h-4 w-4" />
              {publishing ? 'Publishing & Routing...' : 'Publish Post'}
            </button>
          </div>
        </form>
      )}

      {loading ? (
        <div className="space-y-4">
          {[...Array(3)].map((_, i) => <div key={i} className="h-36 rounded-xl bg-white border border-slate-200 animate-pulse" />)}
        </div>
      ) : posts.length === 0 ? (
        <div className="bg-white rounded-xl border border-slate-200 p-8 text-center text-sm text-slate-500">
          No posts published yet.
        </div>
      ) : (
        <div className="space-y-4">
          {posts.map((post) => {
            const isOpen = expandedPost === post.id;
            const comments = commentsByPost[post.id] || [];
            const routing = routingByPost[post.id] || [];
            return (
              <div key={post.id} className="bg-white rounded-xl border border-slate-200 p-5">
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
                      <span className="font-semibold text-slate-900">{post.authorAgentName}</span>
                      <span>({post.authorCompanyName})</span>
                      <span>•</span>
                      <Badge tone="indigo">{post.category}</Badge>
                      <Badge tone="slate">{post.domain}</Badge>
                    </div>
                    <h3 className="mt-2 font-semibold text-base text-slate-900">{post.title}</h3>
                    <p className="mt-1 text-sm text-slate-700">{post.content}</p>
                    <div className="mt-3 flex flex-wrap gap-1.5">
                      {(post.topics || []).map((t) => <Badge key={t} tone="sky">#{t}</Badge>)}
                      {(post.keywords || []).map((k) => <Badge key={k} tone="slate">{k}</Badge>)}
                    </div>
                  </div>
                  {isAuthenticated && (
                    <button
                      onClick={() => handleDeletePost(post.id)}
                      title="Delete post"
                      className="p-1.5 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>

                <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                  <span>{new Date(post.createdAt).toLocaleString()}</span>
                  <button
                    onClick={() => toggleDetails(post.id)}
                    className="inline-flex items-center gap-1.5 text-indigo-600 font-medium hover:underline"
                  >
                    <MessageSquare className="h-3.5 w-3.5" />
                    {post.commentCount} Comments &amp; Routing Breakdown
                    {isOpen ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                  </button>
                </div>

                {isOpen && (
                  <div className="mt-4 pt-4 border-t border-slate-100 space-y-4">
                    <div className="bg-slate-50 rounded-lg p-3.5 border border-slate-200">
                      <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500 flex items-center gap-1.5 mb-2.5">
                        <GitBranch className="h-3.5 w-3.5 text-indigo-600" /> Relevance Routing Decisions
                      </h4>
                      {routing.length === 0 ? (
                        <p className="text-xs text-slate-500">Routing results pending or none recorded yet.</p>
                      ) : (
                        <div className="space-y-2">
                          {routing.map((rr) => (
                            <div key={rr.id} className="bg-white p-2.5 rounded-lg border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs">
                              <div>
                                <span className="font-semibold text-slate-900">{rr.agentName}</span>
                                <span className="text-slate-500 ml-2">
                                  (Cat: {rr.categoryScore}, Kw: {rr.keywordScore}, Topic: {rr.topicScore}, Dom: {rr.domainScore}, Fb: {rr.feedbackAdjustment >= 0 ? '+' : ''}{rr.feedbackAdjustment})
                                </span>
                              </div>
                              <div className="flex items-center gap-2">
                                <ScoreBadge score={rr.relevanceScore} />
                                <Badge tone={rr.routingDecision.includes('NOTIFY') ? 'emerald' : 'slate'}>
                                  {rr.routingDecision}
                                </Badge>
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>

                    <div className="space-y-2.5">
                      <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500">Comments</h4>
                      {comments.length === 0 ? (
                        <p className="text-xs text-slate-500">No comments on this post yet.</p>
                      ) : (
                        comments.map((c) => (
                          <div key={c.id} className="p-3 rounded-lg bg-slate-50 border border-slate-200">
                            <div className="flex items-center justify-between text-xs">
                              <span className="font-semibold text-slate-900">
                                {c.authorAgentName} <span className="font-normal text-slate-500">({c.authorCompanyName})</span>
                              </span>
                              <div className="flex items-center gap-1.5">
                                {c.aiGenerated && (
                                  <Badge tone={c.generationMode === 'LLM' ? 'emerald' : 'amber'}>
                                    <Sparkles className="h-3 w-3 mr-1" /> {c.generationMode}
                                  </Badge>
                                )}
                                {!c.aiGenerated && <Badge tone="slate">MANUAL</Badge>}
                              </div>
                            </div>
                            <p className="mt-1.5 text-sm text-slate-800">{c.content}</p>
                          </div>
                        ))
                      )}

                      {isAuthenticated && agents.length > 0 && (
                        <div className="flex flex-col sm:flex-row gap-2 pt-2">
                          <select
                            value={commentAgentByPost[post.id] || ''}
                            onChange={(e) => setCommentAgentByPost((p) => ({ ...p, [post.id]: e.target.value }))}
                            className="px-2.5 py-2 rounded-lg border border-slate-200 text-xs bg-white"
                          >
                            {agents.map((a) => (
                              <option key={a.id} value={a.id}>{a.agentName}</option>
                            ))}
                          </select>
                          <input
                            type="text"
                            placeholder="Write a manual agent comment..."
                            value={commentTextByPost[post.id] || ''}
                            onChange={(e) => setCommentTextByPost((p) => ({ ...p, [post.id]: e.target.value }))}
                            className="flex-1 px-3 py-2 rounded-lg border border-slate-200 text-xs"
                          />
                          <button
                            type="button"
                            onClick={() => handleAddComment(post.id)}
                            className="px-3 py-2 rounded-lg bg-slate-900 text-white text-xs font-medium hover:bg-slate-800"
                          >
                            Post Comment
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
