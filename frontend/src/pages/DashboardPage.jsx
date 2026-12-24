import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { BarChart3, Copy, ExternalLink, Plus, Search, Trash2, Power } from 'lucide-react'
import toast from 'react-hot-toast'
import apiClient from '../api/client'

export default function DashboardPage() {
  const [urls, setUrls] = useState([])
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)

  const fetchUrls = async (targetPage = page, search = query) => {
    setLoading(true)
    try {
      const { data } = await apiClient.get('/api/urls', {
        params: { page: targetPage, size: 8, query: search || undefined }
      })
      setUrls(data.content)
      setPage(data.page)
      setTotalPages(data.totalPages)
    } catch {
      toast.error('Failed to load links')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchUrls(0, '')
  }, [])

  const handleSearch = (e) => {
    e.preventDefault()
    fetchUrls(0, query)
  }

  const handleToggle = async (shortCode) => {
    try {
      await apiClient.patch(`/api/urls/${shortCode}/toggle`)
      toast.success('Link status updated')
      fetchUrls(page, query)
    } catch {
      toast.error('Failed to update status')
    }
  }

  const handleDelete = async (shortCode) => {
    try {
      await apiClient.delete(`/api/urls/${shortCode}`)
      toast.success('Link deleted')
      fetchUrls(page, query)
    } catch {
      toast.error('Failed to delete link')
    }
  }

  const copyLink = async (shortUrl) => {
    await navigator.clipboard.writeText(shortUrl)
    toast.success('Copied!')
  }

  return (
    <div className="max-w-6xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6">
        <div>
          <h1 className="text-2xl font-bold">Your Short Links</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Track clicks, inspect analytics, toggle active status, or delete links.
          </p>
        </div>
        <Link
          to="/"
          className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl font-medium bg-indigo-600 text-white hover:bg-indigo-700 transition self-start"
        >
          <Plus className="w-4 h-4" />
          New Short Link
        </Link>
      </div>

      <form onSubmit={handleSearch} className="mb-6 flex gap-2">
        <div className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
          <input
            type="text"
            placeholder="Search by code, title, or destination URL..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
          />
        </div>
        <button
          type="submit"
          className="px-4 py-2 rounded-xl text-sm font-medium bg-slate-900 text-white dark:bg-slate-700 hover:opacity-90 transition"
        >
          Search
        </button>
      </form>

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-24 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
          ))}
        </div>
      ) : urls.length === 0 ? (
        <div className="text-center py-14 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl">
          <p className="text-slate-500 dark:text-slate-400 mb-3">No short links found yet.</p>
          <Link to="/" className="text-indigo-600 dark:text-indigo-400 font-medium hover:underline">
            Create your first short link
          </Link>
        </div>
      ) : (
        <div className="space-y-3">
          {urls.map((item) => (
            <div
              key={item.id}
              className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-4"
            >
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2 mb-1">
                  <span className="font-semibold text-base">
                    {item.title || `/${item.shortCode}`}
                  </span>
                  <span
                    className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                      item.expired
                        ? 'bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-300'
                        : item.active
                        ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300'
                        : 'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-400'
                    }`}
                  >
                    {item.expired ? 'Expired' : item.active ? 'Active' : 'Disabled'}
                  </span>
                  <span className="px-2 py-0.5 rounded-full text-xs font-medium bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300">
                    {item.clickCount} clicks
                  </span>
                </div>

                <a
                  href={item.shortUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="text-sm font-medium text-indigo-600 dark:text-indigo-400 hover:underline inline-flex items-center gap-1 break-all"
                >
                  {item.shortUrl}
                  <ExternalLink className="w-3.5 h-3.5 shrink-0" />
                </a>
                <p className="text-xs text-slate-500 dark:text-slate-400 truncate mt-0.5">
                  {item.originalUrl}
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  onClick={() => copyLink(item.shortUrl)}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-medium border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                >
                  <Copy className="w-3.5 h-3.5" />
                  Copy
                </button>
                <Link
                  to={`/analytics/${item.shortCode}`}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-medium bg-indigo-600 text-white hover:bg-indigo-700 transition"
                >
                  <BarChart3 className="w-3.5 h-3.5" />
                  Analytics
                </Link>
                <button
                  onClick={() => handleToggle(item.shortCode)}
                  title="Enable / Disable"
                  className="p-2 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                >
                  <Power className="w-3.5 h-3.5" />
                </button>
                <button
                  onClick={() => handleDelete(item.shortCode)}
                  title="Delete"
                  className="p-2 rounded-lg border border-rose-200 dark:border-rose-900 text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950 transition"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-3 mt-6">
          <button
            disabled={page === 0}
            onClick={() => fetchUrls(page - 1, query)}
            className="px-3 py-1.5 rounded-lg text-sm border border-slate-300 dark:border-slate-700 disabled:opacity-40"
          >
            Previous
          </button>
          <span className="text-sm text-slate-500">
            Page {page + 1} of {totalPages}
          </span>
          <button
            disabled={page + 1 >= totalPages}
            onClick={() => fetchUrls(page + 1, query)}
            className="px-3 py-1.5 rounded-lg text-sm border border-slate-300 dark:border-slate-700 disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
