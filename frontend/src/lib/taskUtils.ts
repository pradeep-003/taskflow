import type { Task } from '../types'
export const statusLabel = { TODO: 'To do', IN_PROGRESS: 'In progress', COMPLETED: 'Completed' }
export const priorityLabel = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High' }
export function formatDate(value: string | null) { if (!value) return '—'; const date = new Date(value.length === 10 ? `${value}T12:00:00` : value); return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) }
export function isOverdue(task: Task) { const today = new Date(); const local = `${today.getFullYear()}-${String(today.getMonth()+1).padStart(2,'0')}-${String(today.getDate()).padStart(2,'0')}`; return !!task.dueDate && task.dueDate < local && task.status !== 'COMPLETED' }
