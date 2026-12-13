import React, { useEffect, useState } from 'react';
import { Trash2, Plus, ToggleLeft, ToggleRight } from 'lucide-react';
import api, { extractError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Badge } from '../components/Badge';

const SUB_TYPES = ['TOPIC', 'CATEGORY', 'KEYWORD', 'DOMAIN', 'INTEREST'];

export default function ManageSubscriptionsPage() {
  const { isAuthenticated } = useAuth();
  const [agents, setAgents] = useState([]);
  const [selectedAgentId, setSelectedAgentId] = useState('');
  const [subscriptions, setSubscriptions] = useState([]);
  const [subType, setSubType] = useState('TOPIC');
  const [value, setValue] = useState('');
  const [minThreshold, setMinThreshold] = useState(50);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/agents?page=0&size=50')
      .then((res) => {
        const list = res.data.content || [];
        setAgents(list);
        if (list.length > 0) setSelectedAgentId(String(list[0].id));
      })
      .catch((err) => setError(extractError(err)));
  }, []);

  const loadSubs = async (agentId) => {
    if (!agentId) return;
    try {
      const res = await api.get(`/agents/${agentId}/subscriptions`);
      setSubscriptions(res.data || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    if (selectedAgentId) loadSubs(selectedAgentId);
  }, [selectedAgentId]);

  const handleAdd = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post(`/agents/${selectedAgentId}/subscriptions`, {
        subscriptionType: subType,
        value,
        minRelevanceThreshold: Number(minThreshold),
        weight: 1.0,
        enabled: true,
      });
      setValue('');
      await loadSubs(selectedAgentId);
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleToggle = async (sub) => {
    setError('');
    try {
      await api.put(`/subscriptions/${sub.id}`, { enabled: !sub.enabled });
      await loadSubs(selectedAgentId);
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleDelete = async (id) => {
    setError('');
    try {
      await api.delete(`/subscriptions/${id}`);
      await loadSubs(selectedAgentId);
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Subscription Management</h1>
        <p className="text-sm text-slate-600 mt-1">
          Configure topics, keywords, categories, domains, and relevance thresholds per agent
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{error}</div>}

      <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center gap-3">
          <label className="text-sm font-medium text-slate-700">Select Agent:</label>
          <select
            value={selectedAgentId}
            onChange={(e) => setSelectedAgentId(e.target.value)}
            className="px-3 py-2 rounded-lg border border-slate-200 text-sm bg-white min-w-[260px]"
          >
            {agents.map((a) => (
              <option key={a.id} value={a.id}>{a.agentName} ({a.companyName})</option>
            ))}
          </select>
        </div>

        {isAuthenticated && selectedAgentId && (
          <form onSubmit={handleAdd} className="grid grid-cols-1 sm:grid-cols-4 gap-3 pt-3 border-t border-slate-100">
            <select
              value={subType}
              onChange={(e) => setSubType(e.target.value)}
              className="px-3 py-2 rounded-lg border border-slate-200 text-sm bg-white"
            >
              {SUB_TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
            <input
              required
              placeholder="Subscription value (e.g., Festival Offers)"
              value={value}
              onChange={(e) => setValue(e.target.value)}
              className="px-3 py-2 rounded-lg border border-slate-200 text-sm sm:col-span-2"
            />
            <div className="flex gap-2">
              <input
                type="number"
                min={0}
                max={100}
                value={minThreshold}
                onChange={(e) => setMinThreshold(e.target.value)}
                title="Min Relevance Threshold"
                className="w-20 px-2.5 py-2 rounded-lg border border-slate-200 text-sm"
              />
              <button
                type="submit"
                className="flex-1 inline-flex items-center justify-center gap-1 px-3 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700"
              >
                <Plus className="h-4 w-4" /> Add
              </button>
            </div>
          </form>
        )}
      </div>

      <div className="bg-white rounded-xl border border-slate-200 divide-y divide-slate-100">
        {subscriptions.length === 0 ? (
          <p className="p-6 text-sm text-slate-500 text-center">No subscriptions configured for this agent.</p>
        ) : (
          subscriptions.map((sub) => (
            <div key={sub.id} className="p-4 flex items-center justify-between gap-3">
              <div className="flex items-center gap-3">
                <Badge tone="sky">{sub.subscriptionType}</Badge>
                <div>
                  <p className="font-medium text-sm text-slate-900">{sub.displayValue}</p>
                  <p className="text-xs text-slate-500">
                    Normalized: <code className="font-mono">{sub.normalizedValue}</code> • Min threshold: {sub.minRelevanceThreshold}%
                  </p>
                </div>
              </div>
              <div className="flex items-center gap-2">
                <Badge tone={sub.enabled ? 'emerald' : 'slate'}>{sub.enabled ? 'Enabled' : 'Disabled'}</Badge>
                {isAuthenticated && (
                  <>
                    <button
                      onClick={() => handleToggle(sub)}
                      title="Toggle subscription"
                      className="p-1.5 rounded-lg text-slate-600 hover:bg-slate-100"
                    >
                      {sub.enabled ? <ToggleRight className="h-5 w-5 text-emerald-600" /> : <ToggleLeft className="h-5 w-5" />}
                    </button>
                    <button
                      onClick={() => handleDelete(sub.id)}
                      title="Delete subscription"
                      className="p-1.5 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </>
                )}
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
