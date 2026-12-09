import { ArrowDown, ArrowRight, BookOpen, FileText, MessageCircle, Plus, ShieldCheck, Sparkles } from 'lucide-react'

const metrics = [
  { label: 'Total conversations', icon: MessageCircle, tint: 'bg-[#eaf4ec] text-[#43805c]' },
  { label: 'Resolved by AI', icon: Sparkles, tint: 'bg-[#f0ecf7] text-[#8664a8]' },
  { label: 'Avg. response time', icon: ArrowDown, tint: 'bg-[#eaf1f7] text-[#547c9e]' },
  { label: 'Knowledge sources', icon: BookOpen, tint: 'bg-[#fbf1e4] text-[#b07a37]' },
]
const documentColors = {
  PDF: 'bg-rose-50 text-rose-600',
  DOCX: 'bg-blue-50 text-blue-600',
  TXT: 'bg-emerald-50 text-emerald-700',
}

function formatFileSize(bytes) {
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

function formatDocumentDate(value) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}

export default function DashboardOverview({ company, companyError, currentHeading, documents, dashboard, onAddKnowledge, goToSection, onViewUnanswered }) {
  const dashboardMetrics = dashboard?.metrics
  const metricValues = [
    dashboardMetrics?.totalConversations?.value,
    dashboardMetrics?.answeredByAi?.value,
    dashboardMetrics?.avgResponseMs?.value,
    dashboardMetrics?.knowledgeSources?.value,
  ]
  const metricChanges = [
    dashboardMetrics?.totalConversations?.changePct,
    dashboardMetrics?.answeredByAi?.changePoints,
    dashboardMetrics?.avgResponseMs?.changeMs,
    dashboardMetrics?.knowledgeSources?.addedThisWeek,
  ]
  const formatMetric = (value, index) => {
    if (value === undefined || value === null) return '—'
    if (index === 1) return `${value.toFixed(1)}%`
    if (index === 2) return `${(value / 1000).toFixed(1)} sec`
    return value.toLocaleString()
  }
  const formatChange = (value, index) => {
    if (value === undefined || value === null) return 'No previous-period data'
    if (index === 0) return `${value > 0 ? '+' : ''}${value.toFixed(1)}% vs. last month`
    if (index === 1) return `${value > 0 ? '+' : ''}${value.toFixed(1)} points vs. last month`
    if (index === 2) return `${value > 0 ? '+' : ''}${(value / 1000).toFixed(1)} sec vs. last month`
    return `+${value} this week`
  }
  const unansweredQuestions = (dashboard?.unansweredQuestions || []).map((question) => ({
    id: question.id,
    text: question.question,
    time: question.askedAt,
  }))

  return <>
    <div className="mb-7 flex flex-wrap items-end justify-between gap-4"><div><p className="text-xs font-medium text-[#8a968e]">{company?.companyName || 'Company workspace'}</p><h1 className="mt-1.5 text-2xl font-semibold tracking-[-.04em] text-[#1e2d24] sm:text-[28px]">{currentHeading}<span className="ml-1">👋</span></h1><p className="mt-1.5 text-sm text-[#7a877f]">Here’s what’s happening with your support assistant.</p></div><button onClick={onAddKnowledge} className="inline-flex items-center gap-2 rounded-lg bg-[#1c6b54] px-4 py-2.5 text-xs font-semibold text-white shadow-sm transition hover:bg-[#165943]"><Plus size={15} /> Add knowledge</button></div>
    {companyError && <p role="alert" className="mb-5 rounded-xl border border-[#f1d8d5] bg-[#fff7f6] px-4 py-3 text-xs text-[#a3443c]">Could not load your company profile: {companyError}</p>}
    <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{metrics.map(({ label, icon: Icon, tint }, index) => <article key={label} className="rounded-xl border border-[#e8ede8] bg-white p-4 sm:p-5"><div className="flex items-center justify-between"><span className="text-xs font-medium text-[#7e8982]">{label}</span><span className={`grid size-8 place-items-center rounded-lg ${tint}`}><Icon size={15} /></span></div><div className="mt-4"><p className="text-[25px] font-semibold leading-none tracking-[-.04em] text-[#26362c]">{formatMetric(metricValues[index], index)}</p><p className="mt-2 text-[10px] font-medium text-[#4d956b]">{formatChange(metricChanges[index], index)}</p></div></article>)}</section>
    <section className="mt-5 grid gap-5 xl:grid-cols-[1.45fr_1fr]">
    { documents?.length > 0 && <article className="overflow-hidden rounded-xl border border-[#e8ede8] bg-white"><div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#edf0ed] px-5 py-4"><div><h2 className="text-sm font-bold text-[#314037]">Knowledge base</h2><p className="mt-1 text-[11px] text-[#8a958e]">Content your assistant learns from</p></div><button onClick={() => goToSection('knowledge')} className="inline-flex items-center gap-1.5 rounded-lg border border-[#e4eae5] px-3 py-2 text-[11px] font-semibold text-[#4d5d53] transition hover:bg-[#f6f8f6]"><Plus size={13} /> Add source</button></div>
        <div className="flex items-center justify-between gap-3 px-5 py-3"><span className="text-[11px] text-[#909b94]">{dashboard?.totalDocsCount ?? documents.length} sources · Showing latest {documents.length}</span></div>
        <div className="overflow-x-auto"><table className="w-full min-w-[620px] text-left"><thead><tr className="border-y border-[#f0f2f0] bg-[#fafbfa] text-[10px] font-medium text-[#97a19a]"><th className="px-5 py-2.5 font-medium">NAME</th><th className="px-3 py-2.5 font-medium">TYPE</th><th className="px-3 py-2.5 font-medium">SIZE</th><th className="px-3 py-2.5 font-medium">STATUS</th><th className="px-3 py-2.5 font-medium">LAST UPDATED</th></tr></thead><tbody>{documents.map((doc) => <tr key={doc.id} className="border-b border-[#f0f2f0] last:border-0"><td className="px-5 py-3"><div className="flex items-center gap-2.5"><span className={`grid size-8 place-items-center rounded-lg ${documentColors[doc.type] || 'bg-amber-50 text-amber-700'}`}><FileText size={15} /></span><span className="max-w-[200px] truncate text-xs font-medium text-[#435148]">{doc.fileName}</span></div></td><td className="px-3 py-3"><span className="rounded-md bg-[#f3f5f3] px-1.5 py-1 text-[9px] font-semibold text-[#78847c]">{doc.type}</span></td><td className="px-3 py-3 text-[11px] text-[#87928b]">{formatFileSize(doc.sizeBytes)}</td><td className="px-3 py-3"><span className={`rounded-full px-2 py-1 text-[10px] font-medium ${doc.status === 'READY' ? 'bg-[#edf6ee] text-[#50805c]' : doc.status === 'PROCESSING' ? 'bg-[#eaf1f7] text-[#547c9e]' : 'bg-[#fff0e8] text-[#a45c3e]'}`}>{doc.status}</span></td><td className="px-3 py-3 text-[11px] text-[#87928b]">{formatDocumentDate(doc.createdAt)}</td></tr>)}</tbody></table></div>
        <button onClick={() => goToSection('knowledge')} className="flex w-full items-center justify-center gap-1.5 border-t border-[#edf0ed] py-3 text-[11px] font-semibold text-[#4a805f] transition hover:bg-[#fafcfa]">View all sources <ArrowRight size={12} /></button>
    </article>}
{   unansweredQuestions.length > 0 &&
 <article className="rounded-xl border border-[#e8ede8] bg-white"><div className="flex items-center justify-between border-b border-[#edf0ed] px-5 py-4"><div><h2 className="text-sm font-bold text-[#314037]">Unanswered questions</h2><p className="mt-1 text-[11px] text-[#8a958e]">Questions waiting for a helpful answer</p></div><button onClick={onViewUnanswered} aria-label="View unanswered questions" className="rounded-lg p-1.5 text-[#839087] hover:bg-[#f3f6f3]"><ArrowRight size={15} /></button></div><div className="divide-y divide-[#f0f2f0]">{unansweredQuestions.slice(0, 4).map((question) => <button key={question.id} onClick={onViewUnanswered} className="block w-full px-5 py-3.5 text-left transition hover:bg-[#fafcfa]"><span className="block truncate text-xs font-medium text-[#4a584f]">{question.text}</span><time className="mt-1 block text-[10px] text-[#9aa39d]">{new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(question.time))}</time></button>)}{unansweredQuestions.length === 0 && <p className="px-5 py-8 text-center text-xs text-[#8a958e]">No unanswered questions.</p>}</div><button onClick={onViewUnanswered} className="flex w-full items-center justify-center gap-1.5 border-t border-[#edf0ed] py-3 text-[11px] font-semibold text-[#4a805f] transition hover:bg-[#fafcfa]">View unanswered questions <ArrowRight size={12} /></button></article>
}    
</section>
    { documents?.length == 0 &&     <section className="mt-5 rounded-xl border border-[#dfeae1] bg-[#eef6ef] p-5 sm:flex sm:items-center sm:justify-between sm:px-6"><div className="flex items-start gap-3"><span className="grid size-9 shrink-0 place-items-center rounded-xl bg-white text-[#4b8a62]"><Sparkles size={17} /></span><div><h2 className="text-sm font-semibold text-[#355141]">Your assistant is ready to meet the world</h2><p className="mt-1 text-xs leading-5 text-[#73877a]">Add AskDocs to your website and start helping customers around the clock.</p></div></div><button onClick={() => goToSection('assistant')} className="ml-12 mt-3 inline-flex items-center gap-1.5 text-xs font-semibold text-[#347653] hover:underline sm:ml-0 sm:mt-0">Set up assistant <ArrowRight size={13} /></button></section>}
    <p className="mt-7 flex items-center justify-center gap-1.5 text-[10px] text-[#a1aaa4]"><ShieldCheck size={12} /> Your workspace is private and secure <span className="mx-1">·</span><button onClick={() => goToSection('settings')} className="hover:text-[#4c9271]">Workspace settings</button></p>
  </>
}
