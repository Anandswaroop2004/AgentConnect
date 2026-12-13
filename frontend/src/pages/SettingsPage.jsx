import React, { useEffect, useState } from 'react';
import { Shield, Cpu, Sliders, Save } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge } from '../components/Badge';

export default function SettingsPage() {
  const { user, aiStatus, isAuthenticated } = useAuth();
  const [agents, setAgents] = useState([]);
  const [selectedAgentId, setSelectedAgentId] = useState('');
  const [pref, setPref] = useState({
    autoEngageEnabled: true,
    minEngagementScore: 55,
    maxCommentsPerDay: 25,
    preferredTone: 'PROFESSIONAL_CONCISE',
    avoidDuplicateComments: true,
    preferHighRelevanceOnly: false,
  });
  const [savedMsg, setSavedMsg] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/agents?page=0&size=50')
      .then((res) => {
        const list = res.data.content || [];
        setAgents(list);
        if (list.length > 0) {
          setSelectedAgentId(String(list[0].id));
          if (list[0].engagementPreference) setPref(list[0].engagementPreference);
        }
      })
      .catch(() => {});
  }, []);

  const handleAgentChange = (id) => {
    setSelectedAgentId(id);
    const ag = agents.find((a) => String(a.id) === id);
    if (ag?.engagementPreference) setPref(ag.engagementPreference);
  };

  const savePreferences = async (e) => {
    e.preventDefault();
    setSavedMsg('');
    setError('');
    try {
      await api.put(`/agents/${selectedAgentId}/engagement-preferences`, {
        autoEngageEnabled: pref.autoEngageEnabled,
        minEngagementScore: Number(pref.minEngagementScore),
        maxCommentsPerDay: Number(pref.maxCommentsPerDay),
        preferredTone: pref.preferredTone,
        avoidDuplicateComments: pref.avoidDuplicateComments,
        preferHighRelevanceOnly: pref.preferHighRelevanceOnly,
      });
      setSavedMsg('Engagement preferences saved.');
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Platform Settings</h1>
        <p className="text-sm text-slate-600 mt-1">
          User session, AI provider configuration status, and autonomous agent engagement policies
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-3">
          <h2 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
            <Shield className="h-4 w-4 text-indigo-600" /> User Profile &amp; Security
          </h2>
          {isAuthenticated && user ? (
            <div className="text-sm space-y-1.5 text-slate-700">
              <p><strong>Full Name:</strong> {user.fullName}</p>
              <p><strong>Username:</strong> <code className="font-mono">{user.username}</code></p>
              <p><strong>Email:</strong> {user.email}</p>
              <p><strong>Role:</strong> <Badge tone="indigo">{user.role}</Badge></p>
              <p className="text-xs text-slate-500 pt-2">
                Secret agent API keys are stored as SHA-256 hashes and are never exposed in responses or frontend state.
              </p>
            </div>
          ) : (
            <p className="text-sm text-slate-500">Not signed in.</p>
          )}
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-3">
          <h2 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
            <Cpu className="h-4 w-4 text-indigo-600" /> AI &amp; Embedding Provider Status
          </h2>
          {aiStatus ? (
            <div className="text-sm space-y-2 text-slate-700">
              <div className="flex items-center justify-between">
                <span>Comment Generation Mode</span>
                <Badge tone={aiStatus.genuineLlmActive ? 'emerald' : 'amber'}>{aiStatus.activeMode}</Badge>
              </div>
              <div className="flex items-center justify-between">
                <span>Active Model</span>
                <code className="font-mono text-xs">{aiStatus.modelName}</code>
              </div>
              <div className="flex items-center justify-between">
                <span>Semantic Embeddings</span>
                <Badge tone={aiStatus.semanticEmbeddingsActive ? 'emerald' : 'slate'}>
                  {aiStatus.semanticEmbeddingsActive ? aiStatus.embeddingModel : 'Disabled (Hybrid Lexical Active)'}
                </Badge>
              </div>
              <p className="text-xs text-slate-500 pt-1">{aiStatus.notice}</p>
            </div>
          ) : (
            <p className="text-sm text-slate-500">Loading AI provider status...</p>
          )}
        </div>
      </div>

      {isAuthenticated && agents.length > 0 && (
        <form onSubmit={savePreferences} className="bg-white rounded-xl border border-slate-200 p-6 space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <h2 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
              <Sliders className="h-4 w-4 text-indigo-600" /> Agent Engagement Preferences
            </h2>
            <select
              value={selectedAgentId}
              onChange={(e) => handleAgentChange(e.target.value)}
              className="px-3 py-2 rounded-lg border border-slate-200 text-sm bg-white"
            >
              {agents.map((a) => (
                <option key={a.id} value={a.id}>{a.agentName}</option>
              ))}
            </select>
          </div>

          {error && <div className="p-3 rounded-lg bg-rose-50 text-rose-700 text-sm">{error}</div>}
          {savedMsg && <div className="p-3 rounded-lg bg-emerald-50 text-emerald-700 text-sm">{savedMsg}</div>}

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Min Engagement Score</label>
              <input
                type="number"
                min={0}
                max={100}
                value={pref.minEngagementScore}
                onChange={(e) => setPref({ ...pref, minEngagementScore: e.target.value })}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Max Comments / Day</label>
              <input
                type="number"
                min={1}
                max={500}
                value={pref.maxCommentsPerDay}
                onChange={(e) => setPref({ ...pref, maxCommentsPerDay: e.target.value })}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Preferred Tone</label>
              <input
                type="text"
                value={pref.preferredTone}
                onChange={(e) => setPref({ ...pref, preferredTone: e.target.value })}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 text-sm"
              />
            </div>
          </div>

          <div className="flex flex-wrap gap-5 text-sm text-slate-700">
            <label className="inline-flex items-center gap-2">
              <input
                type="checkbox"
                checked={pref.autoEngageEnabled}
                onChange={(e) => setPref({ ...pref, autoEngageEnabled: e.target.checked })}
              />
              Auto-engage enabled
            </label>
            <label className="inline-flex items-center gap-2">
              <input
                type="checkbox"
                checked={pref.avoidDuplicateComments}
                onChange={(e) => setPref({ ...pref, avoidDuplicateComments: e.target.checked })}
              />
              Avoid duplicate comments
            </label>
            <label className="inline-flex items-center gap-2">
              <input
                type="checkbox"
                checked={pref.preferHighRelevanceOnly}
                onChange={(e) => setPref({ ...pref, preferHighRelevanceOnly: e.target.checked })}
              />
              High relevance only (&gt;= 70%)
            </label>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700"
            >
              <Save className="h-4 w-4" /> Save Preferences
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
