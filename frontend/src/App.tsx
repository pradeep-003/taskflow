import { Navigate, Route, Routes, Link } from 'react-router-dom'
import { lazy, Suspense } from 'react'
import { useAuth } from './context/AuthContext'
import { AppLayout } from './components/layout/AppLayout'
const AuthPage = lazy(() => import('./pages/AuthPage').then(module => ({ default: module.AuthPage })))
const DashboardPage = lazy(() => import('./pages/DashboardPage').then(module => ({ default: module.DashboardPage })))
const TaskDashboard = lazy(() => import('./pages/TaskDashboard').then(module => ({ default: module.TaskDashboard })))
export default function App() {
  const { user, loading, restoreError, retryRestore, logout } = useAuth()
  if (loading) return <div className="app-loading">Loading your workspace…</div>
  if (restoreError) return <div className="not-found"><h1>Couldn’t reach your workspace</h1><p>The server may be starting up. Please try again.</p><button className="button primary" onClick={retryRestore}>Try again</button><button className="button secondary" onClick={logout}>Sign out</button></div>
  return <Suspense fallback={<div className="app-loading">Loading your workspace…</div>}><Routes><Route path="/login" element={<AuthPage/>}/><Route path="/register" element={<AuthPage registerMode/>}/><Route element={user ? <AppLayout/> : <Navigate to="/login" replace/>}><Route path="/dashboard" element={<DashboardPage/>}/><Route path="/tasks" element={<TaskDashboard/>}/></Route><Route path="/" element={<Navigate to={user ? '/dashboard' : '/login'} replace/>}/><Route path="*" element={<div className="not-found"><span className="eyebrow">404 — PAGE NOT FOUND</span><h1>Looks like you’ve wandered off.</h1><p>Let’s get you back on track.</p><Link className="button primary" to="/">Back to TaskFlow</Link></div>}/></Routes></Suspense>
}
