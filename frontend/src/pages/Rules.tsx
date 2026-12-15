import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Button, Card, ErrorBox, Field, Input, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { api } from '../lib/api'
import { usePostingRules } from '../lib/queries'
import type { PostingRule } from '../lib/types'

const empty: PostingRule = { sourceSystem: '', eventType: '', debitAccount: '', creditAccount: '' }

export function Rules() {
  const qc = useQueryClient()
  const rules = usePostingRules()
  const [form, setForm] = useState<PostingRule>(empty)
  const refresh = () => void qc.invalidateQueries({ queryKey: ['posting-rules'] })

  const save = useMutation({
    mutationFn: () => api<PostingRule>('/api/posting-rules', { method: 'PUT', body: form }),
    onSuccess: () => { refresh(); setForm(empty) },
  })
  const remove = useMutation({
    mutationFn: (r: PostingRule) =>
      api(`/api/posting-rules/${encodeURIComponent(r.sourceSystem)}/${encodeURIComponent(r.eventType)}`, { method: 'DELETE' }),
    onSuccess: refresh,
  })
  const set = (k: keyof PostingRule, v: string) => setForm((f) => ({ ...f, [k]: v }))
  const submit = (e: FormEvent) => { e.preventDefault(); save.mutate() }

  return (
    <>
      <PageTitle>Reglas de contabilización</PageTitle>
      <Card title="Nueva regla">
        <p className="mb-3 text-sm text-gray-600">
          Cada regla dice qué asiento genera un tipo de evento de un sistema de negocio. Las cuentas pueden llevar{' '}
          <code className="rounded bg-gray-100 px-1">{'{currency}'}</code> o cualquier atributo del evento, por ejemplo{' '}
          <code className="rounded bg-gray-100 px-1">{'payable:participant:{participantId}:{currency}'}</code>. Un monto
          negativo invierte los lados. Las cuentas deben existir.
        </p>
        <form onSubmit={submit} className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <Field label="Sistema de origen"><Input required maxLength={60} placeholder="pos" value={form.sourceSystem} onChange={(e) => set('sourceSystem', e.target.value)} /></Field>
          <Field label="Tipo de evento"><Input required maxLength={80} placeholder="PaymentReceived" value={form.eventType} onChange={(e) => set('eventType', e.target.value)} /></Field>
          <Field label="Cuenta al Debe"><Input required maxLength={160} placeholder="asset:bank" value={form.debitAccount} onChange={(e) => set('debitAccount', e.target.value)} /></Field>
          <Field label="Cuenta al Haber"><Input required maxLength={160} placeholder="revenue:sales" value={form.creditAccount} onChange={(e) => set('creditAccount', e.target.value)} /></Field>
          <div className="space-y-2 sm:col-span-2 lg:col-span-4">
            <ErrorBox error={save.error} />
            <Button disabled={save.isPending}>Guardar regla</Button>
          </div>
        </form>
      </Card>

      <Card title="Reglas vigentes">
        {rules.isLoading && <Loading />}
        <ErrorBox error={rules.error ?? remove.error} />
        {rules.data && (
          <Table>
            <thead className="border-b border-gray-200"><tr><Th>Sistema</Th><Th>Evento</Th><Th>Debe</Th><Th>Haber</Th><Th>{''}</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              {rules.data.map((r) => (
                <tr key={`${r.sourceSystem}/${r.eventType}`}>
                  <Td>{r.sourceSystem}</Td>
                  <Td>{r.eventType}</Td>
                  <Td mono>{r.debitAccount}</Td>
                  <Td mono>{r.creditAccount}</Td>
                  <Td right><Button variant="ghost" disabled={remove.isPending} onClick={() => remove.mutate(r)}>Quitar</Button></Td>
                </tr>
              ))}
              {rules.data.length === 0 && <tr><Td>Aún no hay reglas.</Td><Td /><Td /><Td /><Td /></tr>}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}
