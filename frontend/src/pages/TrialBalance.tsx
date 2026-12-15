import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Badge, Button, Card, ErrorBox, Field, Input, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { api } from '../lib/api'
import { formatDateTime } from '../lib/format'
import { usePeriods, useTrialBalance } from '../lib/queries'
import type { ClosedPeriod } from '../lib/types'

export function TrialBalancePage() {
  const [asOf, setAsOf] = useState('')
  const tb = useTrialBalance(asOf)
  return (
    <>
      <PageTitle>Balance de comprobación</PageTitle>
      <Card title="Débitos y créditos por cuenta">
        <div className="mb-4 max-w-xs">
          <Field label="Hasta (incluye el día; vacío = todo)"><Input type="date" value={asOf} onChange={(e) => setAsOf(e.target.value)} /></Field>
        </div>
        {tb.isLoading && <Loading />}
        <ErrorBox error={tb.error} />
        {tb.data && (
          <>
            <Table>
              <thead className="border-b border-gray-200"><tr><Th>Cuenta</Th><Th>Moneda</Th><Th right>Debe</Th><Th right>Haber</Th></tr></thead>
              <tbody className="divide-y divide-gray-100">
                {tb.data.rows.map((r) => (
                  <tr key={r.accountId}><Td>{r.code} <span className="text-gray-500">{r.name}</span></Td><Td>{r.currency}</Td><Td right>{r.debit}</Td><Td right>{r.credit}</Td></tr>
                ))}
              </tbody>
              <tfoot className="border-t border-gray-300">
                {tb.data.totals.map((t) => (
                  <tr key={t.currency} className="font-semibold">
                    <Td>Total <Badge tone={t.balanced ? 'success' : 'error'}>{t.balanced ? 'Cuadra' : 'No cuadra'}</Badge></Td>
                    <Td>{t.currency}</Td><Td right>{t.debit}</Td><Td right>{t.credit}</Td>
                  </tr>
                ))}
              </tfoot>
            </Table>
          </>
        )}
      </Card>
      <Periods />
    </>
  )
}

function Periods() {
  const periods = usePeriods()
  const qc = useQueryClient()
  const [through, setThrough] = useState('')
  const [note, setNote] = useState('')
  const [confirm, setConfirm] = useState(false)
  const close = useMutation({
    mutationFn: () => api<ClosedPeriod>('/api/periods/close', { method: 'POST', body: { through: `${through}T00:00:00Z`, note } }),
    onSuccess: () => { setConfirm(false); setThrough(''); setNote(''); void qc.invalidateQueries({ queryKey: ['periods'] }) },
  })
  const submit = (e: FormEvent) => { e.preventDefault(); if (confirm) close.mutate(); else setConfirm(true) }
  const current = periods.data?.[0]
  return (
    <Card title="Cierre de períodos">
      <p className="mb-3 text-sm text-gray-600">
        {current ? <>Cerrado hasta <strong>{formatDateTime(current.closedThrough)}</strong>. No se aceptan asientos con fecha anterior.</> : 'No hay períodos cerrados.'}
        {' '}El cierre no se puede deshacer: para corregir algo cerrado se registra un ajuste con fecha posterior.
      </p>
      <form onSubmit={submit} className="grid gap-3 sm:grid-cols-3">
        <Field label="Cerrar hasta (excluye esta fecha)"><Input type="date" required value={through} onChange={(e) => { setThrough(e.target.value); setConfirm(false) }} /></Field>
        <div className="sm:col-span-2"><Field label="Nota (opcional)"><Input maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} /></Field></div>
        <div className="space-y-2 sm:col-span-3">
          <ErrorBox error={close.error} />
          <Button variant="danger" disabled={close.isPending || !through}>{confirm ? `Confirmar cierre hasta ${through}` : 'Cerrar período'}</Button>
        </div>
      </form>
      {!!periods.data?.length && (
        <div className="mt-4">
          <Table>
            <thead className="border-b border-gray-200"><tr><Th>Cerrado hasta</Th><Th>Registrado</Th><Th>Nota</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              {periods.data.map((p) => <tr key={p.id}><Td>{formatDateTime(p.closedThrough)}</Td><Td>{formatDateTime(p.closedAt)}</Td><Td>{p.note ?? ''}</Td></tr>)}
            </tbody>
          </Table>
        </div>
      )}
    </Card>
  )
}
