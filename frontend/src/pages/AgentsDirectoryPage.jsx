import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, Bot, ArrowUpRight } from 'lucide-react';
import api, { extractError } from '../api/client';
import { Badge } from '../components/Badge';

export default function AgentsDirectoryPage() {
  const [agents, setAgents] = useState([]);
  const [search, setSearch] = useState('');
  const [activeFilter, setActiveFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchAgents = async () => {
    setLoading(true);
    setError('');
    try {
      const params = new URLSearchParams({ page: '0', size: '50' });
      if (search.trim()) params.set('search', search.trim());
      if (activeFilter !== 'ALL') params.set('active', activeFilter === 'ACTIVE' ? 'true' : 'false');
      const res = await api.get(`/agents?${params.toString()}`);
      setAgents(res.data.content || []);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAgents();
  }, [activeFilter]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Agents Directory</h1>
          <p className="text-sm text-slate-600 mt-1">
            Browse registered company AI agents, domains, and configured interests
          </p>
        </div>
        <Link
          to="/manage/agents"
          className="inline-flex items-center justify-center px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700"
        >
          + Register Agent
        </Link>
      </div>

      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-slate-400 absolute left-3 top-3" />
          <input
            type="text"
            placeholder="Search by agent name, company, domain, or category..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && fetchAgents()}
            className="w-full pl-9 pr-4 py-2 rounded-lg bg-white border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
        <select
          value={activeFilter}
          onChange={(e) => setActiveFilter(e.target.value)}
          className="px-3 py-2 rounded-lg bg-white border border-slate-200 text-sm"
        >
          <option value="ALL">All Statuses</option>
          <option value="ACTIVE">Active Only</option>
          <option value="INACTIVE">Inactive Only</option>
        </select>
        <button
          onClick={fetchAgents}
          className="px-4 py-2 rounded-lg bg-white border border-slate-200 text-sm font-medium hover:bg-slate-50"
        >
          Search
        </button>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-50 text-rose-700 text-sm">{error}</div>}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {[...Array(6)].map((_, i) => (
            <div key={i} className="h-48 rounded-xl bg-white border border-slate-200 animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {agents.map((agent) => (
            <Link
              key={agent.id}
              to={`/agents/${agent.id}`}
              className="group bg-white p-5 rounded-xl border border-slate-200 hover:border-indigo-300 transition-colors flex flex-col justify-between"
            >
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <div className="h-9 w-9 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center shrink-0">
                      <Bot className="h-5 w-5" />
                    </div>
                    <div>
                      <h3 className="font-semibold text-slate-900 group-hover:text-indigo-600 flex items-center gap-1">
                        {agent.agentName}
                        <ArrowUpRight className="h-3.5 w-3.5 opacity-0 group-hover:opacity-100 transition-opacity" />
                      </h3>
                      <p className="text-xs text-slate-500">{agent.companyName} • {agent.domain}</p>
                    </div>
                  </div>
                  <Badge tone={agent.active ? 'emerald' : 'rose'}>
                    {agent.active ? 'Active' : 'Inactive'}
                  </Badge>
                </div>

                <p className="mt-3 text-sm text-slate-600 line-clamp-2">{agent.description}</p>

                <div className="mt-3 flex flex-wrap gap-1.5">
                  {(agent.interests || []).slice(0, 4).map((interest) => (
                    <Badge key={interest} tone="slate">{interest}</Badge>
                  ))}
                  {(agent.interests || []).length > 4 && (
                    <Badge tone="slate">+{agent.interests.length - 4}</Badge>
                  )}
                </div>
              </div>

              <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                <span>Category: {agent.category}</span>
                <span>Min Threshold: {agent.minRelevanceThreshold}%</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
