import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import axios from 'axios'
import { toast } from 'sonner'
import { Modal } from '../ui/dialog'
import { taskService } from '../../services/taskService'
import { errorMessage } from '../../services/api'
import type { ApiError, Task } from '../../types'

const schema = z.object({ title: z.string().trim().min(1, 'Title is required').max(150), description: z.string().max(2000), status: z.enum(['TODO', 'IN_PROGRESS', 'COMPLETED']), priority: z.enum(['LOW', 'MEDIUM', 'HIGH']), dueDate: z.string() })
type Values = z.infer<typeof schema>
export function TaskDialog({ task, open, onClose }: { task?: Task; open: boolean; onClose: () => void }) {
  return open ? <TaskForm task={task} onClose={onClose}/> : null
}
function TaskForm({ task, onClose }: { task?: Task; onClose: () => void }) {
  const client = useQueryClient()
  const { register, handleSubmit, setError, formState: { errors } } = useForm<Values>({ resolver: zodResolver(schema), defaultValues: { title: task?.title || '', description: task?.description || '', status: task?.status || 'TODO', priority: task?.priority || 'MEDIUM', dueDate: task?.dueDate || '' } })
  const save = useMutation({ mutationFn: (v: Values) => { const input = { ...v, description: v.description || null, dueDate: v.dueDate || null }; return task ? taskService.update(task.id, input) : taskService.create(input) }, onSuccess: () => { client.invalidateQueries({ queryKey: ['tasks'] }); client.invalidateQueries({ queryKey: ['stats'] }); toast.success(task ? 'Task updated' : 'Task created'); onClose() }, onError: error => { if (axios.isAxiosError<ApiError>(error)) { const fields = error.response?.data?.errors; if (fields) for (const [key, message] of Object.entries(fields)) if (['title','description','status','priority','dueDate'].includes(key)) setError(key as keyof Values, { message }) } toast.error(errorMessage(error)) } })
  return <Modal open onOpenChange={value => { if (!value && !save.isPending) onClose() }} title={task ? 'Edit task' : 'Create a task'} description="Keep the details clear and actionable."><form onSubmit={handleSubmit(v => save.mutate(v))} className="form-stack"><label>Title<input {...register('title')} placeholder="What needs to get done?" autoFocus/><small className="field-error">{errors.title?.message}</small></label><label>Description <span className="optional">Optional</span><textarea {...register('description')} placeholder="Add a little more context..." rows={3}/><small className="field-error">{errors.description?.message}</small></label><div className="form-grid"><label>Status<select {...register('status')}><option value="TODO">To do</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option></select></label><label>Priority<select {...register('priority')}><option value="LOW">Low</option><option value="MEDIUM">Medium</option><option value="HIGH">High</option></select></label></div><label>Due date <span className="optional">Optional</span><input type="date" {...register('dueDate')}/></label><div className="modal-actions"><button type="button" className="button secondary" onClick={onClose} disabled={save.isPending}>Cancel</button><button className="button primary" disabled={save.isPending}>{save.isPending ? 'Saving…' : task ? 'Save changes' : 'Create task'}</button></div></form></Modal>
}
