import { useCallback, useEffect, useState } from 'react'
import AuthPage from './pages/AuthPage'
import DashboardPage from './pages/DashboardPage'
import LandingPage from './pages/LandingPage'

export default function App() {
  const [path, setPath] = useState(window.location.pathname)
  useEffect(() => {
    const onPopState = () => setPath(window.location.pathname)
    window.addEventListener('popstate', onPopState)
    return () => window.removeEventListener('popstate', onPopState)
  }, [])
  const navigate = useCallback((to) => {
    window.history.pushState({}, '', to)
    setPath(to)
    window.scrollTo(0, 0)
  }, [])

  if (path === '/login') return <AuthPage key={path} mode="login" navigate={navigate} />
  if (path === '/register') return <AuthPage key={path} mode="register" navigate={navigate} />
  if (path === '/dashboard' || path.startsWith('/dashboard/')) return <DashboardPage navigate={navigate} path={path} />
  return <LandingPage navigate={navigate} />
}
