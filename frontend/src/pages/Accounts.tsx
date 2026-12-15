import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Amount, Button, Card, ErrorBox, Field, Input, inputCls, Loading, PageTitle, Table, Td, Th, TypeBadge, typeLabel } from '../components/ui'
import { api } from '../lib/api'
import { useAuth } from '../lib/auth'
import { useAccounts } from '../lib/queries'
import { ACCOUNT_TYPES, type Account, type AccountType } from '../lib/types'

function NewAccount({ onDone }: { onDone: () => void }) {
  const qc = useQueryClient()
  const [form, setForm] = useState({ code: '', name: '', type: 'ASSET' as AccountType, currency: 'PEN', allowsNegative: false })
  const create = useMutation({
    mutationFn: () => api<Account>('/api/accounts', { method: 'POST', body: form }),
    onSuccess: () => { void qc.invalidateQueries({ queryKey: ['accounts'] }); onDone() },
  })
  const set = <K extends keyof typeof form>(k: K, v: (typeof form)[K]) => setForm((f) => ({ ...f, [k]: v }))
  const submit = (e: FormEvent) => { e.preventDefault(); create.mutate() }

  return (
    <form onSubmit={submit} className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
      <Field label="Código"><Input required maxLength={80} placeholder="expense:commissions" value={form.code} onChange={(e) => set('code', e.target.value)} /></Field>
      <Field label="Nombre"><Input required maxLength={160} value={form.name} onChange={(e) => set('name', e.target.value)} /></Field>
      <Field label="Tipo">
        <select className={inputCls} value={form.type} onChange={(e) => set('type', e.target.value as AccountType)}>
          {ACCOUNT_TYPES.map((t) => <option key={t} value={t}>{typeLabel(t)}</option>)}
        </select>
      </Field>
      <Field label="Moneda"><Input required pattern="[A-Z]{3}" maxLength={3} value={form.currency} onChange={(e) => set('currency', e.target.value.toUpperCase())} /></Field>
      <label className="flex items-end gap-2 pb-2 text-sm">
        <input type="checkbox" checked={form.allowsNegative} onChange={(e) => set('allowsNegative', e.target.checked)} /> Permite sobregiro
      </label>
      <div className="sm:col-span-2 lg:col-span-5 space-y-2">
        <ErrorBox error={create.error} />
        <Button disabled={create.isPending}>Crear cuenta</Button>
      </div>
    </form>
  )
}

export function Accounts() {
  const { can } = useAuth()
  const { data, isLoading, error } = useAccounts()
  const [creating, setCreating] = useState(false)
  const [filter, setFilter] = useState('')
  const rows = (data ?? []).filter((a) => `${a.code} ${a.name}`.toLowerCase().includes(filter.toLowerCase()))

  return (
    <>
      <PageTitle>Cuentas</PageTitle>
      {creating && <Card title="Nueva cuenta"><NewAccount onDone={() => setCreating(false)} /></Card>}
      <Card
        actions={
          <div className="flex gap-2">
            <Input placeholder="Buscar…" value={filter} onChange={(e) => setFilter(e.target.value)} className="!h-10 w-56" />
            {can('ledger:post') && <Button variant="ghost" onClick={() => setCreating((v) => !v)}>{creating ? 'Cerrar' : 'Nueva cuenta'}</Button>}
          </div>
        }
      >
        {isLoading && <Loading />}
        <ErrorBox error={error} />
        {data && (
          <Table>
              <thead className="border-b border-gray-200"><tr><Th>Código</Th><Th>Nombre</Th><Th>Tipo</Th><Th right>Saldo</Th></tr></thead>
              <tbody className="divide-y divide-gray-100">
                {rows.map((a) => (
                  <tr key={a.id} className="hover:bg-gray-50">
                    <Td mono><Link to={`/accounts/${a.id}`} className="text-brand-500 hover:underline">{a.code}</Link></Td>
                    <Td>{a.name}</Td>
                    <Td><TypeBadge type={a.type} /></Td>
                    <Td right>{a.currency} <Amount value={a.balance} /></Td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><Td>Sin cuentas.</Td><Td /><Td /><Td /></tr>}
              </tbody>
            </Table>
        )}
      </Card>
    </>
  )
}
