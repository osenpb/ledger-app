import { Link } from 'react-router-dom'
import { Badge, Button, Card, ErrorBox, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { useAccounts, useIntegrity } from '../lib/queries'

export function Integrity() {
  const check = useIntegrity()
  const accounts = useAccounts()
  const byId = new Map((accounts.data ?? []).map((a) => [a.id, a]))

  return (
    <>
    <PageTitle>Integridad</PageTitle>
    <Card actions={<Button variant="ghost" disabled={check.isFetching} onClick={() => void check.refetch()}>Verificar de nuevo</Button>}>
      {check.isLoading && <Loading />}
      <ErrorBox error={check.error} />
      {check.data?.consistent && (
        <p className="flex items-center gap-3 text-sm text-gray-600"><Badge tone="success">Consistente</Badge>Todos los saldos guardados coinciden con la suma de sus líneas.</p>
      )}
      {check.data && !check.data.consistent && (
        <>
          <p className="mb-3 flex items-center gap-3 text-sm text-gray-600"><Badge tone="error">Inconsistente</Badge>{check.data.mismatches.length} cuenta(s) con saldo distinto al calculado.</p>
          <Table>
            <thead className="border-b border-gray-200"><tr><Th>Cuenta</Th><Th right>Guardado</Th><Th right>Calculado</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              {check.data.mismatches.map((m) => (
                <tr key={m.accountId}>
                  <Td><Link className="text-brand-500 hover:underline" to={`/accounts/${m.accountId}`}>{byId.get(m.accountId)?.code ?? m.accountId}</Link></Td>
                  <Td right>{m.stored}</Td>
                  <Td right>{m.computed}</Td>
                </tr>
              ))}
            </tbody>
          </Table>
        </>
      )}
    </Card>
    </>
  )
}
