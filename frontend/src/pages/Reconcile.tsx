import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { Badge, Button, Card, ErrorBox, Field, Input, inputCls, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useProjectionStatus, useRun, useRuns } from '../lib/queries'
import { api } from '../lib/api'
import type { ItemStatus, Reconciliation, ReconciliationItem, RunKind } from '../lib/types'
import { BankReconcile } from './BankReconcile'

/** Una operación por línea: externalId,monto,moneda (la cabecera es opcional). */
function parseItems(text: string) {
  return text
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l && !/^externalid/i.test(l))
    .map((l) => {
      const [externalId, amount, currency] = l.split(/[,;\t]/).map((p) => p.trim())
      return { externalId, amount, currency: (currency ?? 'PEN').toUpperCase() }
    })
}

const day = (offset = 0) => new Date(Date.now() + offset * 86_400_000).toISOString().slice(0, 10)

export function Reconcile() {
  const { runId } = useParams()
  const nav = useNavigate()
  const qc = useQueryClient()
  const [mode, setMode] = useState<RunKind>('SOURCE')
  const [source, setSource] = useState('')
  const [eventType, setEventType] = useState('')
  const [from, setFrom] = useState(day(-30))
  const [to, setTo] = useState(day(1))
  const [text, setText] = useState('')
  const run = useMutation({
    mutationFn: () =>
      api<Reconciliation>('/api/reconciliations', {
        method: 'POST',
        body: { sourceSystem: source, eventType: eventType.trim() || undefined, from: `${from}T00:00:00Z`, to: `${to}T00:00:00Z`, items: parseItems(text) },
      }),
    onSuccess: (r) => { void qc.invalidateQueries({ queryKey: ['runs'] }); nav(`/reconcile/${r.runId}`) },
  })
  const submit = (e: FormEvent) => { e.preventDefault(); run.mutate() }

  return (
    <>
      <PageTitle>Conciliación</PageTitle>
      <ProjectionNotice />
      <Card
        title={mode === 'SOURCE' ? 'Sistema de origen' : 'Extracto bancario'}
        actions={
          <div className="flex gap-1">
            <Button type="button" variant={mode === 'SOURCE' ? 'primary' : 'ghost'} onClick={() => setMode('SOURCE')}>Origen</Button>
            <Button type="button" variant={mode === 'BANK' ? 'primary' : 'ghost'} onClick={() => setMode('BANK')}>Banco</Button>
          </div>
        }
      >
        {mode === 'BANK' ? <BankReconcile /> : (
          <>
        <p className="mb-3 text-sm text-gray-600">
          Pega las operaciones tal como las tiene el sistema de origen y compáralas con lo contabilizado en el ledger.
          Se emparejan por identificador y moneda; el monto se compara en valor absoluto.
        </p>
        <form onSubmit={submit} className="grid gap-3 sm:grid-cols-3">
          <Field label="Sistema de origen"><Input required value={source} onChange={(e) => setSource(e.target.value)} placeholder="pos" /></Field>
          <Field label="Tipo de evento (opcional)"><Input value={eventType} onChange={(e) => setEventType(e.target.value)} placeholder="solo operaciones de este tipo" /></Field>
          <Field label="Desde (incluye)"><Input type="date" required value={from} onChange={(e) => setFrom(e.target.value)} /></Field>
          <Field label="Hasta (excluye)"><Input type="date" required value={to} onChange={(e) => setTo(e.target.value)} /></Field>
          <div className="sm:col-span-3">
            <Field label="Operaciones: externalId,monto,moneda">
              <textarea required rows={8} className={`${inputCls} h-auto py-3 font-mono`} value={text} onChange={(e) => setText(e.target.value)} placeholder={'externalId,monto,moneda\nop-1,50.00,PEN\nop-2,20.00,PEN'} />
            </Field>
          </div>
          <div className="space-y-2 sm:col-span-3">
            <ErrorBox error={run.error} />
            <Button disabled={run.isPending}>Conciliar</Button>
          </div>
        </form>
          </>
        )}
      </Card>

      <Runs />
      {runId && <RunDetail id={runId} />}
    </>
  )
}

const STATUS: Record<ItemStatus, [string, 'warning' | 'success' | 'gray']> = {
  OPEN: ['Pendiente', 'warning'],
  RESOLVED: ['Resuelta', 'success'],
  IGNORED: ['Ignorada', 'gray'],
}
const KIND = { MISSING: 'Falta en el ledger', UNEXPECTED: 'Sobra en el ledger', MISMATCH: 'Monto distinto' }
const BANK_KIND = { MISSING: 'Está en el banco, falta en el ledger', UNEXPECTED: 'Está en el ledger, no en el banco', MISMATCH: 'Monto distinto' }
const RUN_KIND: Record<RunKind, string> = { SOURCE: 'Origen', BANK: 'Banco' }

function ProjectionNotice() {
  const status = useProjectionStatus()
  if (status.isError) return <p className="mb-3 text-sm text-red-600">No se pudo consultar hasta cuándo llegan los datos del ledger.</p>
  if (!status.data) return null
  const last = status.data.lastEntryPostedAt
  return (
    <p className="mb-3 text-sm text-gray-600">
      {last
        ? `Datos del ledger hasta ${formatDateTime(last)}. Un asiento más reciente puede aparecer como faltante.`
        : 'Todavía no ha llegado ningún asiento del ledger a este servicio.'}
    </p>
  )
}

function Runs() {
  const runs = useRuns()
  if (!runs.data?.length) return null
  return (
    <Card title="Corridas anteriores">
      <Table>
        <thead className="border-b border-gray-200"><tr><Th>Fecha</Th><Th>Tipo</Th><Th>Sistema o cuenta</Th><Th right>Coinciden</Th><Th right>Pendientes</Th><Th right>Resueltas</Th><Th right>Ignoradas</Th></tr></thead>
        <tbody className="divide-y divide-gray-100">
          {runs.data.map((r) => (
            <tr key={r.id}>
              <Td><Link className="underline" to={`/reconcile/${r.id}`}>{formatDateTime(r.createdAt)}</Link></Td>
              <Td>{RUN_KIND[r.kind]}</Td><Td mono>{r.sourceSystem}</Td><Td right>{r.matched}</Td><Td right>{r.open}</Td><Td right>{r.resolved}</Td><Td right>{r.ignored}</Td>
            </tr>
          ))}
        </tbody>
      </Table>
    </Card>
  )
}

function RunDetail({ id }: { id: string }) {
  const run = useRun(id)
  if (run.isLoading) return <Loading />
  if (!run.data) return <ErrorBox error={run.error} />
  const r = run.data
  return (
    <Card title={`${r.kind === 'BANK' ? 'Extracto de' : 'Corrida de'} ${r.sourceSystem}`}>
      <p className="mb-4 flex items-center gap-3 text-sm text-gray-600">
        <Badge tone={r.items.length === 0 ? 'success' : 'error'}>{r.items.length === 0 ? 'Todo coincide' : `${r.items.length} diferencia(s)`}</Badge>
        {r.matched} {r.kind === 'BANK' ? 'movimiento(s)' : 'operación(es)'} coinciden · {formatDateTime(r.createdAt)}
      </p>
      <div className="space-y-3">
        {r.items.map((i) => <ItemRow key={i.id} item={i} kind={r.kind} />)}
      </div>
      <p className="mt-3 text-xs text-gray-500">
        Marcar una diferencia no cambia el ledger. Para corregir un monto, reversa el asiento y crea uno nuevo indicando qué operación corrige.
      </p>
    </Card>
  )
}

function ItemRow({ item, kind }: { item: ReconciliationItem; kind: RunKind }) {
  const qc = useQueryClient()
  const [note, setNote] = useState(item.note ?? '')
  const set = useMutation({
    mutationFn: (status: ItemStatus) => api<ReconciliationItem>(`/api/reconciliations/items/${item.id}`, { method: 'PATCH', body: { status, note } }),
    onSuccess: () => { void qc.invalidateQueries({ queryKey: ['runs'] }) },
  })
  const [label, tone] = STATUS[item.status]
  return (
    <div className="rounded-lg border border-gray-200 p-3 text-sm">
      <div className="flex flex-wrap items-center gap-3">
        <Badge tone={tone}>{label}</Badge>
        <span className="font-medium">{(kind === 'BANK' ? BANK_KIND : KIND)[item.kind]}</span>
        <span className="font-mono">{item.externalId}</span>
        <span className="text-gray-600">{item.currency} · {kind === 'BANK' ? 'banco' : 'origen'} {item.coreAmount ?? '—'} · ledger {item.ledgerAmount ?? '—'}</span>
      </div>
      <div className="mt-2 flex flex-wrap gap-2">
        <Input className="min-w-64 flex-1" placeholder="Nota (obligatoria para resolver o ignorar)" value={note} onChange={(e) => setNote(e.target.value)} />
        {item.status === 'OPEN' ? (
          <>
            <Button disabled={set.isPending} onClick={() => set.mutate('RESOLVED')}>Resolver</Button>
            <Button variant="ghost" disabled={set.isPending} onClick={() => set.mutate('IGNORED')}>Ignorar</Button>
          </>
        ) : (
          <Button variant="ghost" disabled={set.isPending} onClick={() => set.mutate('OPEN')}>Reabrir</Button>
        )}
      </div>
      <ErrorBox error={set.error} />
    </div>
  )
}
