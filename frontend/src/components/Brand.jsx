import { Sparkles } from 'lucide-react'

export default function Brand() {
  return (
    <a href="/" className="inline-flex items-center gap-2.5 font-semibold tracking-tight text-[#172521]">
      <span className="grid size-9 place-items-center rounded-xl bg-[#1c6b54] text-white shadow-sm"><Sparkles size={18} strokeWidth={2.2} /></span>
      <span className="text-[19px]">askdocs<span className="text-[#4d9b7a]">.</span></span>
    </a>
  )
}
