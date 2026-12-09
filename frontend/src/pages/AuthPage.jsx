import { useState } from 'react'
import { ArrowLeft, ArrowRight, Check, LockKeyhole, Sparkles } from 'lucide-react'
import { apiRequest, saveSession } from '../lib/api'
import Brand from '../components/Brand'
import RouteLink from '../components/RouteLink'

export default function AuthPage({ mode, navigate }) {
  const isRegister = mode === 'register'
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [formError, setFormError] = useState('')
  const [notice, setNotice] = useState(() => {
    const savedNotice = sessionStorage.getItem('askdocs.auth.notice')
    sessionStorage.removeItem('askdocs.auth.notice')
    return savedNotice || ''
  })
  const handleSubmit = async (event) => {
    event.preventDefault()
    setFormError('')
    setNotice('')
    setIsSubmitting(true)
    const formData = new FormData(event.currentTarget)
    try {
      if (isRegister) {
        await apiRequest('/auth/register', {
          method: 'POST',
          body: {
            companyName: formData.get('companyName'),
            email: formData.get('email'),
            username: formData.get('username'),
            password: formData.get('password'),
          },
        })
        sessionStorage.setItem('askdocs.auth.notice', 'Account created. Sign in to continue.')
        navigate('/login')
        return
      }

      const session = await apiRequest('/auth/login', {
        method: 'POST',
        body: {
          email: formData.get('email'),
          password: formData.get('password'),
        },
      })
      if (!saveSession(session)) throw new Error('The server did not return a valid sign-in session.')
      navigate('/dashboard')
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Something went wrong. Please try again.')
    } finally {
      setIsSubmitting(false)
    }
  }
  const fieldClass = 'mt-2 w-full rounded-xl border border-[#e2e8e3] bg-white px-3.5 py-3 text-sm font-normal text-[#26362f] outline-none transition placeholder:text-[#a6afa9] focus:border-[#70a88a] focus:ring-4 focus:ring-[#eaf4ed]'

  return (
    <div className="min-h-screen bg-[#fbfcfa] text-[#172521]">
      <header className="mx-auto flex max-w-7xl items-center justify-between px-6 py-5 lg:px-10"><Brand /><RouteLink to="/" navigate={navigate} className="inline-flex items-center gap-2 text-sm font-medium text-[#758078] hover:text-[#1c6b54]"><ArrowLeft size={15} /> Back to home</RouteLink></header>
      <main className="mx-auto grid min-h-[calc(100vh-78px)] max-w-6xl items-center gap-12 px-6 pb-14 pt-6 lg:grid-cols-[1fr_1fr] lg:px-10">
        <section className="hidden max-w-md lg:block"><div className="mb-6 grid size-12 place-items-center rounded-2xl bg-[#eaf4ed] text-[#2b7558]"><Sparkles size={22} /></div><p className="text-xs font-semibold uppercase tracking-[.18em] text-[#4c9271]">A little more helpful</p><h1 className="mt-4 text-4xl font-semibold leading-[1.08] tracking-[-.055em] text-[#1d2b25]">Let your knowledge do the talking.</h1><p className="mt-5 text-base leading-7 text-[#758078]">Bring your company’s best answers together and make them available whenever customers need a hand.</p><div className="mt-10 space-y-4">{['Answers grounded in your company docs', 'A workspace for your whole support team', 'Insights that help you get better'].map((line) => <p key={line} className="flex items-center gap-3 text-sm text-[#526158]"><span className="grid size-6 place-items-center rounded-full bg-[#e9f4eb] text-[#39815e]"><Check size={13} /></span>{line}</p>)}</div></section>
        <section className="mx-auto w-full max-w-[440px] animate-in"><div className="mb-8 lg:hidden"><Brand /></div>
          <div className="rounded-2xl border border-[#e8ede8] bg-white p-7 shadow-[0_15px_50px_-35px_rgba(22,59,39,.32)] sm:p-9">
            <p className="text-xs font-semibold uppercase tracking-[.16em] text-[#4c9271]">{isRegister ? 'Start your workspace' : 'Welcome back'}</p><h2 className="mt-3 text-3xl font-semibold tracking-[-.05em] text-[#1d2b25]">{isRegister ? 'Create your account' : 'Sign in to AskDocs'}</h2><p className="mt-2 text-sm text-[#7a867f]">{isRegister ? 'Get your company’s answers in one place.' : 'Your support workspace is waiting for you.'}</p>
            {notice && <p role="status" className="mt-5 rounded-lg border border-[#dcebdd] bg-[#f1f8f1] px-3 py-2.5 text-xs text-[#39734e]">{notice}</p>}
            {formError && <p role="alert" className="mt-5 rounded-lg border border-[#f1d8d5] bg-[#fff7f6] px-3 py-2.5 text-xs text-[#a3443c]">{formError}</p>}
            <form onSubmit={handleSubmit} className="mt-7 space-y-4">
              {isRegister && <label className="block text-xs font-semibold text-[#4a5951]">Company name<input required name="companyName" autoComplete="organization" placeholder="Acme Inc." className={fieldClass} /></label>}
              {isRegister && <label className="block text-xs font-semibold text-[#4a5951]">Username<input required name="username" autoComplete="username" placeholder="your.username" className={fieldClass} /></label>}
              <label className="block text-xs font-semibold text-[#4a5951]">Email<input required name="email" type="email" autoComplete="email" placeholder="you@company.com" className={fieldClass} /></label>
              <label className="block text-xs font-semibold text-[#4a5951]">Password<input required name="password" type="password" autoComplete={isRegister ? 'new-password' : 'current-password'} placeholder={isRegister ? 'Choose a password' : 'Your password'} className={fieldClass} /></label>
              {!isRegister && <div className="-mt-1 text-right"><a href="#forgot" onClick={(event) => event.preventDefault()} className="text-xs font-medium text-[#39815e] hover:underline">Forgot password?</a></div>}
              {isRegister && <label className="flex items-start gap-2.5 text-xs leading-5 text-[#758078]"><input required type="checkbox" className="mt-1 accent-[#1c6b54]" />I agree to the <a href="#terms" className="text-[#39815e] hover:underline">Terms of Service</a> and Privacy Policy.</label>}
              <button type="submit" disabled={isSubmitting} className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#1c6b54] px-4 py-3.5 text-sm font-semibold text-white transition hover:bg-[#165943] disabled:cursor-wait disabled:opacity-70">{isSubmitting ? 'Please wait…' : isRegister ? 'Create account' : 'Sign in'} {!isSubmitting && <ArrowRight size={15} />}</button>
            </form>
            <p className="mt-6 text-center text-sm text-[#7a867f]">{isRegister ? 'Already have an account?' : 'New to AskDocs?'} <RouteLink to={isRegister ? '/login' : '/register'} navigate={navigate} className="font-semibold text-[#267052] hover:underline">{isRegister ? 'Sign in' : 'Create an account'}</RouteLink></p>
          </div>
          <p className="mt-5 flex items-center justify-center gap-1.5 text-[11px] text-[#9aa49e]"><LockKeyhole size={12} /> Your data is encrypted and private.</p>
        </section>
      </main>
    </div>
  )
}
