import { useInfiniteQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { Amount, Button, Card, ErrorBox, Loading, Table, Td, Th, TypeBadge } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useAccount, statementPage } from '../lib/queries'

export function AccountDetail() {
  const { id = '' } = useParams()
  const account = useAccount(id)
  const lines = useInfiniteQuery({
    queryKey: ['accounts', id, 'lines'],
    queryFn: ({ pageParam }) => statementPage(id, pageParam),
    initialPageParam: 0,
    getNextPageParam: (last) => last.nextAfter ?? undefined,
  })
  const items = lines.data?.pages.flatMap((p) => p.items) ?? []

  return (
    <>
      <Link to="/" className="text-sm text-brand-500 hover:underline">← Cuentas</Link>
      <ErrorBox error={account.error} />
      {account.data && (
        <Card>
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <div>
              <h1 className="text-xl font-semibold text-gray-800">{account.data.name}</h1>
              <p className="mt-1 flex items-center gap-2 font-mono text-xs text-gray-500">{account.data.code} <TypeBadge type={account.data.type} /></p>
            </div>
            <p className="text-title-lg font-semibold text-gray-800">{account.data.currency} <Amount value={account.data.balance} /></p>
          </div>
        </Card>
      )}
      <Card title="Extracto">
        {lines.isLoading && <Loading />}
        <ErrorBox error={lines.error} />
        <Table>
            <thead className="border-b border-gray-200"><tr><Th>Fecha</Th><Th>Descripción</Th><Th right>Debe</Th><Th right>Haber</Th><Th right>Saldo</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              {items.map((l) => (
                <tr key={l.id} className="hover:bg-gray-50">
                  <Td><span className="whitespace-nowrap">{formatDateTime(l.occurredAt)}</span></Td>
                  <Td><Link to={`/entries/${l.entryId}`} className="text-brand-500 hover:underline">{l.description}</Link></Td>
                  <Td right>{l.side === 'DEBIT' ? l.amount : ''}</Td>
                  <Td right>{l.side === 'CREDIT' ? l.amount : ''}</Td>
                  <Td right><Amount value={l.balanceAfter} /></Td>
                </tr>
              ))}
              {!lines.isLoading && items.length === 0 && <tr><Td>Sin movimientos.</Td><Td /><Td /><Td /><Td /></tr>}
            </tbody>
        </Table>
        {lines.hasNextPage && (
          <div className="pt-3"><Button variant="ghost" disabled={lines.isFetchingNextPage} onClick={() => void lines.fetchNextPage()}>Cargar más</Button></div>
        )}
      </Card>
    </>
  )
}
