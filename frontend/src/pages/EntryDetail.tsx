import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Button, Card, ErrorBox, Field, Input, Loading, Table, Td, Th } from '../components/ui'
import { api } from '../lib/api'
import { useAuth } from '../lib/auth'
import { formatDateTime } from '../lib/format'
import { useAccounts, useEntry } from '../lib/queries'
import type { Entry } from '../lib/types'

function Reverse({ entry }: { entry: Entry }) {
  const qc = useQueryClient()
  const [description, setDescription] = useState(`Reversa de: ${entry.description}`.slice(0, 255))
  const reverse = useMutation({
    mutationFn: () =>
      api<Entry>(`/api/entries/${entry.id}/reversals`, {
        method: 'POST',
        // Sin sistema ni id, la reversa hereda los del original (cuenta en su conciliación) y no se duplica.
        body: { description, occurredAt: new Date().toISOString() },
      }),
    onSuccess: () => void qc.invalidateQueries(),
  })
  const submit = (e: FormEvent) => { e.preventDefault(); reverse.mutate() }
  return (
    <form onSubmit={submit} className="space-y-3">
      <Field label="Descripción de la reversa"><Input required maxLength={255} value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
      <ErrorBox error={reverse.error} />
      {reverse.data && <p className="text-sm text-success-700">Reversa registrada: <Link className="underline" to={`/entries/${reverse.data.id}`}>ver asiento</Link></p>}
      <Button variant="danger" disabled={reverse.isPending}>Reversar asiento</Button>
    </form>
  )
}

export function EntryDetail() {
  const { id = '' } = useParams()
  const { can } = useAuth()
  const entry = useEntry(id)
  const accounts = useAccounts()
  const byId = new Map((accounts.data ?? []).map((a) => [a.id, a]))
  const e = entry.data

  return (
    <>
      <Link to="/" className="text-sm text-brand-500 hover:underline">← Cuentas</Link>
      {entry.isLoading && <Loading />}
      <ErrorBox error={entry.error} />
      {e && (
        <>
          <Card>
            <h1 className="text-xl font-semibold text-gray-800">{e.description}</h1>
            <dl className="mt-2 grid gap-x-6 gap-y-1 text-sm sm:grid-cols-2">
              <div><dt className="inline text-gray-500">Origen: </dt><dd className="inline font-mono">{e.sourceSystem} / {e.externalId}</dd></div>
              <div><dt className="inline text-gray-500">Ocurrió: </dt><dd className="inline">{formatDateTime(e.occurredAt)}</dd></div>
              <div><dt className="inline text-gray-500">Contabilizado: </dt><dd className="inline">{formatDateTime(e.postedAt)}</dd></div>
              {Object.entries(e.metadata ?? {}).map(([k, v]) => (
                <div key={k}><dt className="inline text-gray-500">{k}: </dt><dd className="inline font-mono text-xs">{v}</dd></div>
              ))}
              {e.reversesEntryId && <div><dt className="inline text-gray-500">Reversa de: </dt><dd className="inline"><Link className="text-brand-500 underline" to={`/entries/${e.reversesEntryId}`}>asiento original</Link></dd></div>}
            </dl>
          </Card>
          <Card title="Líneas">
            <Table>
              <thead className="border-b border-gray-200"><tr><Th>Cuenta</Th><Th right>Debe</Th><Th right>Haber</Th><Th right>Saldo después</Th></tr></thead>
              <tbody className="divide-y divide-gray-100">
                {e.lines.map((l, i) => {
                  const a = byId.get(l.accountId)
                  return (
                    <tr key={i}>
                      <Td><Link to={`/accounts/${l.accountId}`} className="text-brand-500 hover:underline">{a ? `${a.code} — ${a.name}` : l.accountId}</Link></Td>
                      <Td right>{l.side === 'DEBIT' ? l.amount : ''}</Td>
                      <Td right>{l.side === 'CREDIT' ? l.amount : ''}</Td>
                      <Td right>{l.balanceAfter}</Td>
                    </tr>
                  )
                })}
              </tbody>
            </Table>
          </Card>
          {!e.reversesEntryId && can('ledger:reverse') && (
            <Card title="Reversa"><Reverse entry={e} /></Card>
          )}
        </>
      )}
    </>
  )
}
