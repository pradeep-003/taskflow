import { api } from './api'
import type { Stats } from '../types'
export const dashboardService = { stats: async () => (await api.get<Stats>('/dashboard/stats')).data }
