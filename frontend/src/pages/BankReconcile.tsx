import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type ChangeEvent, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, ErrorBox, Field, Input, inputCls } from '../components/ui'
import { api } from '../lib/api'
import { useAccounts, useStatementFormat } from '../lib/queries'
import type { BankReconciliation, StatementFormat } from '../lib/types'

const day = (offset = 0) => new Date(Date.now() + offset * 86_400_000).toISOString().slice(0, 10)

export function BankReconcile() {
  const nav = useNavigate()
  const qc = useQueryClient()
  const accounts = useAccounts()
  const banks = (accounts.data ?? []).filter((a) => a.type === 'ASSET')
  const [code, setCode] = useState('')
  const [from, setFrom] = useState(day(-30))
  const [to, setTo] = useState(day(1))
  const [zone, setZone] = useState(Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC')
  const [tolerance, setTolerance] = useState('1')
  const [file, setFile] = useState<{ name: string; text: string } | null>(null)

  const run = useMutation({
    mutationFn: () => {
      const q = new URLSearchParams({ accountCode: code, from, to, zone, toleranceDays: tolerance })
      return api<BankReconciliation>(`/api/bank-reconciliations?${q}`, { method: 'POST', csv: file!.text })
    },
    onSuccess: (r) => { void qc.invalidateQueries({ queryKey: ['runs'] }); nav(`/reconcile/${r.runId}`) },
  })
  const submit = (e: FormEvent) => { e.preventDefault(); run.mutate() }
  const pick = async (e: ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0]
    setFile(f ? { name: f.name, text: await f.text() } : null)
  }

  return (
    <>
      <p className="mb-3 text-sm text-gray-600">
        Sube el extracto CSV del banco y compáralo con los movimientos de la cuenta banco del ledger. Se empareja uno a uno por monto
        exacto y fecha; el monto lleva signo (positivo entra, negativo sale).
      </p>
      <form onSubmit={submit} className="grid gap-3 sm:grid-cols-3">
        <Field label="Cuenta banco">
          <select required className={inputCls} value={code} onChange={(e) => setCode(e.target.value)}>
            <option value="">Elige una cuenta…</option>
            {banks.map((a) => <option key={a.id} value={a.code}>{a.code} · {a.name} ({a.currency})</option>)}
          </select>
        </Field>
        <Field label="Desde (incluye)"><Input type="date" required value={from} onChange={(e) => setFrom(e.target.value)} /></Field>
        <Field label="Hasta (excluye)"><Input type="date" required value={to} onChange={(e) => setTo(e.target.value)} /></Field>
        <Field label="Zona horaria del banco"><Input required value={zone} onChange={(e) => setZone(e.target.value)} placeholder="America/Lima" /></Field>
        <Field label="Tolerancia de fecha (días, 0 a 5)">
          <Input type="number" min={0} max={5} required value={tolerance} onChange={(e) => setTolerance(e.target.value)} />
        </Field>
        <Field label="Extracto (CSV)"><input required type="file" accept=".csv,text/csv,text/plain" className={inputCls} onChange={pick} /></Field>
        {file && <p className="text-xs text-gray-500 sm:col-span-3">{file.name} · {file.text.split(/\r?\n/).filter(Boolean).length} línea(s)</p>}
        <div className="space-y-2 sm:col-span-3">
          <ErrorBox error={run.error} />
          <Button disabled={run.isPending || !file}>Conciliar</Button>
        </div>
      </form>
      {code && <FormatEditor key={code} accountCode={code} />}
    </>
  )
}

/** El formato del extracto de la cuenta: cómo se leen las columnas del CSV. Sin uno guardado, rige el de por defecto. */
function FormatEditor({ accountCode }: { accountCode: string }) {
  const qc = useQueryClient()
  const { data, isLoading } = useStatementFormat(accountCode)
  if (isLoading || !data) return null
  return <FormatForm key={String(data.saved)} accountCode={accountCode} initial={data} onChanged={() => qc.invalidateQueries({ queryKey: ['bank-formats', accountCode] })} />
}

function FormatForm({ accountCode, initial, onChanged }: { accountCode: string; initial: StatementFormat; onChanged: () => unknown }) {
  const [f, setF] = useState<StatementFormat>(initial)
  const [split, setSplit] = useState(initial.amountColumn === null)
  const set = <K extends keyof StatementFormat>(key: K, value: StatementFormat[K]) => setF((p) => ({ ...p, [key]: value }))
  const text = (key: 'referenceColumn' | 'amountColumn' | 'creditColumn' | 'debitColumn') => ({
    value: f[key] ?? '',
    onChange: (e: ChangeEvent<HTMLInputElement>) => set(key, e.target.value),
  })
  const url = `/api/bank-formats/${encodeURIComponent(accountCode)}`

  const save = useMutation({
    mutationFn: () => {
      const { saved, ...body } = f
      void saved
      return api<StatementFormat>(url, {
        method: 'PUT',
        body: split ? { ...body, amountColumn: null } : { ...body, creditColumn: null, debitColumn: null },
      })
    },
    onSuccess: () => onChanged(),
  })
  const reset = useMutation({ mutationFn: () => api<void>(url, { method: 'DELETE' }), onSuccess: () => onChanged() })

  return (
    <details className="mt-4 rounded-lg border border-gray-200 p-3" open={!initial.saved}>
      <summary className="cursor-pointer text-sm font-medium">
        Formato del extracto {initial.saved ? '(guardado para esta cuenta)' : '(por defecto, sin guardar)'}
      </summary>
      <div className="mt-3 grid gap-3 sm:grid-cols-3">
        <Field label="Separador"><Input maxLength={1} required value={f.delimiter} onChange={(e) => set('delimiter', e.target.value)} /></Field>
        <Field label="Columna de fecha"><Input required value={f.dateColumn} onChange={(e) => set('dateColumn', e.target.value)} /></Field>
        <Field label="Formato de fecha"><Input required value={f.dateFormat} onChange={(e) => set('dateFormat', e.target.value)} placeholder="dd/MM/yyyy" /></Field>
        <Field label="Columna de referencia (opcional)"><Input {...text('referenceColumn')} /></Field>
        <Field label="Decimal">
          <select className={inputCls} value={f.decimalSeparator} onChange={(e) => set('decimalSeparator', e.target.value)}>
            <option value=".">Punto (1,234.50)</option>
            <option value=",">Coma (1.234,50)</option>
          </select>
        </Field>
        <Field label="Filas a saltar antes de la cabecera">
          <Input type="number" min={0} value={f.skipRows} onChange={(e) => set('skipRows', Math.max(0, Number(e.target.value) || 0))} />
        </Field>
        <Field label="Montos">
          <select className={inputCls} value={split ? 'split' : 'single'} onChange={(e) => setSplit(e.target.value === 'split')}>
            <option value="single">Una columna con signo</option>
            <option value="split">Columnas de cargo y abono</option>
          </select>
        </Field>
        {split ? (
          <>
            <Field label="Columna de abono (entra)"><Input required {...text('creditColumn')} /></Field>
            <Field label="Columna de cargo (sale)"><Input required {...text('debitColumn')} /></Field>
          </>
        ) : (
          <Field label="Columna de monto"><Input required {...text('amountColumn')} /></Field>
        )}
      </div>
      <div className="mt-3 space-y-2">
        <ErrorBox error={save.error ?? reset.error} />
        <div className="flex gap-2">
          <Button type="button" disabled={save.isPending} onClick={() => save.mutate()}>Guardar formato</Button>
          {initial.saved && <Button type="button" variant="ghost" disabled={reset.isPending} onClick={() => reset.mutate()}>Volver al de por defecto</Button>}
        </div>
      </div>
    </details>
  )
}
