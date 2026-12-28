// Every server call the pages use. Queries read and cache; mutations change and then refresh.
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { Campus, CheckInInput, History, Insights, Plan, Settings, Signals, Task, TaskInput, User } from '../types';
import { api, ApiError } from './client';

export const useMe = () =>
  useQuery({
    queryKey: ['me'],
    queryFn: async () => {
      try {
        return await api<User>('/auth/me');
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null; // signed out
        throw error;
      }
    },
    staleTime: Infinity,
  });

export function useSignIn(path: '/auth/login' | '/auth/register' | '/auth/demo') {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: { email: string; password: string; fullName?: string } | void) => api<User>(path, 'POST', body),
    onSuccess: (user) => client.setQueryData(['me'], user),
  });
}

/** Signing out and deleting the account both end with an empty cache, so the next person sees nothing. */
function useLeave<T>(request: (input: T) => Promise<void>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: request,
    onSuccess: () => {
      client.removeQueries({ predicate: (query) => query.queryKey[0] !== 'me' });
      client.setQueryData(['me'], null);
    },
  });
}
export const useSignOut = () => useLeave<void>(() => api('/auth/logout', 'POST'));
export const useDeleteAccount = () => useLeave<string>((password) => api('/account/delete', 'POST', { password }));

const useGet = <T,>(path: string) => useQuery({ queryKey: [path], queryFn: () => api<T>(path) });
export const useTasks = () => useGet<Task[]>('/tasks');
export const usePlan = () => useGet<Plan>('/plan');
export const useHistory = () => useGet<History>('/checkins');
export const useSignals = () => useGet<Signals>('/signals');
export const useInsights = () => useGet<Insights>('/insights');
export const useCampus = () => useGet<Campus>('/campus');
export const useSettings = () => useGet<Settings>('/account/settings');

/** Tasks, check-ins and settings all change the plan and the signals, so everything but the user is loaded again. */
function useChange<T>(request: (input: T) => Promise<unknown>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: request,
    onSuccess: () => client.invalidateQueries({ predicate: (query) => query.queryKey[0] !== 'me' }),
  });
}
export const useSaveTask = (id?: number) =>
  useChange<TaskInput>((task) => (id ? api(`/tasks/${id}`, 'PUT', task) : api('/tasks', 'POST', task)));
export const useDeleteTask = () => useChange<number>((id) => api(`/tasks/${id}`, 'DELETE'));
export const useHour = () => useChange<{ id: number; add: boolean }>(({ id, add }) => api(`/tasks/${id}/hours`, add ? 'POST' : 'DELETE'));
export const useSaveCheckIn = () => useChange<{ day: string; values: CheckInInput }>(({ day, values }) => api(`/checkins/${day}`, 'PUT', values));
export const useSaveSettings = () => useChange<Settings>((settings) => api('/account/settings', 'PUT', settings));
