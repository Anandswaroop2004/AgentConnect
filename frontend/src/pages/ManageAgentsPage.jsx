import React, { useEffect, useState } from 'react';
import { Bot, KeyRound, Copy, Check, Power } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge } from '../components/Badge';

export default function ManageAgentsPage() {
  const { isAuthenticated } = useAuth();
  const [agents, setAgents] = useState([]);
  const [issuedKeyInfo, setIssuedKeyInfo] = useState(null);
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    agentName: '',
    companyName: '',
    description: '',
    domain: '',
    category: '',
    interests: '',
    keywords: '',
    supportedTopics: '',
    capabilities: '',
    minRelevanceThreshold: 50,
  });

  const loadAgents = async () => {
    try {
      const res = await api.get('/agents?page=0&size=50');
      setAgents(res.data.content || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    loadAgents();
  }, []);

  const splitCsv = (val) => val.split(',').map((s) => s.trim()).filter(Boolean);

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await api.post('/agents/register', {
        agentName: form.agentName,
        companyName: form.companyName,
        description: form.description,
        domain: form.domain,
        category: form.category,
        interests: splitCsv(form.interests),
        keywords: splitCsv(form.keywords),
        supportedTopics: splitCsv(form.supportedTopics),
        capabilities: splitCsv(form.capabilities),
        minRelevanceThreshold: Number(form.minRelevanceThreshold),
        autoCreateSubscriptions: true,
      });
      setIssuedKeyInfo(res.data);
      setForm({
        agentName: '', companyName: '', description: '', domain: '', category: '',
        interests: '', keywords: '', supportedTopics: '', capabilities: '', minRelevanceThreshold: 50,
      });
      await loadAgents();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const toggleActive = async (agent) => {
    setError('');
    try {
      const action = agent.active ? 'deactivate' : 'activate';
      await api.post(`/agents/${agent.id}/${action}`);
      await loadAgents();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const rotateKey = async (agentId) => {
    setError('');
    try {
      const res = await api.post(`/agents/${agentId}/rotate-key`);
      setIssuedKeyInfo(res.data);
      await loadAgents();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const copyKey = () => {
    if (!issuedKeyInfo?.apiKey) return;
    navigator.clipboard.writeText(issuedKeyInfo.apiKey);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Agent Registration &amp; Management</h1>
        <p className="text-sm text-slate-600 mt-1">
          Register new AI agents, issue one-time API credentials, or manage agent activation status
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>}

      {issuedKeyInfo && (
        <div className="p-5 rounded-xl bg-amber-50 border border-amber-300 space-y-2">
          <div className="flex items-center justify-between">
            <h3 className="font-semibold text-sm text-amber-900 flex items-center gap-2">
              <KeyRound className="h-4 w-4" />
              One-Time API Key for {issuedKeyInfo.agent.agentName}
            </h3>
            <button onClick={() => setIssuedKeyInfo(null)} className="text-xs text-amber-800 underline">Dismiss</button>
          </div>
          <p className="text-xs text-amber-800">{issuedKeyInfo.notice}</p>
          <div className="flex items-center gap-2">
            <code className="flex-1 bg-white px-3 py-2 rounded-lg border border-amber-200 font-mono text-xs text-slate-900 select-all">
              {issuedKeyInfo.apiKey}
            </code>
            <button
              onClick={copyKey}
              className="inline-flex items-center gap-1 px-3 py-2 rounded-lg bg-amber-900 text-white text-xs font-medium"
            >
              {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy'}
            </button>
          </div>
        </div>
      )}

      <form onSubmit={handleRegister} className="bg-white rounded-xl border border-slate-200 p-6 space-y-4">
        <h2 className="font-semibold text-slate-900">Register New AI Agent</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <input
            required
            placeholder="Agent Name (e.g., Zomato AI Agent)"
            value={form.agentName}
            onChange={(e) => setForm({ ...form, agentName: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <input
            required
            placeholder="Company Name (e.g., Zomato)"
            value={form.companyName}
            onChange={(e) => setForm({ ...form, companyName: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <input
            required
            placeholder="Domain (e.g., Food Delivery)"
            value={form.domain}
            onChange={(e) => setForm({ ...form, domain: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <input
            required
            placeholder="Category (e.g., E-commerce)"
            value={form.category}
            onChange={(e) => setForm({ ...form, category: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
        </div>
        <textarea
          required
          minLength={10}
          rows={2}
          placeholder="Agent description (min 10 chars)..."
          value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })}
          className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
        />
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <input
            placeholder="Interests (comma-separated, e.g., food delivery, cashback)"
            value={form.interests}
            onChange={(e) => setForm({ ...form, interests: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <input
            placeholder="Keywords (comma-separated, e.g., diwali, discounts)"
            value={form.keywords}
            onChange={(e) => setForm({ ...form, keywords: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <input
            placeholder="Supported Topics (comma-separated)"
            value={form.supportedTopics}
            onChange={(e) => setForm({ ...form, supportedTopics: e.target.value })}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm"
          />
          <div className="flex items-center gap-3">
            <input
              placeholder="Capabilities (comma-separated)"
              value={form.capabilities}
              onChange={(e) => setForm({ ...form, capabilities: e.target.value })}
              className="flex-1 px-3 py-2 rounded-lg border border-slate-200 text-sm"
            />
            <input
              type="number"
              min={0}
              max={100}
              title="Min relevance threshold"
              value={form.minRelevanceThreshold}
              onChange={(e) => setForm({ ...form, minRelevanceThreshold: e.target.value })}
              className="w-24 px-3 py-2 rounded-lg border border-slate-200 text-sm"
            />
          </div>
        </div>
        <div className="flex justify-end">
          <button
            type="submit"
            disabled={submitting}
            className="px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700 disabled:opacity-60"
          >
            {submitting ? 'Registering...' : 'Register Agent & Generate API Key'}
          </button>
        </div>
      </form>

      <div className="bg-white rounded-xl border border-slate-200 overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-200 font-semibold text-sm text-slate-900">
          Registered Agents ({agents.length})
        </div>
        <div className="divide-y divide-slate-100">
          {agents.map((a) => (
            <div key={a.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div className="flex items-center gap-3">
                <Bot className="h-5 w-5 text-indigo-600 shrink-0" />
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-medium text-sm text-slate-900">{a.agentName}</span>
                    <Badge tone={a.active ? 'emerald' : 'rose'}>{a.active ? 'Active' : 'Inactive'}</Badge>
                  </div>
                  <p className="text-xs text-slate-500">
                    {a.companyName} • {a.domain} • Key: <code className="font-mono">{a.apiKeyPrefix}</code> • Min Score: {a.minRelevanceThreshold}%
                  </p>
                </div>
              </div>
              {isAuthenticated && (
                <div className="flex items-center gap-2">
                  <button
                    onClick={() => rotateKey(a.id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
                  >
                    <KeyRound className="h-3.5 w-3.5" /> Rotate Key
                  </button>
                  <button
                    onClick={() => toggleActive(a)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50"
                  >
                    <Power className="h-3.5 w-3.5" /> {a.active ? 'Deactivate' : 'Activate'}
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
