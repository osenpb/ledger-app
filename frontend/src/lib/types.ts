export type AccountType = 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE'
export type Side = 'DEBIT' | 'CREDIT'

export const ACCOUNT_TYPES: AccountType[] = ['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE']

export interface Account {
  id: string
  code: string
  name: string
  type: AccountType
  currency: string
  allowsNegative: boolean
  balance: string
}

export interface EntryLine {
  accountId: string
  side: Side
  amount: string
  balanceAfter: string
}

export interface Entry {
  id: string
  sourceSystem: string
  externalId: string
  description: string
  occurredAt: string
  postedAt: string
  reversesEntryId: string | null
  metadata: Record<string, string>
  lines: EntryLine[]
}

export interface StatementLine {
  id: number
  entryId: string
  description: string
  occurredAt: string
  side: Side
  amount: string
  balanceAfter: string
}

export interface Statement {
  items: StatementLine[]
  nextAfter: number | null
}

export interface Integrity {
  consistent: boolean
  mismatches: { accountId: string; stored: string; computed: string }[]
}

export interface PostingRule {
  sourceSystem: string
  eventType: string
  debitAccount: string
  creditAccount: string
}

export interface Reconciliation {
  runId: string
  consistent: boolean
  matched: number
  missingInLedger: { externalId: string; currency: string; amount: string }[]
  unexpectedInLedger: { externalId: string; currency: string; amount: string }[]
  amountMismatches: { externalId: string; currency: string; coreAmount: string; ledgerAmount: string }[]
}

export interface EntrySummary {
  id: string
  sourceSystem: string
  externalId: string
  description: string
  occurredAt: string
  postedAt: string
  reversesEntryId: string | null
  currency: string
  amount: string
}

export interface EntryNotice {
  id: string
  sourceSystem: string
  externalId: string
  description: string
  postedAt: string
  reversesEntryId: string | null
}

export type ItemStatus = 'OPEN' | 'RESOLVED' | 'IGNORED'

export interface ReconciliationItem {
  id: string
  kind: 'MISSING' | 'UNEXPECTED' | 'MISMATCH'
  externalId: string
  currency: string
  coreAmount: string | null
  ledgerAmount: string | null
  status: ItemStatus
  note: string | null
  resolvedAt: string | null
}

export type RunKind = 'SOURCE' | 'BANK'

export interface ReconciliationRun {
  id: string
  kind: RunKind
  sourceSystem: string
  from: string
  to: string
  createdAt: string
  matched: number
  items: ReconciliationItem[]
}

export interface RunSummary {
  id: string
  kind: RunKind
  sourceSystem: string
  from: string
  to: string
  createdAt: string
  matched: number
  open: number
  resolved: number
  ignored: number
}

export type DeadLetterStatus = 'PENDING' | 'REPROCESSED' | 'DISCARDED'

export interface DeadLetter {
  id: string
  originalTopic: string
  key: string | null
  payload: string
  error: string | null
  receivedAt: string
  status: DeadLetterStatus
  attempts: number
  lastError: string | null
  resolvedAt: string | null
  note: string | null
}

export interface ClosedPeriod {
  id: string
  closedThrough: string
  closedAt: string
  note: string | null
}

export interface ReportLine { code: string; name: string; amount: string }

export interface BalanceSheet {
  asOf: string
  currencies: {
    currency: string
    assets: ReportLine[]
    liabilities: ReportLine[]
    equity: ReportLine[]
    currentEarnings: string
    totalAssets: string
    totalLiabilities: string
    totalEquity: string
    balanced: boolean
  }[]
}

export interface IncomeStatement {
  from: string
  to: string
  currencies: {
    currency: string
    revenue: ReportLine[]
    expenses: ReportLine[]
    totalRevenue: string
    totalExpenses: string
    netIncome: string
  }[]
}

export interface TrialBalance {
  asOf: string | null
  rows: { accountId: string; code: string; name: string; type: string; currency: string; debit: string; credit: string }[]
  totals: { currency: string; debit: string; credit: string; balanced: boolean }[]
}

/** Montos con signo: positivo entra a la cuenta banco, negativo sale. */
export interface BankReconciliation {
  runId: string
  consistent: boolean
  matched: number
  currency: string
  missingInLedger: { date: string; reference: string | null; amount: string }[]
  unexpectedInLedger: { entryId: string; externalId: string; occurredAt: string; amount: string }[]
}

export interface StatementFormat {
  saved?: boolean
  delimiter: string
  dateColumn: string
  referenceColumn: string | null
  amountColumn: string | null
  creditColumn: string | null
  debitColumn: string | null
  dateFormat: string
  decimalSeparator: string
  skipRows: number
}
