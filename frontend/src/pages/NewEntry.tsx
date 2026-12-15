import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useMemo, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Card, ErrorBox, Field, Input, inputCls, Loading, PageTitle } from '../components/ui'
import { api } from '../lib/api'
import { Decimal, parseAmount } from '../lib/money'
import { useAccounts } from '../lib/queries'
import type { Entry, Side } from '../lib/types'

interface Row { accountId: string; side: Side; amount: string }
const blank = (side: Side): Row => ({ accountId: '', side, amount: '' })

export function NewEntry() {
  const nav = useNavigate()
  const qc = useQueryClient()
  const accounts = useAccounts()
  const [description, setDescription] = useState('')
  const [sourceSystem, setSourceSystem] = useState('UI')
  const [adjusts, setAdjusts] = useState('')
  const [occurredAt, setOccurredAt] = useState(() => new Date().toISOString().slice(0, 16))
  const [rows, setRows] = useState<Row[]>([blank('DEBIT'), blank('CREDIT')])
  // El externalId se fija al abrir el formulario: reenviar el mismo asiento no lo duplica.
  const [externalId] = useState(() => crypto.randomUUID())

  const byId = useMemo(() => new Map((accounts.data ?? []).map((a) => [a.id, a])), [accounts.data])

  // DEBE = HABER por moneda, igual que el dominio; el backend sigue siendo quien manda.
  const totals = useMemo(() => {
    const t = new Map<string, { debit: Decimal; credit: Decimal }>()
    for (const r of rows) {
      const amount = parseAmount(r.amount)
      const cur = byId.get(r.accountId)?.currency
      if (!amount || !cur) continue
      const e = t.get(cur) ?? { debit: new Decimal(0), credit: new Decimal(0) }
      if (r.side === 'DEBIT') e.debit = e.debit.plus(amount)
      else e.credit = e.credit.plus(amount)
      t.set(cur, e)
    }
    return t
  }, [rows, byId])

  const complete = rows.every((r) => r.accountId && parseAmount(r.amount))
  const balanced = totals.size > 0 && [...totals.values()].every((t) => t.debit.eq(t.credit))
  const valid = complete && balanced && rows.length >= 2 && description.trim().length > 0

  const post = useMutation({
    mutationFn: () =>
      api<Entry>('/api/entries', {
        method: 'POST',
        body: {
          sourceSystem: sourceSystem.trim() || 'UI',
          externalId,
          metadata: adjusts.trim() ? { adjusts: adjusts.trim() } : {},
          description,
          occurredAt: new Date(occurredAt).toISOString(),
          lines: rows.map((r) => ({ accountId: r.accountId, side: r.side, amount: r.amount.trim() })),
        },
      }),
    onSuccess: (entry) => { void qc.invalidateQueries(); nav(`/entries/${entry.id}`) },
  })

  const setRow = (i: number, patch: Partial<Row>) => setRows((rs) => rs.map((r, j) => (j === i ? { ...r, ...patch } : r)))
  const submit = (e: FormEvent) => { e.preventDefault(); if (valid) post.mutate() }

  if (accounts.isLoading) return <Loading />

  return (
    <form onSubmit={submit} className="space-y-6">
      <PageTitle>Nuevo asiento</PageTitle>
      <Card title="Datos">
        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Descripción"><Input required maxLength={255} value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
          <Field label="Sistema de origen"><Input maxLength={60} value={sourceSystem} onChange={(e) => setSourceSystem(e.target.value)} /></Field>
          <Field label="Corrige la operación (opcional)"><Input maxLength={120} value={adjusts} onChange={(e) => setAdjusts(e.target.value)} placeholder="id de la operación en el origen" /></Field>
          <Field label="Fecha del hecho"><Input type="datetime-local" required value={occurredAt} onChange={(e) => setOccurredAt(e.target.value)} /></Field>
        </div>
      </Card>

      <Card title="Líneas" actions={<Button type="button" variant="ghost" onClick={() => setRows((r) => [...r, blank('DEBIT')])}>Añadir línea</Button>}>
        <div className="space-y-2">
          {rows.map((r, i) => (
            <div key={i} className="grid grid-cols-[1fr_7rem_9rem_auto] gap-2">
              <select className={inputCls} value={r.accountId} onChange={(e) => setRow(i, { accountId: e.target.value })} aria-label="Cuenta">
                <option value="">Cuenta…</option>
                {(accounts.data ?? []).map((a) => <option key={a.id} value={a.id}>{a.code} — {a.name} ({a.currency})</option>)}
              </select>
              <select className={inputCls} value={r.side} onChange={(e) => setRow(i, { side: e.target.value as Side })} aria-label="Lado">
                <option value="DEBIT">Debe</option>
                <option value="CREDIT">Haber</option>
              </select>
              <Input inputMode="decimal" placeholder="0.00" value={r.amount} onChange={(e) => setRow(i, { amount: e.target.value })} aria-label="Monto" className="text-right" />
              <Button type="button" variant="ghost" disabled={rows.length <= 2} onClick={() => setRows((rs) => rs.filter((_, j) => j !== i))} aria-label="Quitar línea">✕</Button>
            </div>
          ))}
        </div>

        <div className="mt-4 space-y-1 border-t border-gray-200 pt-3 text-sm">
          {[...totals].map(([cur, t]) => (
            <p key={cur} className={t.debit.eq(t.credit) ? 'text-success-700' : 'text-error-600'}>
              {cur}: Debe {t.debit.toFixed()} · Haber {t.credit.toFixed()}
              {t.debit.eq(t.credit) ? ' ✓' : ` — diferencia ${t.debit.minus(t.credit).toFixed()}`}
            </p>
          ))}
          {totals.size === 0 && <p className="text-gray-500">Elige cuentas y montos.</p>}
        </div>
      </Card>

      <ErrorBox error={post.error} />
      <Button disabled={!valid || post.isPending}>Contabilizar</Button>
    </form>
  )
}
