import { useCallback, useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowUpRight, Bell, CalendarDays, Check, ChevronDown, ChevronLeft, ChevronRight, CircleAlert, CircleCheck, CircleHelp, Clock3, Copy, FileText, FolderOpen, LayoutDashboard, LogOut, Menu, MessageCircle, MoreHorizontal, Search, Send, Settings2, Sparkles, Trash2, Users, X } from 'lucide-react'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { apiRequest, clearSession, getSession } from '../lib/api'
import Brand from '../components/Brand'
import DashboardOverview from './DashboardOverview'

const markdownComponents = {
  p: ({ children }) => <p className="mb-2 last:mb-0">{children}</p>,
  h1: ({ children }) => <h1 className="mb-2 mt-3 text-sm font-semibold">{children}</h1>,
  h2: ({ children }) => <h2 className="mb-2 mt-3 text-sm font-semibold">{children}</h2>,
  h3: ({ children }) => <h3 className="mb-1 mt-2 text-xs font-semibold">{children}</h3>,
  ul: ({ children }) => <ul className="my-2 list-disc space-y-1 pl-5">{children}</ul>,
  ol: ({ children }) => <ol className="my-2 list-decimal space-y-1 pl-5">{children}</ol>,
  li: ({ children }) => <li className="pl-0.5">{children}</li>,
  a: ({ children, href }) => <a href={href} className="text-[#1c6b54] underline underline-offset-2">{children}</a>,
  blockquote: ({ children }) => <blockquote className="my-2 border-l-2 border-[#d6e0d9] pl-3 italic text-[#66756b]">{children}</blockquote>,
  pre: ({ children }) => <pre className="my-2 overflow-x-auto rounded-md bg-[#f3f5f3] p-2 text-[11px]">{children}</pre>,
  code: ({ children }) => <code className="rounded bg-[#f3f5f3] px-1 py-0.5 font-mono text-[11px]">{children}</code>,
  table: ({ children }) => <div className="my-2 overflow-x-auto"><table className="min-w-full border-collapse text-left text-[11px]">{children}</table></div>,
  th: ({ children }) => <th className="border border-[#e3e8e8] bg-[#f6f8f6] px-2 py-1 font-semibold">{children}</th>,
  td: ({ children }) => <td className="border border-[#e3e8e8] px-2 py-1">{children}</td>,
  hr: () => <hr className="my-3 border-[#e3e8e8]" />,
}

function MarkdownText({ text, className = '' }) {
  return <div className={`break-words ${className}`}>
    <ReactMarkdown remarkPlugins={[remarkGfm]} components={markdownComponents}>{text || ''}</ReactMarkdown>
  </div>
}

const sections = {
  overview: { label: 'Overview', icon: LayoutDashboard },
  knowledge: { label: 'Knowledge base', icon: FolderOpen, count: true },
  assistant: { label: 'AI assistant', icon: Sparkles },
  conversations: { label: 'Conversations', icon: MessageCircle },
  settings: { label: 'Settings', icon: Settings2 },
  team: { label: 'Team members', icon: Users },
}
const sectionLinks = ['overview', 'knowledge', 'assistant', 'conversations']
const documentColor = {
  PDF: 'bg-rose-50 text-rose-600',
  DOCX: 'bg-blue-50 text-blue-600',
  TXT: 'bg-emerald-50 text-emerald-700',
}

function mapDocument(document) {
  return {
    id: document.id,
    name: document.fileName,
    kind: document.fileType,
    size: `${(document.sizeBytes / 1024 / 1024).toFixed(1)} MB`,
    updated: new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(document.createdAt)),
    color: documentColor[document.fileType] || 'bg-amber-50 text-amber-700',
    status: document.status.charAt(0) + document.status.slice(1).toLowerCase(),
  }
}

function mapConversation(conversation) {
  return {
    id: conversation.sessionId,
    visitor: 'Visitor',
    startedAt: conversation.startedAt,
    messageCount: conversation.messageCount,
    messages: [{
      speaker: 'visitor',
      text: conversation.firstQuestion,
      time: conversation.startedAt,
      answered: conversation.answered,
    }],
  }
}

function formatConversationTime(value) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}

function conversationDateKey(value) {
  const date = new Date(value)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function ConversationView({ filter, setFilter, onOpenKnowledge }) {
  const [conversations, setConversations] = useState([])
  const [isLoadingConversations, setIsLoadingConversations] = useState(true)
  const [conversationError, setConversationError] = useState('')
  const [query, setQuery] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [page, setPage] = useState(1)
  const [selectedConversationId, setSelectedConversationId] = useState('')
  const [selectedConversationDetail, setSelectedConversationDetail] = useState(null)
  const [detailError, setDetailError] = useState({ sessionId: '', message: '' })
  const pageSize = 5

  useEffect(() => {
    let active = true
    apiRequest('/chat/conversation?page=0&size=100')
      .then((pageResponse) => {
        if (active) setConversations((pageResponse.content || []).map(mapConversation))
      })
      .catch((error) => {
        if (active) setConversationError(error instanceof Error ? error.message : 'Could not load conversations.')
      })
      .finally(() => { if (active) setIsLoadingConversations(false) })
    return () => { active = false }
  }, [])

  const selectedConversation = conversations.find((item) => item.id === selectedConversationId)
  useEffect(() => {
    if (!selectedConversationId) return
    let active = true
    apiRequest(`/chat/conversation/${selectedConversationId}`)
      .then((detail) => { if (active) setSelectedConversationDetail(detail) })
      .catch((error) => {
        if (active) setDetailError({
          sessionId: selectedConversationId,
          message: error instanceof Error ? error.message : 'Could not load this conversation.',
        })
      })
    return () => { active = false }
  }, [selectedConversationId])

  const currentDetail = selectedConversationDetail?.sessionId === selectedConversationId
    ? selectedConversationDetail
    : null
  const currentDetailError = detailError.sessionId === selectedConversationId ? detailError.message : ''
  const detailMessages = currentDetail?.messages.flatMap((message) => [
    { speaker: 'visitor', text: message.question, time: message.createdAt, answered: message.answered },
    ...(message.answer ? [{
      speaker: 'assistant',
      text: message.answer,
      time: message.createdAt,
      sources: message.sources?.map((source) => source.fileName) || [],
    }] : []),
  ])
  const filteredConversations = conversations.filter((conversation) => {
    const hasUnanswered = conversation.messages.some((message) => message.speaker === 'visitor' && !message.answered)
    const questionMatches = conversation.messages.some((message) => message.speaker === 'visitor' && message.text.toLowerCase().includes(query.toLowerCase()))
    const conversationDate = conversationDateKey(conversation.startedAt)
    return (filter === 'all' || hasUnanswered)
      && questionMatches
      && (!startDate || conversationDate >= startDate)
      && (!endDate || conversationDate <= endDate)
  })
  const pageCount = Math.max(1, Math.ceil(filteredConversations.length / pageSize))
  const visibleConversations = filteredConversations.slice((page - 1) * pageSize, page * pageSize)

  if (selectedConversation) {
    return <section className="mt-6 overflow-hidden rounded-xl border border-[#e8ede8] bg-white">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#edf0ed] px-5 py-4">
        <div className="flex items-center gap-3">
          <button onClick={() => setSelectedConversationId('')} aria-label="Back to conversations" className="rounded-lg p-2 text-[#65736a] hover:bg-[#f3f6f3]"><ArrowLeft size={16} /></button>
          <div><h2 className="text-sm font-semibold text-[#314037]">{selectedConversation.messages.find((message) => message.speaker === 'visitor')?.text}</h2><p className="mt-1 text-xs text-[#8a958e]">{selectedConversation.visitor} · {formatConversationTime(selectedConversation.startedAt)} · {currentDetail?.messages.length ?? selectedConversation.messages.length} messages</p></div>
        </div>
        {selectedConversation.messages.some((message) => message.speaker === 'visitor' && !message.answered)
          ? <span className="inline-flex items-center gap-1.5 rounded-full bg-[#fff4e5] px-2.5 py-1 text-[11px] font-medium text-[#a47432]"><CircleAlert size={13} /> Needs attention</span>
          : <span className="inline-flex items-center gap-1.5 rounded-full bg-[#edf6ee] px-2.5 py-1 text-[11px] font-medium text-[#50805c]"><CircleCheck size={13} /> All answered</span>}
      </div>
      <div className="space-y-5 px-5 py-6 sm:px-8">
        {currentDetailError && <p role="alert" className="rounded-lg bg-[#fff7f6] px-3 py-2 text-xs text-[#a3443c]">{currentDetailError}</p>}
        {!currentDetail && !currentDetailError && <p role="status" className="text-xs text-[#8a958e]">Loading conversation…</p>}
        {(detailMessages || []).map((message, index) => <article key={`${selectedConversation.id}-${index}`} className={`max-w-3xl ${message.speaker === 'assistant' ? 'ml-0 sm:ml-10' : 'mr-0 sm:mr-10'}`}>
          <div className="mb-1.5 flex items-center justify-between gap-3"><span className="text-[11px] font-semibold text-[#647168]">{message.speaker === 'visitor' ? selectedConversation.visitor : 'AskDocs assistant'}</span><time className="inline-flex shrink-0 items-center gap-1 text-[10px] text-[#9aa49d]"><Clock3 size={11} />{formatConversationTime(message.time)}</time></div>
          <div className={`rounded-xl border px-4 py-3 text-sm leading-6 ${message.speaker === 'visitor' ? 'border-[#e7ece8] bg-[#fafbfa] text-[#435148]' : 'border-[#e0ece2] bg-[#f3f8f3] text-[#405548]'}`}>
            {message.speaker === 'assistant'
              ? <MarkdownText text={message.text} />
              : <p>{message.text}</p>}
            {message.speaker === 'visitor' && !message.answered && <span className="mt-2 inline-flex rounded-full bg-[#fff0e8] px-2 py-0.5 text-[10px] font-semibold text-[#a45c3e]">Unanswered</span>}
            {message.speaker === 'assistant' && message.sources?.length > 0 && <div className="mt-3 flex flex-wrap gap-1.5">{message.sources.map((source) => <span key={source} className="inline-flex items-center gap-1 rounded-full border border-[#dfe8df] bg-white px-2 py-1 text-[10px] font-medium text-[#65766a]"><FileText size={10} />{source}</span>)}</div>}
          </div>
          {message.speaker === 'visitor' && !message.answered && <button onClick={onOpenKnowledge} className="mt-2 text-left text-xs font-medium text-[#347653] hover:underline">Add a document covering this →</button>}
        </article>)}
      </div>
    </section>
  }

  return <section className="mt-6 overflow-hidden rounded-xl border border-[#e8ede8] bg-white">
    <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#edf0ed] px-5 py-4">
      <div><h2 className="text-sm font-semibold text-[#314037]">{filter === 'unanswered' ? 'Unanswered questions' : 'Visitor conversations'}</h2><p className="mt-1 text-xs text-[#8a958e]">{conversations.length} sessions · one row per visitor session</p></div>
      <label className="flex w-full max-w-xs items-center gap-2 rounded-lg border border-[#e4eae5] px-3 py-2 text-[#8a958e]"><Search size={14} /><input value={query} onChange={(event) => { setQuery(event.target.value); setPage(1) }} placeholder="Search questions" className="w-full bg-transparent text-xs text-[#34443a] outline-none placeholder:text-[#a3ada6]" /></label>
    </div>
    <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#edf0ed] px-5 py-3">
      <div className="flex flex-wrap gap-1 rounded-lg bg-[#f5f7f5] p-1">
        {[['all', 'All'], ['needs-attention', 'Needs attention']].map(([value, label]) => <button key={value} onClick={() => { setFilter(value); setPage(1) }} className={`rounded-md px-3 py-1.5 text-[11px] font-medium ${filter === value ? 'bg-white text-[#286b4f] shadow-sm' : 'text-[#758078] hover:text-[#40504a]'}`}>{label}</button>)}
      </div>
      <div className="flex flex-wrap items-center gap-2 text-[11px] text-[#7d8981]"><CalendarDays size={14} /><label>From <input type="date" value={startDate} max={endDate || undefined} onChange={(event) => { setStartDate(event.target.value); setPage(1) }} className="ml-1 rounded-md border border-[#e4eae5] bg-white px-2 py-1.5 text-[#526158]" /></label><label>To <input type="date" value={endDate} min={startDate || undefined} onChange={(event) => { setEndDate(event.target.value); setPage(1) }} className="ml-1 rounded-md border border-[#e4eae5] bg-white px-2 py-1.5 text-[#526158]" /></label></div>
    </div>
    {conversationError && <p role="alert" className="border-b border-[#f1d8d5] bg-[#fff7f6] px-5 py-3 text-xs text-[#a3443c]">{conversationError}</p>}
    <div className="divide-y divide-[#f0f2f0]">
      {isLoadingConversations && <p role="status" className="px-5 py-12 text-center text-xs text-[#8a958e]">Loading conversations…</p>}
      {visibleConversations.map((conversation) => {
        const firstQuestion = filter === 'unanswered'
          ? conversation.messages.find((message) => message.speaker === 'visitor' && !message.answered)
          : conversation.messages.find((message) => message.speaker === 'visitor')
        const hasUnanswered = conversation.messages.some((message) => message.speaker === 'visitor' && !message.answered)
        return <button key={conversation.id} onClick={() => setSelectedConversationId(conversation.id)} className="flex w-full flex-wrap items-center justify-between gap-3 px-5 py-4 text-left transition hover:bg-[#fafcfa]">
          <span className="min-w-0 flex-1"><span className="block truncate text-sm font-medium text-[#3d4d43]">{firstQuestion?.text}</span><span className="mt-1 block text-[11px] text-[#929c95]">{conversation.visitor} · {formatConversationTime(conversation.startedAt)}</span></span>
          <span className="text-xs text-[#77847c]">{conversation.messageCount} messages</span>
          <span className={`shrink-0 rounded-full px-2.5 py-1 text-[10px] font-medium ${hasUnanswered ? 'bg-[#fff4e5] text-[#a47432]' : 'bg-[#edf6ee] text-[#50805c]'}`}>{hasUnanswered ? 'Needs attention' : 'All answered'}</span>
        </button>
      })}
      {!isLoadingConversations && !conversationError && visibleConversations.length === 0 && <p className="px-5 py-12 text-center text-xs text-[#8a958e]">No conversations match these filters.</p>}
    </div>
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#edf0ed] px-5 py-3"><p className="text-[11px] text-[#8a958e]">Showing {filteredConversations.length ? (page - 1) * pageSize + 1 : 0}–{Math.min(page * pageSize, filteredConversations.length)} of {filteredConversations.length}</p><div className="flex items-center gap-2"><button disabled={page === 1} onClick={() => setPage((current) => Math.max(1, current - 1))} className="inline-flex items-center gap-1 rounded-md border border-[#e4eae5] px-2.5 py-1.5 text-[11px] text-[#526158] disabled:opacity-40"><ChevronLeft size={13} />Previous</button><span className="text-[11px] text-[#7d8981]">Page {page} of {pageCount}</span><button disabled={page >= pageCount} onClick={() => setPage((current) => Math.min(pageCount, current + 1))} className="inline-flex items-center gap-1 rounded-md border border-[#e4eae5] px-2.5 py-1.5 text-[11px] text-[#526158] disabled:opacity-40">Next<ChevronRight size={13} /></button></div></div>
  </section>
}

function CopyButton({ value, label }) {
  const [copied, setCopied] = useState(false)
  const [error, setError] = useState('')

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(value)
      setCopied(true)
      setError('')
      window.setTimeout(() => setCopied(false), 1800)
    } catch {
      setError('Clipboard access is unavailable. Copy the text manually.')
    }
  }

  return <span className="inline-flex flex-col items-start gap-1">
    <button onClick={copy} className="inline-flex items-center gap-1.5 rounded-lg border border-[#e4eae5] px-3 py-2 text-xs font-medium text-[#526158] transition hover:bg-[#f6f8f6]">{copied ? <Check size={13} /> : <Copy size={13} />}{copied ? 'Copied' : label}</button>
    {error && <span role="alert" className="text-[10px] text-[#a3443c]">{error}</span>}
  </span>
}

function AssistantSetup({ company, totalDocsCount = 0 }) {
  const [savedWebsites, setSavedWebsites] = useState(company?.allowedOrigin || [])
  const [websites, setWebsites] = useState(savedWebsites)
  const [websiteInput, setWebsiteInput] = useState('')
  const [websiteError, setWebsiteError] = useState('')
  const assistantName = company?.companyName ? `${company.companyName} assistant` : 'AskDocs assistant'
  const accentColor = '#0F5F57'
  const [showEmbedSnippet, setShowEmbedSnippet] = useState(false)
  const [embedSnippet, setEmbedSnippet] = useState('')
  const [showAssistantTest, setShowAssistantTest] = useState(false)
  const [question, setQuestion] = useState('')
  const [chatSessionId, setChatSessionId] = useState('')
  const [chatError, setChatError] = useState('')
  const [chatMessages, setChatMessages] = useState([
    { role: 'assistant', text: 'Hi! Ask a question to preview how your assistant might respond.', sources: [], answered: true },
  ])
  const [isSending, setIsSending] = useState(false)
  const publicKey = company?.publicKey || ''

  const addWebsite = (event) => {
    event.preventDefault()
    setWebsiteError('')
    const rawValue = websiteInput.trim()
    if (!rawValue) return

    let url
    try {
      url = new URL(rawValue.includes('://') ? rawValue : `https://${rawValue}`)
    } catch {
      setWebsiteError('Enter a valid website address, such as shop.example.com.')
      return
    }
    const isIpv4 = /^(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3}$/.test(url.hostname)
    const secureOrigin = url.protocol === 'https:'
    const localDevelopmentOrigin =
      url.protocol === 'http:' &&
      (url.hostname === 'localhost' || isIpv4) &&
      Boolean(url.port)

    if (
      (!secureOrigin && !localDevelopmentOrigin) ||
      !url.hostname ||
      url.username ||
      url.password ||
      (url.pathname !== '/' && url.pathname !== '') ||
      url.search ||
      url.hash
    ) {
      setWebsiteError('Enter an HTTPS website origin, or http://localhost or an IP address with a port, without a path.')
      return
    }

    const origin = url.origin.toLowerCase()
    setWebsites((current) => current.includes(origin) ? current : [...current, origin])
    setWebsiteInput('')
  }

  const removeWebsite = (websiteToRemove) => {
    setWebsites((current) => current.filter((website) => website !== websiteToRemove))
  }

  const updateWebsites = async () => {
    setWebsiteError('')
    try {
      const updatedOrigins = await apiRequest('/company/allowed-origins', {
        method: 'PATCH',
        body: { allowedOrigins: websites },
      })
      setSavedWebsites(updatedOrigins)
      setWebsites(updatedOrigins)
      if (!updatedOrigins.length) setShowEmbedSnippet(false)
    } catch (error) {
      setWebsiteError(error instanceof Error ? error.message : 'Could not save allowed websites.')
    }
  }

  const toggleEmbedSnippet = async () => {
    if (showEmbedSnippet) {
      setShowEmbedSnippet(false)
      return
    }
    setWebsiteError('')
    try {
      setEmbedSnippet(await apiRequest('/company/embed-snippet'))
      setShowEmbedSnippet(true)
    } catch (error) {
      setWebsiteError(error instanceof Error ? error.message : 'Could not load the embed script.')
    }
  }

  const submitQuestion = async (event) => {
    event.preventDefault()
    const prompt = question.trim()
    if (!prompt || isSending) return

    setQuestion('')
    setIsSending(true)
    setChatError('')
    setChatMessages((current) => [...current, { role: 'user', text: prompt }])
    try {
      const response = await apiRequest('/chat/test-message', {
        method: 'POST',
        body: { question: prompt, sessionId: chatSessionId || null },
      })
      setChatSessionId(response.sessionId)
      setChatMessages((current) => [...current, {
        role: 'assistant',
        text: response.answer,
        sources: response.sources?.map((source) => source.fileName) || [],
        answered: response.answered,
      }])
    } catch (error) {
      setChatError(error instanceof Error ? error.message : 'Could not get an assistant response.')
    } finally {
      setIsSending(false)
    }
  }

  return <div className="mt-6 grid gap-5 xl:grid-cols-2">
    <section className="rounded-xl border border-[#e8ede8] bg-white p-5 sm:p-7">
      <div><h2 className="text-sm font-semibold text-[#314037]">Install your assistant</h2><p className="mt-1 text-xs leading-5 text-[#8a958e]">Set up the widget for your website. The key is public and is not a secret.</p></div>
      <div className="mt-6 space-y-6">
        <div><p className="text-xs font-semibold text-[#526158]">Public key</p><div className="mt-2 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-[#e4eae5] bg-[#fafbfa] p-3"><code className="text-sm text-[#435148]">{publicKey ? `***${publicKey.slice(-6)}` : 'Loading public key…'}</code>{publicKey && <CopyButton value={publicKey} label="Copy key" />}</div><p className="mt-1.5 text-[10px] text-[#929c95]">This public identifier is safe to include in your website.</p></div>
        <div><p className="text-xs font-semibold text-[#526158]">Allowed websites</p><form onSubmit={addWebsite} className="mt-2 flex flex-wrap gap-2"><input value={websiteInput} onChange={(event) => setWebsiteInput(event.target.value)} placeholder="shop.example.com" className="min-w-[180px] flex-1 rounded-lg border border-[#e4eae5] px-3 py-2 text-xs text-[#34443a] outline-none focus:border-[#70a88a]" /><button className="rounded-lg border border-[#e4eae5] px-3 py-2 text-xs font-medium text-[#526158] hover:bg-[#f6f8f6]">Add website</button></form>{websiteError && <p role="alert" className="mt-2 text-xs text-[#a3443c]">{websiteError}</p>}<div className="mt-3 flex flex-wrap gap-2">{websites.map((website) => <span key={website} className="inline-flex items-center gap-1 rounded-full bg-[#edf5ee] py-1 pl-2.5 pr-1 text-[11px] text-[#397c59]">{website}<button type="button" aria-label={`Remove ${website}`} onClick={() => removeWebsite(website)} className="grid size-5 place-items-center rounded-full text-[#64836e] hover:bg-[#dcebdd] hover:text-[#a14d45]"><X size={12} /></button></span>)}</div><button onClick={updateWebsites} disabled={savedWebsites.length === websites.length && websites.every((website, index) => website === savedWebsites[index])} className="mt-3 rounded-lg bg-[#1c6b54] px-3 py-2 text-xs font-semibold text-white transition hover:bg-[#165943] disabled:cursor-not-allowed disabled:opacity-50">Update allowed websites</button></div>
        <div><p className="text-xs font-semibold text-[#526158]">Embed script</p><button type="button" aria-expanded={showEmbedSnippet} disabled={!savedWebsites.length} onClick={toggleEmbedSnippet} className="mt-2 rounded-lg border border-[#e4eae5] px-3 py-2 text-xs font-medium text-[#526158] transition hover:bg-[#f6f8f6] disabled:cursor-not-allowed disabled:opacity-50">{showEmbedSnippet ? 'Hide embed script' : 'Load embed script'}</button>{showEmbedSnippet && <div className="mt-2 flex flex-wrap items-start justify-between gap-3 rounded-lg border border-[#e4eae5] bg-[#fafbfa] p-3"><code className="min-w-0 flex-1 break-all text-[11px] leading-5 text-[#526158]">{embedSnippet}</code><CopyButton value={embedSnippet} label="Copy script" /></div>}</div>
        <p className={`rounded-lg px-3 py-2.5 text-xs font-medium ${savedWebsites.length ? 'bg-[#edf6ee] text-[#50805c]' : 'bg-[#fff4e5] text-[#a47432]'}`}>{savedWebsites.length ? 'Ready' : 'Set your website address first'}</p>
      </div>
    </section>

    <div className="space-y-5">
      <section className="rounded-xl border border-[#e8ede8] bg-white p-5 sm:p-7">
        <h2 className="text-sm font-semibold text-[#314037]">Widget branding</h2>
        <p className="mt-1 text-xs text-[#8a958e]">Preview how the assistant appears to visitors.</p>
        {/* <div className="mt-5 grid gap-4 sm:grid-cols-[1fr_auto]">
          <label className="text-xs font-medium text-[#526158]">
            Assistant name
            <input 
            value={assistantName} 
            onChange={(event) => setAssistantName(event.target.value)} 
            className="mt-2 w-full rounded-lg border border-[#e4eae5] px-3 py-2.5 text-sm text-[#435148] outline-none focus:border-[#70a88a]" />
          </label>
          <label className="text-xs font-medium text-[#526158]">Brand color
            <input aria-label="Widget brand color" type="color" value={accentColor} 
            onChange={(event) => setAccentColor(event.target.value)} 
            className="mt-2 block h-10 w-16 cursor-pointer rounded-lg border border-[#e4eae5] bg-white p-1" />
          </label>
        </div> */}
        <button type="button" disabled={!assistantName.trim() || totalDocsCount === 0} onClick={() => setShowAssistantTest((shown) => !shown)}
          className="mt-5 rounded-lg bg-[#1c6b54] px-3.5 py-2.5 text-xs font-semibold text-white transition hover:bg-[#165943] disabled:cursor-not-allowed disabled:opacity-50">{showAssistantTest ? 'Hide test chat' : 'Test your assistant'}</button></section>
      {showAssistantTest && <section className="flex h-[470px] flex-col overflow-hidden rounded-xl border border-[#e8ede8] bg-white">
        <div className="flex items-center justify-between px-4 py-3.5 text-white" style={{ backgroundColor: accentColor }}><div><h2 className="text-sm font-semibold">{assistantName || 'AskDocs assistant'}</h2><p className="mt-0.5 text-[10px] text-white/75">Live assistant test</p></div><MessageCircle size={18} /></div>
        <div className="flex-1 space-y-3 overflow-y-auto bg-[#f6f8f8] p-4" aria-live="polite">
          {chatMessages.map((message, index) => <div key={`${message.role}-${index}`} className={`max-w-[88%] ${message.role === 'user' ? 'ml-auto' : ''}`}>
            {message.role === 'user'
              ? <p className="whitespace-pre-wrap break-words rounded-xl rounded-br-sm px-3 py-2.5 text-xs leading-5 text-white" style={{ backgroundColor: accentColor }}>{message.text}</p>
              : <MarkdownText text={message.text} className="rounded-xl rounded-bl-sm border border-[#e3e8e8] bg-white px-3 py-2.5 text-xs leading-5 text-[#435148]" />}
            {message.role === 'assistant' && message.answered === false && <span className="mt-1 inline-block rounded-full bg-[#eceeee] px-2 py-0.5 text-[10px] text-[#666]">No matching source</span>}
            {message.sources?.length > 0 && <div className="mt-1 flex flex-wrap gap-1">{message.sources.map((source) => <span key={source} className="rounded-full bg-[#e3f1ef] px-2 py-0.5 text-[10px] text-[#0F5F57]">{source}</span>)}</div>}
          </div>)}
          {isSending && <p className="w-fit rounded-xl border border-[#e3e8e8] bg-white px-3 py-2 text-xs text-[#758078]">Looking through your documents…</p>}
        </div>
        {chatError && <p role="alert" className="border-t border-[#f1d8d5] bg-[#fff7f6] px-4 py-2 text-xs text-[#a3443c]">{chatError}</p>}
        <form onSubmit={submitQuestion} className="flex gap-2 border-t border-[#e3e8e8] bg-white p-3"><input maxLength={500} value={question} onChange={(event) => setQuestion(event.target.value)} placeholder="Type your question…" className="min-w-0 flex-1 rounded-lg border border-[#cfd8d8] px-3 py-2 text-sm outline-none focus:border-[#0F5F57]" /><button disabled={!question.trim() || isSending} aria-label="Send question" className="rounded-lg px-3 text-white disabled:opacity-50" style={{ backgroundColor: accentColor }}><Send size={15} /></button></form>
        <p className="border-t border-[#edf0ed] px-4 py-2 text-[10px] text-[#8a958e]">Test messages do not appear in your dashboard metrics or conversations.</p>
      </section>}
    </div>
  </div>
}

function KnowledgeSection({ onDocumentsChanged }) {
  const [documents, setDocuments] = useState([])
  const [search, setSearch] = useState('')
  const [documentStatus, setDocumentStatus] = useState('All statuses')
  const [documentPage, setDocumentPage] = useState(1)
  const [openDocumentMenu, setOpenDocumentMenu] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const fileInput = useRef(null)
  const documentsPerPage = 3

  const fetchDocuments = useCallback(async () => {
    const pageResponse = await apiRequest('/document?page=0&size=100')
    return (pageResponse.content || []).map(mapDocument)
  }, [])

  const refreshDocuments = useCallback(async () => {
    setIsLoading(true)
    setError('')
    try {
      setDocuments(await fetchDocuments())
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not load documents.')
    } finally {
      setIsLoading(false)
    }
  }, [fetchDocuments])

  useEffect(() => {
    let active = true
    fetchDocuments()
      .then((loadedDocuments) => { if (active) setDocuments(loadedDocuments) })
      .catch((requestError) => {
        if (active) setError(requestError instanceof Error ? requestError.message : 'Could not load documents.')
      })
      .finally(() => { if (active) setIsLoading(false) })
    return () => { active = false }
  }, [fetchDocuments])

  const onFilesSelected = async (event) => {
    const input = event.currentTarget
    const files = Array.from(input.files || [])
    if (!files.length) {
      input.value = ''
      return
    }
    setError('')
    const results = await Promise.allSettled(files.map((file) => {
      const body = new FormData()
      body.append('file', file)
      return apiRequest('/document', { method: 'POST', body })
    }))
    const hasUploaded = results.some((result) => result.status === 'fulfilled')
    if (hasUploaded) {
      await refreshDocuments()
      onDocumentsChanged()
    }
    const failedUpload = results.find((result) => result.status === 'rejected')
    if (failedUpload?.status === 'rejected') {
      setError(failedUpload.reason instanceof Error ? failedUpload.reason.message : 'Could not upload the selected document(s).')
    }
    input.value = ''
  }

  const onDeleteDocument = async (document) => {
    setError('')
    try {
      await apiRequest(`/document/${document.id}`, { method: 'DELETE' })
      await refreshDocuments()
      onDocumentsChanged()
      setDocumentPage(1)
      setOpenDocumentMenu('')
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not delete this document.')
    }
  }

  const matchingDocuments = documents.filter((doc) => doc.name.toLowerCase().includes(search.toLowerCase())
    && (documentStatus === 'All statuses' || doc.status === documentStatus))
  const pageCount = Math.max(1, Math.ceil(matchingDocuments.length / documentsPerPage))
  const visibleDocuments = matchingDocuments.slice((documentPage - 1) * documentsPerPage, documentPage * documentsPerPage)

  return <section className="mt-6 overflow-hidden rounded-xl border border-[#e8ede8] bg-white">
    <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#edf0ed] px-5 py-4">
      <div><h2 className="text-sm font-semibold text-[#314037]">Knowledge sources</h2><p className="mt-1 text-xs text-[#8a958e]">Add and organize the content your AI assistant uses to answer questions.</p></div>
      <div className="flex flex-wrap items-center gap-2">
        <label className="flex w-56 items-center gap-2 rounded-lg border border-[#e4eae5] px-3 py-2 text-[#8a958e]"><Search size={14} /><input value={search} onChange={(event) => { setSearch(event.target.value); setDocumentPage(1) }} placeholder="Search sources" className="w-full bg-transparent text-xs text-[#34443a] outline-none placeholder:text-[#a3ada6]" /></label>
        <select aria-label="Filter documents by status" value={documentStatus} onChange={(event) => { setDocumentStatus(event.target.value); setDocumentPage(1) }} className="rounded-lg border border-[#e4eae5] bg-white px-3 py-2 text-xs text-[#526158]"><option>All statuses</option><option>Ready</option><option>Processing</option><option>Failed</option></select>
        <button onClick={() => fileInput.current?.click()} className="inline-flex items-center gap-1.5 rounded-lg bg-[#1c6b54] px-3 py-2 text-xs font-semibold text-white transition hover:bg-[#165943]"><FileText size={13} />Add knowledge base</button>
      </div>
    </div>
    <input ref={fileInput} type="file" accept=".pdf,.docx,.txt" multiple className="hidden" onChange={onFilesSelected} />
    {error && <p role="alert" className="border-b border-[#f1d8d5] bg-[#fff7f6] px-5 py-3 text-xs text-[#a3443c]">{error}</p>}
    {isLoading ? <p role="status" className="px-5 py-10 text-center text-xs text-[#8a958e]">Loading knowledge sources…</p> : <>
      <div className="overflow-x-auto">
        <table className="w-full min-w-[560px] text-left">
          <thead><tr className="border-b border-[#edf0ed] bg-[#fafbfa] text-[10px] font-medium text-[#97a19a]"><th className="px-5 py-3 font-medium">NAME</th><th className="px-3 py-3 font-medium">TYPE</th><th className="px-3 py-3 font-medium">SIZE</th><th className="px-3 py-3 font-medium">STATUS</th><th className="px-3 py-3 font-medium">LAST UPDATED</th><th className="px-4 py-3" /></tr></thead>
          <tbody>{visibleDocuments.map((doc) => <tr key={doc.id} className="border-b border-[#f0f2f0] last:border-0">
            <td className="px-5 py-3"><div className="flex items-center gap-2.5"><span className={`grid size-8 place-items-center rounded-lg ${doc.color}`}><FolderOpen size={15} /></span><span className="max-w-[240px] truncate text-xs font-medium text-[#435148]">{doc.name}</span></div></td>
            <td className="px-3 py-3"><span className="rounded-md bg-[#f3f5f3] px-1.5 py-1 text-[9px] font-semibold text-[#78847c]">{doc.kind}</span></td>
            <td className="px-3 py-3 text-[11px] text-[#87928b]">{doc.size}</td>
            <td className="px-3 py-3"><span className={`rounded-full px-2 py-1 text-[10px] font-medium ${doc.status === 'Ready' ? 'bg-[#edf6ee] text-[#50805c]' : doc.status === 'Processing' ? 'bg-[#eaf1f7] text-[#547c9e]' : 'bg-[#fff0e8] text-[#a45c3e]'}`}>{doc.status}</span></td>
            <td className="px-3 py-3 text-[11px] text-[#87928b]">{doc.updated}</td>
            <td className="relative px-4 py-3 text-right">
              <button aria-label={`Options for ${doc.name}`} aria-expanded={openDocumentMenu === doc.id} onClick={() => setOpenDocumentMenu((current) => current === doc.id ? '' : doc.id)} className="rounded p-1 text-[#a0aaa3] hover:bg-[#f3f6f3]"><MoreHorizontal size={16} /></button>
              {openDocumentMenu === doc.id && <div className="absolute right-4 top-10 z-10 w-28 rounded-lg border border-[#e6ece7] bg-white p-1.5 shadow-lg"><button onClick={() => onDeleteDocument(doc)} className="flex w-full items-center gap-2 rounded-md px-2.5 py-2 text-left text-xs font-medium text-[#a14d45] hover:bg-[#fff5f4]"><Trash2 size={13} /> Delete</button></div>}
            </td>
          </tr>)}</tbody>
        </table>
        {matchingDocuments.length === 0 && <p className="px-5 py-10 text-center text-xs text-[#8a958e]">No sources match these filters.</p>}
      </div>
      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#edf0ed] px-5 py-3"><p className="text-[11px] text-[#8a958e]">Showing {matchingDocuments.length ? (documentPage - 1) * documentsPerPage + 1 : 0}–{Math.min(documentPage * documentsPerPage, matchingDocuments.length)} of {matchingDocuments.length}</p><div className="flex items-center gap-2"><button disabled={documentPage === 1} onClick={() => setDocumentPage((page) => Math.max(1, page - 1))} className="rounded-md border border-[#e4eae5] px-2.5 py-1.5 text-[11px] text-[#526158] disabled:opacity-40">Previous</button><span className="text-[11px] text-[#7d8981]">Page {documentPage} of {pageCount}</span><button disabled={documentPage >= pageCount} onClick={() => setDocumentPage((page) => Math.min(pageCount, page + 1))} className="rounded-md border border-[#e4eae5] px-2.5 py-1.5 text-[11px] text-[#526158] disabled:opacity-40">Next</button></div></div>
    </>}
  </section>
}

function SectionContent({ section, company, totalDocsCount, companyError, conversationFilter, setConversationFilter, onOpenKnowledge }) {
  const [settingsTab, setSettingsTab] = useState('General')
  const [passwordNotice, setPasswordNotice] = useState('')

  if (section === 'team') {
    return <section className="mx-auto mt-10 max-w-2xl rounded-2xl border border-[#e8ede8] bg-white p-8 text-center shadow-sm sm:p-12"><span className="mx-auto grid size-12 place-items-center rounded-2xl bg-[#f2f7f2] text-[#4c805d]"><Users size={21} /></span><h2 className="mt-5 text-lg font-semibold text-[#314037]">Team management is coming soon</h2><p className="mx-auto mt-2 max-w-md text-sm leading-6 text-[#7b8780]">This option isn’t enabled for your workspace yet. We’ll notify you as soon as you can invite and manage team members.</p><span className="mt-5 inline-flex rounded-full bg-[#f3f6f3] px-3 py-1 text-[11px] font-medium text-[#748078]">Not available yet</span></section>
  }
  if (section === 'settings') {
    const fields = [['Company name', company?.companyName], ['Company email', company?.email], ['Workspace username', company?.username], ['Public key', company?.publicKey]]
    return <div className="mt-6 grid gap-5 lg:grid-cols-[220px_1fr]">
      <nav aria-label="Settings sections" className="h-fit rounded-xl border border-[#e8ede8] bg-white p-2">
        {['General', 'Security', 'Notifications'].map((tab) => <button key={tab} type="button" aria-pressed={settingsTab === tab} onClick={() => { setSettingsTab(tab); setPasswordNotice('') }} className={`flex w-full items-center rounded-lg px-3 py-2.5 text-left text-xs font-medium ${settingsTab === tab ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5]'}`}>{tab}</button>)}
      </nav>
      <section className="rounded-xl border border-[#e8ede8] bg-white p-5 sm:p-7">
        {settingsTab === 'General' && <>
          <h2 className="text-sm font-semibold text-[#314037]">General settings</h2><p className="mt-1 text-xs text-[#8a958e]">Manage your company workspace details.</p>
          <div className="mt-6 grid max-w-xl gap-4">{fields.map(([label, value]) => <label key={label} className="text-xs font-medium text-[#526158]">{label}<input readOnly value={value || ''} placeholder={`Loading ${label.toLowerCase()}…`} className="mt-2 w-full rounded-lg border border-[#e4eae5] bg-[#fafbfa] px-3 py-2.5 text-sm text-[#435148] outline-none" /></label>)}</div>
          {companyError && <p role="alert" className="mt-4 text-xs text-[#a3443c]">Could not load workspace settings: {companyError}</p>}
          <p className="mt-5 text-[11px] text-[#9aa49d]">Workspace profile fields are managed by your account administrator.</p>
        </>}
        {settingsTab === 'Security' && <>
          <h2 className="text-sm font-semibold text-[#314037]">Change password</h2><p className="mt-1 text-xs text-[#8a958e]">Update the password you use to sign in.</p>
          <form onSubmit={async (event) => {
            event.preventDefault()
            const form = event.currentTarget
            const formData = new FormData(form)
            setPasswordNotice('')
            try {
              await apiRequest('/company/password', {
                method: 'PATCH',
                body: {
                  currentPassword: formData.get('currentPassword'),
                  newPassword: formData.get('newPassword'),
                },
              })
              form.reset()
              setPasswordNotice('Password updated successfully.')
            } catch (error) {
              setPasswordNotice(error instanceof Error ? error.message : 'Could not update your password.')
            }
          }} className="mt-6 grid max-w-xl gap-4">
            <label className="text-xs font-medium text-[#526158]">Current password<input required name="currentPassword" type="password" autoComplete="current-password" className="mt-2 w-full rounded-lg border border-[#e4eae5] px-3 py-2.5 text-sm text-[#435148] outline-none focus:border-[#70a88a]" /></label>
            <label className="text-xs font-medium text-[#526158]">New password<input required name="newPassword" type="password" autoComplete="new-password" minLength={8} className="mt-2 w-full rounded-lg border border-[#e4eae5] px-3 py-2.5 text-sm text-[#435148] outline-none focus:border-[#70a88a]" /></label>
            <button type="submit" className="w-fit rounded-lg bg-[#1c6b54] px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-[#165943]">Change password</button>
          </form>
          {passwordNotice && <p role="status" className="mt-4 rounded-lg bg-[#fff4e5] px-3 py-2.5 text-xs text-[#8a642d]">{passwordNotice}</p>}
        </>}
        {settingsTab === 'Notifications' && <div className="grid min-h-64 place-items-center text-center"><div><span className="mx-auto grid size-11 place-items-center rounded-xl bg-[#f2f7f2] text-[#4c805d]"><Bell size={19} /></span><h2 className="mt-4 text-sm font-semibold text-[#314037]">No notifications yet</h2><p className="mt-1 max-w-sm text-xs leading-5 text-[#8a958e]">Workspace updates and important alerts will appear here.</p></div></div>}
      </section>
    </div>
  }

  if (section === 'conversations') {
    return <ConversationView filter={conversationFilter} setFilter={setConversationFilter} onOpenKnowledge={onOpenKnowledge} />
  }
  if (section === 'assistant') return <AssistantSetup key={company?.companyId || 'company-loading'} company={company} totalDocsCount={totalDocsCount} />
  return null
}

export default function DashboardPage({ navigate, path }) {
  const routeSection = path.split('/')[2] || 'overview'
  const activeSection = sections[routeSection] ? routeSection : 'overview'
  const active = sections[activeSection].label
  const [conversationFilter, setConversationFilter] = useState('all')
  const [company, setCompany] = useState(null)
  const [dashboardData, setDashboardData] = useState(null)
  const [companyError, setCompanyError] = useState('')
  const [pageError, setPageError] = useState('')
  const [menuOpen, setMenuOpen] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)
  const [session] = useState(() => getSession())
  const profileRef = useRef(null)
  useEffect(() => {
    if (!session?.token) {
      navigate('/login')
    }
  }, [navigate, session])

  useEffect(() => {
    if (!session?.token) return
    let active = true
    const loadWorkspace = async () => {
      try {
        const [profile, dashboard] = await Promise.all([
          apiRequest('/company/me'),
          apiRequest('/company/dashboard'),
        ])
        if (!active) return
        setCompany(profile)
        setDashboardData(dashboard)
        setCompanyError('')
        setPageError('')
      } catch (error) {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Could not load workspace data.'
        setCompanyError(message)
        setPageError(message)
        if (!getSession()?.token) navigate('/login')
      }
    }
    loadWorkspace()
    return () => { active = false }
  }, [navigate, session?.token])

  useEffect(() => {
    const handlePointer = (event) => { if (!profileRef.current?.contains(event.target)) setProfileOpen(false) }
    const handleKey = (event) => { if (event.key === 'Escape') setProfileOpen(false) }
    document.addEventListener('pointerdown', handlePointer)
    document.addEventListener('keydown', handleKey)
    return () => {
      document.removeEventListener('pointerdown', handlePointer)
      document.removeEventListener('keydown', handleKey)
    }
  }, [])

  const goToSection = (section) => {
    setMenuOpen(false)
    navigate(section === 'overview' ? '/dashboard' : `/dashboard/${section}`)
  }
  const openUnansweredQuestions = () => {
    setConversationFilter('unanswered')
    goToSection('conversations')
  }
  const refreshDashboardData = async () => {
    try {
      const dashboard = await apiRequest('/company/dashboard')
      setDashboardData(dashboard)
      setPageError('')
    } catch (error) {
      setPageError(error instanceof Error ? error.message : 'Could not refresh dashboard data.')
    }
  }
  const currentHeading = activeSection === 'overview' ? `Good morning, ${session?.username || 'there'}` : active

  return <div className="min-h-screen bg-[#f8faf8] text-[#1c2b23]">
    {/* Sidebar */}
    <aside className={`sidebar-scroll fixed inset-y-0 left-0 z-30 flex w-[248px] flex-col border-r border-[#e9eeea] bg-white px-4 py-5 transition-transform lg:translate-x-0 ${menuOpen ? 'translate-x-0 shadow-2xl' : '-translate-x-full'}`}>
      <div className="flex items-center justify-between px-2"><Brand /><button aria-label="Close menu" className="rounded-lg p-2 text-[#758078] hover:bg-[#f1f5f1] lg:hidden" onClick={() => setMenuOpen(false)}><X size={18} /></button></div>
      <button className="mt-8 flex w-full items-center gap-3 rounded-xl border border-[#e9eeea] bg-[#fbfcfb] p-2.5 text-left transition hover:bg-[#f5f8f5]"><span className="grid size-9 place-items-center rounded-lg bg-[#eaf3eb] text-xs font-bold text-[#3c7658]">{(company?.companyName || 'C').slice(0, 1).toUpperCase()}</span><span className="min-w-0 flex-1"><span className="block truncate text-xs font-semibold text-[#35433a]">{company?.companyName || 'Loading workspace…'}</span><span className="mt-0.5 block text-[10px] text-[#8d9891]">Company workspace</span></span><ChevronDown size={14} className="text-[#8d9891]" /></button>
      <p className="mb-2 mt-8 px-3 text-[10px] font-bold uppercase tracking-[.15em] text-[#a2aca5]">Workspace</p>
      <nav className="space-y-1">{sectionLinks.map((key) => { const item = sections[key]; const Icon = item.icon; return <button key={key} onClick={() => goToSection(key)} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-[13px] font-medium transition ${activeSection === key ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5] hover:text-[#2e4135]'}`}><Icon size={16} strokeWidth={1.8} /><span className="flex-1">{item.label}</span>{item.count && <span className="rounded-md bg-white px-1.5 py-0.5 text-[10px] text-[#7b8980]">{dashboardData?.totalDocsCount || 0}</span>}</button> })}</nav>
      <div className="mt-7 border-t border-[#edf0ed] pt-5"><p className="mb-2 px-3 text-[10px] font-bold uppercase tracking-[.15em] text-[#a2aca5]">Manage</p><button onClick={() => goToSection('team')} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-[13px] font-medium ${activeSection === 'team' ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5]'}`}><Users size={16} strokeWidth={1.8} />Team members</button><button onClick={() => goToSection('settings')} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-[13px] font-medium ${activeSection === 'settings' ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5]'}`}><Settings2 size={16} strokeWidth={1.8} />Settings</button></div>
      <div className="mt-auto rounded-xl bg-[#f2f7f2] p-3.5"><div className="flex items-start gap-2.5"><span className="mt-0.5 grid size-7 shrink-0 place-items-center rounded-lg bg-white text-[#458260]"><CircleHelp size={15} /></span><div><p className="text-xs font-semibold text-[#35483a]">Need a hand?</p><p className="mt-1 text-[10px] leading-4 text-[#7b8a7e]">Visit our help center to find your way around.</p><a href="mailto:help@askdocs.ai" className="mt-2 inline-flex items-center gap-1 text-[10px] font-semibold text-[#347754]">Get support <ArrowUpRight size={11} /></a></div></div></div>
    </aside>

    {menuOpen && <button aria-label="Close navigation" onClick={() => setMenuOpen(false)} className="fixed inset-0 z-20 bg-black/20 lg:hidden" />}
    <div className="min-h-screen lg:pl-[248px]">
      <header className="sticky top-0 z-10 flex h-[68px] items-center justify-between border-b border-[#e9eeea] bg-white/90 px-5 backdrop-blur-md sm:px-8">
        <div className="flex items-center gap-3"><button aria-label="Open menu" onClick={() => setMenuOpen(true)} className="rounded-lg p-2 text-[#617067] hover:bg-[#f1f5f1] lg:hidden"><Menu size={19} /></button><div className="hidden items-center gap-2 text-xs text-[#929c95] sm:flex"><span>Workspace</span><span>/</span><span className="font-medium text-[#425248]">{active}</span></div><span className="text-sm font-semibold text-[#34443a] sm:hidden">{active}</span></div>
        <div className="flex items-center gap-3"><button aria-label="Notifications" className="relative rounded-lg p-2 text-[#78847c] transition hover:bg-[#f2f6f2]"><Bell size={17} /><span className="absolute right-1.5 top-1.5 size-1.5 rounded-full bg-[#62a278] ring-2 ring-white" /></button><span className="mx-1 h-6 w-px bg-[#e9eeea]" />
          <div className="relative" ref={profileRef}><button aria-expanded={profileOpen} aria-haspopup="menu" onClick={() => setProfileOpen((open) => !open)} className="flex items-center gap-2 rounded-lg p-1.5 transition hover:bg-[#f2f6f2]"><span className="grid size-8 place-items-center rounded-full bg-[#e7f0e8] text-[11px] font-bold text-[#387452]">{(session?.username || 'U').slice(0, 2).toUpperCase()}</span><span className="hidden text-xs font-medium text-[#526158] sm:inline">{session?.username || 'Account'}</span><ChevronDown size={13} className="hidden text-[#87938b] sm:block" /></button>
            {profileOpen && <div role="menu" className="absolute right-0 top-full z-40 mt-2 w-52 rounded-xl border border-[#e6ece7] bg-white p-1.5 shadow-xl"><div className="border-b border-[#edf0ed] px-3 py-2.5"><p className="truncate text-xs font-semibold text-[#34443a]">{session?.username || 'Account'}</p><p className="mt-0.5 truncate text-[10px] text-[#87938b]">{company?.companyName || 'Company workspace'}</p></div><button role="menuitem" onClick={() => { setProfileOpen(false); goToSection('settings') }} className="mt-1 flex w-full items-center gap-2.5 rounded-lg px-3 py-2.5 text-left text-xs font-medium text-[#5b6a60] hover:bg-[#f4f7f4]"><Settings2 size={14} /> Settings</button><button role="menuitem" onClick={() => { clearSession(); setProfileOpen(false); navigate('/login') }} className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2.5 text-left text-xs font-medium text-[#a14d45] hover:bg-[#fff5f4]"><LogOut size={14} /> Log out</button></div>}
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-[1440px] px-5 py-7 sm:px-8 sm:py-9">
        {pageError && !['overview', 'settings'].includes(activeSection) && <p role="alert" className="mb-5 rounded-xl border border-[#f1d8d5] bg-[#fff7f6] px-4 py-3 text-xs text-[#a3443c]">{pageError}</p>}
        {activeSection === 'overview'
          ? <DashboardOverview
            company={company}
            companyError={companyError}
            currentHeading={currentHeading}
            documents={dashboardData?.latestDocuments}
            dashboard={dashboardData}
            onAddKnowledge={() => goToSection('knowledge')}
            goToSection={goToSection}
            onViewUnanswered={openUnansweredQuestions}
          />
          : <>
            <div className="mb-7"><p className="text-xs font-medium text-[#8a968e]">{company?.companyName || 'Company workspace'}</p><h1 className="mt-1.5 text-2xl font-semibold tracking-[-.04em] text-[#1e2d24] sm:text-[28px]">{active}</h1><p className="mt-1.5 text-sm text-[#7a877f]">{activeSection === 'assistant' ? 'Set up, test, and brand the widget.' : 'Manage your company support workspace.'}</p></div>
            {activeSection === 'knowledge'
              ? <KnowledgeSection onDocumentsChanged={refreshDashboardData} />
              : <SectionContent
                section={activeSection}
                company={company}
                totalDocsCount={dashboardData?.totalDocsCount || 0}
                companyError={companyError}
                conversationFilter={conversationFilter}
                setConversationFilter={setConversationFilter}
                onOpenKnowledge={() => goToSection('knowledge')}
              />}
          </>}
      </main>
    </div>
  </div>
}
