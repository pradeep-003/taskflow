import { api } from './api'
import type { Page, Status, Task, TaskInput, TaskParams } from '../types'
export const taskService = {
  list: async (params: TaskParams) => (await api.get<Page<Task>>('/tasks', { params })).data,
  get: async (id: number) => (await api.get<Task>(`/tasks/${id}`)).data,
  create: async (task: TaskInput) => (await api.post<Task>('/tasks', task)).data,
  update: async (id: number, task: TaskInput) => (await api.put<Task>(`/tasks/${id}`, task)).data,
  status: async (id: number, status: Status) => (await api.patch<Task>(`/tasks/${id}/status`, { status })).data,
  delete: async (id: number) => { await api.delete(`/tasks/${id}`) },
}
