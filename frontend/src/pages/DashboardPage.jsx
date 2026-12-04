import { useEffect, useRef, useState } from 'react'
import { ArrowUpRight, Bell, ChevronDown, CircleHelp, FolderOpen, LayoutDashboard, LogOut, Menu, MessageCircle, Settings2, Sparkles, Users, X } from 'lucide-react'
import { apiRequest, clearSession, getApiErrorMessage, getSession } from '../lib/api'
import Brand from '../components/Brand'
import DashboardOverview from './DashboardOverview'

const sections = {
  overview: { label: 'Overview', icon: LayoutDashboard },
  knowledge: { label: 'Knowledge base', icon: FolderOpen, count: true },
  assistant: { label: 'AI assistant', icon: Sparkles },
  conversations: { label: 'Conversations', icon: MessageCircle },
  analytics: { label: 'Analytics', icon: Settings2 },
  settings: { label: 'Settings', icon: Settings2 },
  team: { label: 'Team members', icon: Users },
}
const sectionLinks = ['overview', 'knowledge', 'assistant', 'conversations', 'analytics']
const initialDocs = [
  { name: 'Getting started with Acme', kind: 'PDF', size: '2.4 MB', updated: 'Today, 10:42 AM', color: 'bg-rose-50 text-rose-600' },
  { name: 'Returns & refund policy', kind: 'DOC', size: '840 KB', updated: 'Yesterday', color: 'bg-blue-50 text-blue-600' },
  { name: 'Product knowledge base', kind: 'URL', size: 'Website', updated: 'Oct 22, 2025', color: 'bg-emerald-50 text-emerald-700' },
  { name: 'Shipping and delivery', kind: 'PDF', size: '1.2 MB', updated: 'Oct 20, 2025', color: 'bg-rose-50 text-rose-600' },
]

function SectionContent({ section, company, companyError }) {
  if (section === 'team') {
    return <section className="mx-auto mt-10 max-w-2xl rounded-2xl border border-[#e8ede8] bg-white p-8 text-center shadow-sm sm:p-12"><span className="mx-auto grid size-12 place-items-center rounded-2xl bg-[#f2f7f2] text-[#4c805d]"><Users size={21} /></span><h2 className="mt-5 text-lg font-semibold text-[#314037]">Team management is coming soon</h2><p className="mx-auto mt-2 max-w-md text-sm leading-6 text-[#7b8780]">This option isn’t enabled for your workspace yet. We’ll notify you as soon as you can invite and manage team members.</p><span className="mt-5 inline-flex rounded-full bg-[#f3f6f3] px-3 py-1 text-[11px] font-medium text-[#748078]">Not available yet</span></section>
  }
  if (section === 'settings') {
    const fields = [['Company name', company?.companyName], ['Workspace username', company?.username], ['Public key', company?.publicKey]]
    return <div className="mt-6 grid gap-5 lg:grid-cols-[220px_1fr]"><nav className="h-fit rounded-xl border border-[#e8ede8] bg-white p-2">{['General', 'Security', 'Notifications'].map((tab, index) => <button key={tab} className={`flex w-full items-center rounded-lg px-3 py-2.5 text-left text-xs font-medium ${index === 0 ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5]'}`}>{tab}</button>)}</nav><section className="rounded-xl border border-[#e8ede8] bg-white p-5 sm:p-7"><h2 className="text-sm font-semibold text-[#314037]">General settings</h2><p className="mt-1 text-xs text-[#8a958e]">Manage your company workspace details.</p><div className="mt-6 grid max-w-xl gap-4">{fields.map(([label, value]) => <label key={label} className="text-xs font-medium text-[#526158]">{label}<input readOnly value={value || ''} placeholder={`Loading ${label.toLowerCase()}…`} className="mt-2 w-full rounded-lg border border-[#e4eae5] bg-[#fafbfa] px-3 py-2.5 text-sm text-[#435148] outline-none" /></label>)}</div>{companyError && <p role="alert" className="mt-4 text-xs text-[#a3443c]">Could not load workspace settings: {companyError}</p>}<p className="mt-5 text-[11px] text-[#9aa49d]">Settings are read-only in this preview.</p></section></div>
  }

  const content = {
    knowledge: ['Knowledge sources', 'Add and organize the content your AI assistant uses to answer questions.', 'Your knowledge sources will appear here once connected.'],
    assistant: ['AI assistant', 'Configure how your assistant looks and responds to customers.', 'Assistant settings and preview will appear here.'],
    conversations: ['Conversations', 'Review customer conversations and follow up when an answer needs a human touch.', 'Your conversations will appear here.'],
    analytics: ['Analytics', 'Understand what customers ask and how your assistant is performing.', 'Analytics will appear here as your workspace collects activity.'],
  }
  const [title, description, emptyText] = content[section] || content.knowledge
  const Icon = sections[section]?.icon || FolderOpen
  return <section className="mt-6 rounded-xl border border-[#e8ede8] bg-white p-6 sm:p-8"><div className="flex items-start gap-3"><span className="grid size-10 place-items-center rounded-xl bg-[#edf5ee] text-[#397c59]"><Icon size={18} /></span><div><h2 className="text-sm font-semibold text-[#314037]">{title}</h2><p className="mt-1 max-w-xl text-xs leading-5 text-[#8a958e]">{description}</p></div></div><div className="mt-10 rounded-xl border border-dashed border-[#dfe7e0] bg-[#fbfcfb] px-5 py-12 text-center"><p className="text-sm font-medium text-[#65736a]">{emptyText}</p></div></section>
}

export default function DashboardPage({ navigate, path }) {
  const routeSection = path.split('/')[2] || 'overview'
  const activeSection = sections[routeSection] ? routeSection : 'overview'
  const active = sections[activeSection].label
  const [search, setSearch] = useState('')
  const [documents, setDocuments] = useState(initialDocs)
  const [menuOpen, setMenuOpen] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)
  const [session] = useState(() => getSession())
  const [company, setCompany] = useState(null)
  const [companyError, setCompanyError] = useState('')
  const fileInput = useRef(null)
  const profileRef = useRef(null)
  useEffect(() => {
    if (!session?.token) {
      navigate('/login')
      return undefined
    }
    let isCurrent = true
    apiRequest('/api/v1/company', { token: session.token })
      .then((result) => { if (isCurrent) setCompany(result?.data || null) })
      .catch((error) => {
        if (!isCurrent) return
        if (error.status === 401) {
          clearSession()
          navigate('/login')
          return
        }
        setCompanyError(getApiErrorMessage(error))
      })
    return () => { isCurrent = false }
  }, [navigate, session])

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
  const onFilesSelected = (event) => {
    const files = Array.from(event.target.files || [])
    setDocuments((current) => [...files.map((file) => ({ name: file.name, kind: file.name.split('.').pop()?.toUpperCase() || 'FILE', size: `${(file.size / 1024 / 1024).toFixed(1)} MB`, updated: 'Just now', color: 'bg-amber-50 text-amber-700' })), ...current])
    event.target.value = ''
  }
  const currentHeading = activeSection === 'overview' ? `Good morning, ${session?.username || 'there'}` : active

  return <div className="min-h-screen bg-[#f8faf8] text-[#1c2b23]">
    <aside className={`sidebar-scroll fixed inset-y-0 left-0 z-30 flex w-[248px] flex-col border-r border-[#e9eeea] bg-white px-4 py-5 transition-transform lg:translate-x-0 ${menuOpen ? 'translate-x-0 shadow-2xl' : '-translate-x-full'}`}>
      <div className="flex items-center justify-between px-2"><Brand /><button aria-label="Close menu" className="rounded-lg p-2 text-[#758078] hover:bg-[#f1f5f1] lg:hidden" onClick={() => setMenuOpen(false)}><X size={18} /></button></div>
      <button className="mt-8 flex w-full items-center gap-3 rounded-xl border border-[#e9eeea] bg-[#fbfcfb] p-2.5 text-left transition hover:bg-[#f5f8f5]"><span className="grid size-9 place-items-center rounded-lg bg-[#eaf3eb] text-xs font-bold text-[#3c7658]">{(company?.companyName || 'C').slice(0, 1).toUpperCase()}</span><span className="min-w-0 flex-1"><span className="block truncate text-xs font-semibold text-[#35433a]">{company?.companyName || 'Loading workspace…'}</span><span className="mt-0.5 block text-[10px] text-[#8d9891]">Company workspace</span></span><ChevronDown size={14} className="text-[#8d9891]" /></button>
      <p className="mb-2 mt-8 px-3 text-[10px] font-bold uppercase tracking-[.15em] text-[#a2aca5]">Workspace</p>
      <nav className="space-y-1">{sectionLinks.map((key) => { const item = sections[key]; const Icon = item.icon; return <button key={key} onClick={() => goToSection(key)} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-[13px] font-medium transition ${activeSection === key ? 'bg-[#edf5ee] text-[#286b4f]' : 'text-[#69766e] hover:bg-[#f5f8f5] hover:text-[#2e4135]'}`}><Icon size={16} strokeWidth={1.8} /><span className="flex-1">{item.label}</span>{item.count && <span className="rounded-md bg-white px-1.5 py-0.5 text-[10px] text-[#7b8980]">{documents.length}</span>}</button> })}</nav>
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
        {activeSection === 'overview' ? <DashboardOverview company={company} companyError={companyError} currentHeading={currentHeading} documents={documents} onAddKnowledge={() => fileInput.current?.click()} goToSection={goToSection} search={search} setSearch={setSearch} /> : <><div className="mb-7"><p className="text-xs font-medium text-[#8a968e]">{company?.companyName || 'Company workspace'}</p><h1 className="mt-1.5 text-2xl font-semibold tracking-[-.04em] text-[#1e2d24] sm:text-[28px]">{active}</h1><p className="mt-1.5 text-sm text-[#7a877f]">Manage your company support workspace.</p></div><SectionContent section={activeSection} company={company} companyError={companyError} /></>}
        <input ref={fileInput} type="file" multiple className="hidden" onChange={onFilesSelected} />
      </main>
    </div>
  </div>
}
