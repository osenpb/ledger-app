import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Badge, Button, Card, ErrorBox, Input, Loading, PageTitle } from '../components/ui'
import { api } from '../lib/api'
import { formatDateTime } from '../lib/format'
import { useDeadLetters } from '../lib/queries'
import type { DeadLetter, DeadLetterStatus } from '../lib/types'

const STATUS: Record<DeadLetterStatus, [string, 'warning' | 'success' | 'gray']> = {
  PENDING: ['Pendiente', 'warning'],
  REPROCESSED: ['Reprocesado', 'success'],
  DISCARDED: ['Descartado', 'gray'],
}

export function DeadLetters() {
  const letters = useDeadLetters()
  return (
    <>
      <PageTitle>Mensajes fallidos</PageTitle>
      <p className="mb-4 max-w-3xl text-sm text-gray-600">
        Mensajes que el ledger no pudo contabilizar. Si la causa ya se arregló (por ejemplo, se creó la regla que faltaba), reprocésalos: no se duplican.
      </p>
      {letters.isLoading && <Loading />}
      <ErrorBox error={letters.error} />
      {letters.data?.length === 0 && <Card><p className="text-sm text-gray-600">No hay mensajes fallidos.</p></Card>}
      <div className="space-y-4">{letters.data?.map((l) => <Letter key={l.id} letter={l} />)}</div>
    </>
  )
}

function Letter({ letter }: { letter: DeadLetter }) {
  const qc = useQueryClient()
  const [note, setNote] = useState('')
  const done = () => { void qc.invalidateQueries({ queryKey: ['dead-letters'] }) }
  const reprocess = useMutation({ mutationFn: () => api<DeadLetter>(`/api/dead-letters/${letter.id}/reprocess`, { method: 'POST' }), onSuccess: done })
  const discard = useMutation({ mutationFn: () => api<DeadLetter>(`/api/dead-letters/${letter.id}/discard`, { method: 'POST', body: { note } }), onSuccess: done })
  const [label, tone] = STATUS[letter.status]
  const error = letter.lastError ?? letter.error
  return (
    <Card>
      <div className="flex flex-wrap items-center gap-3 text-sm">
        <Badge tone={tone}>{label}</Badge>
        <span className="font-mono">{letter.originalTopic}</span>
        <span className="text-gray-600">{formatDateTime(letter.receivedAt)} · {letter.attempts} intento(s)</span>
      </div>
      {error && <p className="mt-2 text-sm text-error-700">{error}</p>}
      {letter.note && <p className="mt-2 text-sm text-gray-600">Nota: {letter.note}</p>}
      <pre className="mt-2 max-h-40 overflow-auto rounded-lg bg-gray-50 p-3 text-xs">{letter.payload}</pre>
      {letter.status === 'PENDING' && (
        <div className="mt-3 flex flex-wrap gap-2">
          <Button disabled={reprocess.isPending} onClick={() => reprocess.mutate()}>Reprocesar</Button>
          <Input className="min-w-64 flex-1" placeholder="Nota para descartar" value={note} onChange={(e) => setNote(e.target.value)} />
          <Button variant="ghost" disabled={discard.isPending || !note.trim()} onClick={() => discard.mutate()}>Descartar</Button>
        </div>
      )}
      <ErrorBox error={reprocess.error ?? discard.error} />
    </Card>
  )
}
