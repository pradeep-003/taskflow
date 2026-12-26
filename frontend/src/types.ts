export type Status = 'TODO' | 'IN_PROGRESS' | 'COMPLETED'
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH'
export interface User { id: number; name: string; email: string }
export interface AuthResponse { accessToken: string; tokenType: string; expiresIn: number; user: User }
export interface TaskInput { title: string; description: string | null; status: Status; priority: Priority; dueDate: string | null }
export interface Task extends TaskInput { id: number; createdAt: string; updatedAt: string }
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; first: boolean; last: boolean }
export interface Stats { totalTasks: number; todoTasks: number; inProgressTasks: number; completedTasks: number; overdueTasks: number }
export interface ApiError { message: string; errors?: Record<string, string> }
export interface TaskParams { search?: string; status?: Status; priority?: Priority; page?: number; size?: number; sortBy?: string; sortDirection?: string }
