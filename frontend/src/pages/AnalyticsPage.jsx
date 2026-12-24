import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, ExternalLink, MousePointerClick, RefreshCw } from 'lucide-react'
import { ResponsiveContainer, AreaChart, Area, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts'
import toast from 'react-hot-toast'
import apiClient from '../api/client'

export default function AnalyticsPage() {
  const { shortCode } = useParams()
  const [days, setDays] = useState(7)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)

  const loadAnalytics = async (rangeDays = days) => {
    setLoading(true)
    try {
      const res = await apiClient.get(`/api/urls/${shortCode}/analytics`, {
        params: { days: rangeDays }
      })
      setData(res.data)
    } catch (err) {
      toast.error(err.response?.data?.message || 'Unable to load analytics')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadAnalytics(days)
  }, [shortCode, days])

  if (loading && !data) {
    return (
      <div className="max-w-6xl mx-auto px-4 py-10">
        <div className="h-64 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
      </div>
    )
  }

  if (!data) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-16 text-center">
        <p className="text-slate-500 mb-4">Analytics unavailable for this link.</p>
        <Link to="/" className="text-indigo-600 font-medium hover:underline">
          Back Home
        </Link>
      </div>
    )
  }

  return (
    <div className="max-w-6xl mx-auto px-4 py-8 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <Link to="/dashboard" className="inline-flex items-center gap-1 text-sm text-indigo-600 dark:text-indigo-400 hover:underline mb-2">
            <ArrowLeft className="w-4 h-4" />
            Back
          </Link>
          <h1 className="text-2xl font-bold">{data.title || `/${data.shortCode}`}</h1>
          <a
            href={data.shortUrl}
            target="_blank"
            rel="noreferrer"
            className="text-sm text-indigo-600 dark:text-indigo-400 hover:underline inline-flex items-center gap-1"
          >
            {data.shortUrl}
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
          <p className="text-xs text-slate-500 dark:text-slate-400 truncate max-w-xl mt-0.5">
            Target: {data.originalUrl}
          </p>
        </div>

        <div className="flex items-center gap-2">
          {[7, 14, 30].map((d) => (
            <button
              key={d}
              onClick={() => setDays(d)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition ${
                days === d
                  ? 'bg-indigo-600 text-white'
                  : 'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700'
              }`}
            >
              {d}D
            </button>
          ))}
          <button
            onClick={() => loadAnalytics(days)}
            className="p-2 rounded-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
            title="Refresh"
          >
            <RefreshCw className="w-4 h-4" />
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard label="Total Clicks" value={data.totalClicks} icon={<MousePointerClick className="w-5 h-5 text-indigo-500" />} />
        <StatCard label="Status" value={data.expired ? 'Expired' : data.active ? 'Active' : 'Disabled'} />
        <StatCard
          label="Expires"
          value={data.expiresAt ? new Date(data.expiresAt).toLocaleString() : 'Never'}
        />
      </div>

      <div className="p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800">
        <h2 className="font-semibold mb-4">Daily Clicks (Last {days} Days)</h2>
        <div className="h-64">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={data.dailyClicks}>
              <CartesianGrid strokeDasharray="3 3" stroke="#33415533" />
              <XAxis dataKey="date" tick={{ fontSize: 12 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
              <Tooltip />
              <Area type="monotone" dataKey="clicks" stroke="#6366f1" fill="#6366f133" strokeWidth={2} />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <BreakdownCard title="Browsers" items={data.browsers} />
        <BreakdownCard title="Operating Systems" items={data.operatingSystems} />
        <BreakdownCard title="Devices" items={data.devices} />
        <BreakdownCard title="Referrers" items={data.referrers} />
      </div>

      <div className="p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 overflow-x-auto">
        <h2 className="font-semibold mb-4">Recent Click Events</h2>
        {data.recentClicks.length === 0 ? (
          <p className="text-sm text-slate-500">No clicks recorded yet. Open your short link to see live async tracking!</p>
        ) : (
          <table className="w-full text-sm text-left">
            <thead className="text-xs uppercase text-slate-500 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-2 pr-4">Time</th>
                <th className="py-2 pr-4">Browser</th>
                <th className="py-2 pr-4">OS</th>
                <th className="py-2 pr-4">Device</th>
                <th className="py-2">Referrer</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {data.recentClicks.map((click, idx) => (
                <tr key={idx}>
                  <td className="py-2 pr-4 whitespace-nowrap">{new Date(click.clickedAt).toLocaleString()}</td>
                  <td className="py-2 pr-4">{click.browser}</td>
                  <td className="py-2 pr-4">{click.os}</td>
                  <td className="py-2 pr-4">{click.deviceType}</td>
                  <td className="py-2">{click.referer}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}

function StatCard({ label, value, icon }) {
  return (
    <div className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex items-center justify-between">
      <div>
        <p className="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">{label}</p>
        <p className="text-xl font-bold mt-1">{value}</p>
      </div>
      {icon}
    </div>
  )
}

function BreakdownCard({ title, items }) {
  return (
    <div className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800">
      <h3 className="font-semibold text-sm mb-3">{title}</h3>
      {items.length === 0 ? (
        <p className="text-xs text-slate-500">No data yet</p>
      ) : (
        <ul className="space-y-2 text-sm">
          {items.map((item) => (
            <li key={item.name} className="flex items-center justify-between">
              <span className="truncate pr-2 text-slate-700 dark:text-slate-300">{item.name}</span>
              <span className="font-semibold text-indigo-600 dark:text-indigo-400">{item.count}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
