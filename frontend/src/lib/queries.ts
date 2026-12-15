import { useQuery } from '@tanstack/react-query'
import { api } from './api'
import type { BalanceSheet, IncomeStatement, Account, ClosedPeriod, TrialBalance, DeadLetter, ReconciliationRun, RunSummary, Entry, EntrySummary, Integrity, PostingRule, Statement, StatementFormat } from './types'

export const useAccounts = () => useQuery({ queryKey: ['accounts'], queryFn: () => api<Account[]>('/api/accounts') })

export const useAccount = (id: string) =>
  useQuery({ queryKey: ['accounts', id], queryFn: () => api<Account>(`/api/accounts/${id}`) })

export const useEntry = (id: string) =>
  useQuery({ queryKey: ['entries', id], queryFn: () => api<Entry>(`/api/entries/${id}`) })

export const useIntegrity = () => useQuery({ queryKey: ['integrity'], queryFn: () => api<Integrity>('/api/integrity') })

export const statementPage = (id: string, after: number) =>
  api<Statement>(`/api/accounts/${id}/lines?after=${after}&limit=50`)

export const usePostingRules = () =>
  useQuery({ queryKey: ['posting-rules'], queryFn: () => api<PostingRule[]>('/api/posting-rules') })

export const useRecentEntries = () =>
  useQuery({ queryKey: ['feed'], queryFn: () => api<EntrySummary[]>('/api/entries?limit=50') })

export const useRuns = () => useQuery({ queryKey: ['runs'], queryFn: () => api<RunSummary[]>('/api/reconciliations') })

export const useProjectionStatus = () =>
  useQuery({
    queryKey: ['projection-status'],
    queryFn: () => api<{ lastEntryPostedAt: string | null }>('/api/reconciliations/status'),
    refetchInterval: 15_000,
  })

export const useRun = (id: string | undefined) =>
  useQuery({ queryKey: ['runs', id], queryFn: () => api<ReconciliationRun>(`/api/reconciliations/${id}`), enabled: !!id })

export const useStatementFormat = (accountCode: string) =>
  useQuery({
    queryKey: ['bank-formats', accountCode],
    queryFn: () => api<StatementFormat>(`/api/bank-formats/${encodeURIComponent(accountCode)}`),
    enabled: !!accountCode,
  })

export const useDeadLetters = () =>
  useQuery({ queryKey: ['dead-letters'], queryFn: () => api<DeadLetter[]>('/api/dead-letters?limit=100'), refetchInterval: 10_000 })

export const useTrialBalance = (asOf: string) =>
  useQuery({
    queryKey: ['trial-balance', asOf],
    queryFn: () => api<TrialBalance>(`/api/trial-balance${asOf ? `?asOf=${encodeURIComponent(`${asOf}T23:59:59.999999Z`)}` : ''}`),
  })

export const useBalanceSheet = (asOf: string) =>
  useQuery({
    queryKey: ['balance-sheet', asOf],
    queryFn: () => api<BalanceSheet>(`/api/reports/balance-sheet${asOf ? `?asOf=${encodeURIComponent(`${asOf}T23:59:59.999999Z`)}` : ''}`),
  })

export const useIncomeStatement = (from: string, to: string) =>
  useQuery({
    queryKey: ['income-statement', from, to],
    queryFn: () => api<IncomeStatement>(`/api/reports/income-statement?from=${encodeURIComponent(`${from}T00:00:00Z`)}&to=${encodeURIComponent(`${to}T00:00:00Z`)}`),
    enabled: !!from && !!to && from < to,
  })

export const useReportsStatus = () =>
  useQuery({
    queryKey: ['reports-status'],
    queryFn: () => api<{ lastEntryPostedAt?: string }>('/api/reports/status'),
    refetchInterval: 15_000,
  })

export const usePeriods = () => useQuery({ queryKey: ['periods'], queryFn: () => api<ClosedPeriod[]>('/api/periods') })

export const usePendingDeadLetters = () =>
  useQuery({
    queryKey: ['dead-letters', 'pending-count'],
    queryFn: () => api<{ pending: number }>('/api/dead-letters/pending-count').then((r) => r.pending),
    refetchInterval: 10_000,
  })
