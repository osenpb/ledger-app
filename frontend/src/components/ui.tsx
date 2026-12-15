import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react'
import { ApiError } from '../lib/api'
import type { AccountType } from '../lib/types'

type Variant = 'primary' | 'ghost' | 'danger'

export function Button({ variant = 'primary', className = '', ...p }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: Variant }) {
  const styles: Record<Variant, string> = {
    primary: 'bg-brand-500 text-white shadow-theme-xs hover:bg-brand-600 disabled:bg-brand-200',
    ghost: 'border border-gray-300 bg-white text-gray-700 hover:bg-gray-50 disabled:opacity-50',
    danger: 'bg-error-600 text-white shadow-theme-xs hover:bg-error-700 disabled:bg-error-300',
  }
  return <button {...p} className={`rounded-lg px-4 py-2 text-sm font-medium disabled:cursor-not-allowed ${styles[variant]} ${className}`} />
}

export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="block">
      <span className="mb-1.5 block text-sm font-medium text-gray-700">{label}</span>
      {children}
    </label>
  )
}

export const inputCls =
  'h-11 w-full rounded-[10px] border border-gray-300 bg-white px-4 text-sm text-gray-800 shadow-theme-xs outline-hidden placeholder:text-gray-400 focus:border-brand-300 focus:ring-3 focus:ring-brand-500/20'

export function Input(p: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...p} className={`${inputCls} ${p.className ?? ''}`} />
}

export function Card({ title, actions, children }: { title?: string; actions?: ReactNode; children: ReactNode }) {
  return (
    <section className="rounded-2xl border border-gray-200 bg-white">
      {(title || actions) && (
        <header className="flex flex-wrap items-center justify-between gap-3 border-b border-gray-100 px-6 py-4">
          <h2 className="font-semibold text-gray-800">{title}</h2>
          {actions}
        </header>
      )}
      <div className="p-6">{children}</div>
    </section>
  )
}

export function PageTitle({ children, actions }: { children: ReactNode; actions?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h1 className="text-xl font-semibold text-gray-800">{children}</h1>
      {actions}
    </div>
  )
}

export function ErrorBox({ error }: { error: unknown }) {
  if (!error) return null
  const msg = error instanceof ApiError ? `${error.message} (${error.status})` : String(error)
  return <p role="alert" className="alert-error mb-0!">{msg}</p>
}

export function Loading() {
  return <p className="text-sm text-gray-500">Cargando…</p>
}

export function Amount({ value, negativeRed = true }: { value: string; negativeRed?: boolean }) {
  const neg = value.startsWith('-')
  return <span className={`tabular-nums ${neg && negativeRed ? 'text-error-600' : ''}`}>{value}</span>
}

const BADGE = {
  success: 'bg-success-50 text-success-700',
  warning: 'bg-warning-50 text-warning-700',
  error: 'bg-error-50 text-error-700',
  info: 'bg-blue-light-50 text-blue-light-700',
  brand: 'bg-brand-50 text-brand-700',
  purple: 'bg-theme-purple-500/10 text-theme-purple-500',
  gray: 'bg-gray-100 text-gray-700',
}

export function Badge({ tone = 'gray', children }: { tone?: keyof typeof BADGE; children: ReactNode }) {
  return <span className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-medium ${BADGE[tone]}`}>{children}</span>
}

const TYPE: Record<AccountType, [string, keyof typeof BADGE]> = {
  ASSET: ['Activo', 'info'],
  LIABILITY: ['Pasivo', 'warning'],
  EQUITY: ['Patrimonio', 'purple'],
  REVENUE: ['Ingreso', 'success'],
  EXPENSE: ['Gasto', 'error'],
}

export const typeLabel = (t: AccountType) => TYPE[t][0]

export function TypeBadge({ type }: { type: AccountType }) {
  return <Badge tone={TYPE[type][1]}>{TYPE[type][0]}</Badge>
}

export function Th({ children, right }: { children?: ReactNode; right?: boolean }) {
  return <th className={`px-4 py-3 text-xs font-medium text-gray-500 ${right ? 'text-right' : 'text-left'}`}>{children}</th>
}

export function Td({ children, right, mono }: { children?: ReactNode; right?: boolean; mono?: boolean }) {
  return <td className={`px-4 py-3.5 text-sm text-gray-600 ${right ? 'text-right tabular-nums' : ''} ${mono ? 'font-mono text-xs' : ''}`}>{children}</td>
}

export const Table = ({ children }: { children: ReactNode }) => (
  <div className="-mx-2 overflow-x-auto"><table className="w-full text-left">{children}</table></div>
)
