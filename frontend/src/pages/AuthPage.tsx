import { useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { ArrowRight, Check, Eye, EyeOff, Layers3, Sparkles } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import axios from 'axios'
import { toast } from 'sonner'
import { useAuth } from '../context/AuthContext'
import { authService } from '../services/authService'
import { errorMessage } from '../services/api'
import { taskService } from '../services/taskService'
import type { ApiError, TaskInput } from '../types'

const schema = z.object({ name: z.string(), email: z.string().email('Enter a valid email').max(254), password: z.string().min(8, 'Use at least 8 characters').max(64).refine(v => new TextEncoder().encode(v).length <= 72, 'Password must be at most 72 bytes'), confirm: z.string() })
type Values = z.infer<typeof schema>
export function AuthPage({ registerMode = false }: { registerMode?: boolean }) {
  const { user, accept } = useAuth(); const [show, setShow] = useState(false); const [busy, setBusy] = useState(false); const [message, setMessage] = useState('')
  const { register, handleSubmit, setError, formState: { errors } } = useForm<Values>({ resolver: zodResolver(schema), defaultValues: { name: '', email: '', password: '', confirm: '' } })
  if (user) return <Navigate to="/dashboard" replace/>
  async function submit(values: Values) {
    if (registerMode && (!values.name.trim() || values.name.length > 100)) { setError('name', { message: 'Name is required and must be at most 100 characters' }); return }
    if (registerMode && values.password !== values.confirm) { setError('confirm', { message: 'Passwords do not match' }); return }
    setBusy(true); setMessage('')
    try { accept(registerMode ? await authService.register(values.name, values.email, values.password) : await authService.login(values.email, values.password)) }
    catch (error) { setMessage(errorMessage(error)); if (axios.isAxiosError<ApiError>(error)) for (const [key, value] of Object.entries(error.response?.data?.errors || {})) if (['name', 'email', 'password'].includes(key)) setError(key as keyof Values, { message: value }) }
    finally { setBusy(false) }
  }
  async function demo() {
    setBusy(true); setMessage('')
    try {
      const bytes = crypto.getRandomValues(new Uint8Array(24)); const random = Array.from(bytes, x => x.toString(16).padStart(2, '0')).join('')
      const response = await authService.register('Demo User', `demo-${random}@example.com`, `Tf${random}!`)
      sessionStorage.setItem('taskflow.token', response.accessToken)
      const due = (days: number) => { const d = new Date(); d.setDate(d.getDate() + days); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}` }
      const samples: TaskInput[] = [
        { title: 'Plan the week ahead', description: 'Make space for the work that matters most.', status: 'TODO', priority: 'HIGH', dueDate: due(1) },
        { title: 'Review project brief', description: 'Gather notes and clarify the next steps.', status: 'IN_PROGRESS', priority: 'MEDIUM', dueDate: due(3) },
        { title: 'Share team update', description: 'Send a concise summary of progress.', status: 'TODO', priority: 'LOW', dueDate: due(5) },
        { title: 'Organize workspace', description: 'Clear out old files and tidy up.', status: 'COMPLETED', priority: 'LOW', dueDate: due(-2) },
        { title: 'Prepare design feedback', description: 'Review the latest concepts and leave comments.', status: 'IN_PROGRESS', priority: 'HIGH', dueDate: due(7) },
      ]
      const results = await Promise.allSettled(samples.map(taskService.create)); const failed = results.filter(r => r.status === 'rejected').length
      accept(response); if (failed) toast.warning(`Demo account created; ${failed} sample task${failed === 1 ? '' : 's'} could not be added.`)
    } catch (error) { sessionStorage.removeItem('taskflow.token'); setMessage(errorMessage(error)) } finally { setBusy(false) }
  }
  return <div className="auth-layout"><section className="auth-side"><Link to="/login" className="brand"><span className="brand-mark"><Layers3 size={19}/></span>TaskFlow</Link><div className="auth-pitch"><span className="eyebrow"><Sparkles size={14}/> A LITTLE MORE CLARITY, EVERY DAY</span><h1>Make space for<br/>what matters.</h1><p>Bring your tasks together, find your focus, and make meaningful progress every day.</p><div className="pitch-card"><div className="pitch-card-head"><span>YOUR WORKSPACE</span><span>● ● ●</span></div><div className="pitch-task"><span className="pitch-check"><Check size={13}/></span> Find your focus <span>DONE</span></div><div className="pitch-task"><span className="pitch-circle"/> Make progress, your way <span>IN PROGRESS</span></div><div className="pitch-task"><span className="pitch-circle"/> Celebrate the small wins <span>TO DO</span></div></div></div><div className="auth-side-footer">A calmer way to get things done. <span>© TaskFlow</span></div></section><main className="auth-main"><div className="auth-form"><span className="mobile-brand brand"><span className="brand-mark"><Layers3 size={19}/></span>TaskFlow</span><div className="auth-intro"><span className="eyebrow">{registerMode ? 'GET STARTED' : 'WELCOME BACK'}</span><h2>{registerMode ? 'Create your account' : 'Sign in to TaskFlow'}</h2><p>{registerMode ? 'A little organization goes a long way.' : 'Good to see you again. Let’s get things done.'}</p></div>{message && <div role="alert" className="alert">{message}</div>}<form onSubmit={handleSubmit(submit)} className="form-stack">{registerMode && <label>Full name<input {...register('name')} autoComplete="name" placeholder="Your name"/><small className="field-error">{errors.name?.message}</small></label>}<label>Email address<input {...register('email')} type="email" autoComplete="email" placeholder="you@example.com"/><small className="field-error">{errors.email?.message}</small></label><label>Password<div className="password-wrap"><input {...register('password')} type={show ? 'text' : 'password'} autoComplete={registerMode ? 'new-password' : 'current-password'} placeholder="Enter your password"/><button type="button" onClick={() => setShow(!show)} aria-label={show ? 'Hide password' : 'Show password'}>{show ? <EyeOff size={18}/> : <Eye size={18}/>}</button></div><small className="field-error">{errors.password?.message}</small></label>{registerMode && <label>Confirm password<input {...register('confirm')} type={show ? 'text' : 'password'} autoComplete="new-password" placeholder="Confirm your password"/><small className="field-error">{errors.confirm?.message}</small></label>}<button className="button primary wide" disabled={busy}>{busy ? 'Please wait…' : registerMode ? 'Create account' : 'Sign in'} <ArrowRight size={17}/></button></form>{!registerMode && <><div className="divider"><span>or explore first</span></div><button className="button secondary wide" onClick={demo} disabled={busy}><Sparkles size={16}/> Try demo</button></>}<p className="auth-switch">{registerMode ? 'Already have an account?' : 'New to TaskFlow?'} <Link to={registerMode ? '/login' : '/register'}>{registerMode ? 'Sign in' : 'Create an account'}</Link></p></div><p className="auth-bottom">A little progress adds up.</p></main></div>
}
