import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Copy, Check, ExternalLink, BarChart3, Zap, ShieldCheck, Database, Activity } from 'lucide-react'
import toast from 'react-hot-toast'
import apiClient from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function HomePage() {
  const { user } = useAuth()
  const [originalUrl, setOriginalUrl] = useState('')
  const [title, setTitle] = useState('')
  const [customAlias, setCustomAlias] = useState('')
  const [ttlHours, setTtlHours] = useState('')
  const [loading, setLoading] = useState(false)
  const [result, setResult] = useState(null)
  const [copied, setCopied] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    try {
      const payload = {
        originalUrl: originalUrl.trim(),
        title: title.trim() || undefined,
        customAlias: customAlias.trim() || undefined,
        ttlHours: ttlHours ? Number(ttlHours) : undefined
      }
      const { data } = await apiClient.post('/api/urls', payload)
      setResult(data)
      setOriginalUrl('')
      setTitle('')
      setCustomAlias('')
      setTtlHours('')
      toast.success('Short link created!')
    } catch (err) {
      const msg =
        err.response?.data?.fieldErrors
          ? Object.values(err.response.data.fieldErrors)[0]
          : err.response?.data?.message || 'Failed to shorten URL'
      toast.error(msg)
    } finally {
      setLoading(false)
    }
  }

  const copyShortUrl = async (url) => {
    await navigator.clipboard.writeText(url)
    setCopied(true)
    toast.success('Copied to clipboard!')
    setTimeout(() => setCopied(false), 1800)
  }

  return (
    <div className="max-w-5xl mx-auto px-4 py-12">
      <div className="text-center mb-10">
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300 mb-4">
          <Zap className="w-3.5 h-3.5" />
          Spring Boot 3 • Redis Cache-Aside • Bucket4j Rate Limiter
        </span>
        <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight mb-4">
          Shorten Links. Track Every Click.
        </h1>
        <p className="text-slate-600 dark:text-slate-400 max-w-2xl mx-auto text-lg">
          Distributed URL shortener powered by Base62 collision-free codes, Redis sub-millisecond redirects,
          token-bucket rate limiting, and async click analytics.
        </p>
      </div>

      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl shadow-sm p-6 sm:p-8 mb-8">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1.5">Destination Long URL</label>
            <input
              type="url"
              required
              placeholder="https://github.com/Anmolshukla7/pulseurl"
              value={originalUrl}
              onChange={(e) => setOriginalUrl(e.target.value)}
              className="w-full px-4 py-3 rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1.5">Label / Title (Optional)</label>
              <input
                type="text"
                maxLength={120}
                placeholder="e.g. Portfolio Repo"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
              />
            </div>

            <div>
              <label className="block text-sm font-medium mb-1.5">Custom Alias (Optional)</label>
              <input
                type="text"
                maxLength={32}
                placeholder="e.g. my-resume"
                value={customAlias}
                onChange={(e) => setCustomAlias(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
              />
            </div>

            <div>
              <label className="block text-sm font-medium mb-1.5">Expiration TTL</label>
              <select
                value={ttlHours}
                onChange={(e) => setTtlHours(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
              >
                <option value="">No expiration</option>
                <option value="1">1 Hour</option>
                <option value="24">24 Hours</option>
                <option value="168">7 Days</option>
                <option value="720">30 Days</option>
              </select>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
            <p className="text-xs text-slate-500 dark:text-slate-400">
              {user
                ? 'Saved to your Dashboard with full link controls.'
                : 'Tip: Sign in to save, search, disable, or delete links from your Dashboard.'}
            </p>
            <button
              type="submit"
              disabled={loading}
              className="px-6 py-2.5 rounded-xl font-semibold bg-indigo-600 text-white hover:bg-indigo-700 disabled:opacity-60 transition"
            >
              {loading ? 'Shortening...' : 'Shorten URL'}
            </button>
          </div>
        </form>

        {result && (
          <div className="mt-6 p-4 rounded-xl bg-indigo-50/70 dark:bg-indigo-950/50 border border-indigo-200 dark:border-indigo-800 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="min-w-0">
              <p className="text-xs font-semibold uppercase tracking-wider text-indigo-600 dark:text-indigo-400 mb-1">
                Ready to share
              </p>
              <a
                href={result.shortUrl}
                target="_blank"
                rel="noreferrer"
                className="text-lg font-bold text-slate-900 dark:text-white hover:underline break-all inline-flex items-center gap-1.5"
              >
                {result.shortUrl}
                <ExternalLink className="w-4 h-4 shrink-0" />
              </a>
              <p className="text-xs text-slate-500 dark:text-slate-400 truncate mt-0.5">
                Target: {result.originalUrl}
              </p>
            </div>

            <div className="flex items-center gap-2 shrink-0">
              <button
                onClick={() => copyShortUrl(result.shortUrl)}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-sm font-medium bg-white dark:bg-slate-800 border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-700 transition"
              >
                {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Copy className="w-4 h-4" />}
                {copied ? 'Copied' : 'Copy'}
              </button>
              <Link
                to={`/analytics/${result.shortCode}`}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-sm font-medium bg-indigo-600 text-white hover:bg-indigo-700 transition"
              >
                <BarChart3 className="w-4 h-4" />
                Analytics
              </Link>
            </div>
          </div>
        )}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <FeatureCard
          icon={<Zap className="w-5 h-5 text-indigo-500" />}
          title="Base62 Encoding"
          desc="Collision-free short codes generated from database IDs, plus custom alias & TTL support."
        />
        <FeatureCard
          icon={<Database className="w-5 h-5 text-emerald-500" />}
          title="Redis Cache-Aside"
          desc="Low-latency redirects served directly from Redis RAM with automatic TTL eviction."
        />
        <FeatureCard
          icon={<ShieldCheck className="w-5 h-5 text-amber-500" />}
          title="Bucket4j Rate Limit"
          desc="Distributed token-bucket protection per IP/user returning HTTP 429 on traffic bursts."
        />
        <FeatureCard
          icon={<Activity className="w-5 h-5 text-rose-500" />}
          title="Async Click Analytics"
          desc="Non-blocking @Async tracking for daily trends, browsers, OS, devices, and referrers."
        />
      </div>
    </div>
  )
}

function FeatureCard({ icon, title, desc }) {
  return (
    <div className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800">
      <div className="w-9 h-9 rounded-lg bg-slate-100 dark:bg-slate-800 flex items-center justify-center mb-3">
        {icon}
      </div>
      <h3 className="font-semibold mb-1">{title}</h3>
      <p className="text-sm text-slate-600 dark:text-slate-400">{desc}</p>
    </div>
  )
}
