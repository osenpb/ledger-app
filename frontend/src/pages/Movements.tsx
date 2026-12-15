import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Badge, Card, ErrorBox, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useRecentEntries } from '../lib/queries'

export function Movements() {
  const { data, isLoading, error } = useRecentEntries()
  // Lo que aparece después de la primera carga se resalta un instante.
  const seen = useRef<Set<string> | null>(null)
  const [fresh, setFresh] = useState<Set<string>>(new Set())
  useEffect(() => {
    if (!data) return
    const ids = new Set(data.map((e) => e.id + e.currency))
    const previous = seen.current
    if (previous) setFresh(new Set([...ids].filter((k) => !previous.has(k))))
    seen.current = ids
  }, [data])

  return (
    <>
      <PageTitle>Movimientos</PageTitle>
      <Card title="Últimos asientos">
        {isLoading && <Loading />}
        <ErrorBox error={error} />
        {data && (
          <Table>
            <thead className="border-b border-gray-100">
              <tr><Th>Hora</Th><Th>Origen</Th><Th>Operación</Th><Th>Descripción</Th><Th right>Monto</Th></tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {data.map((e) => (
                <tr key={e.id + e.currency} className={fresh.has(e.id + e.currency) ? 'flash-new' : ''}>
                  <Td><span className="whitespace-nowrap">{formatDateTime(e.postedAt)}</span></Td>
                  <Td><Badge tone={e.reversesEntryId ? 'warning' : 'gray'}>{e.sourceSystem}</Badge></Td>
                  <Td mono>{e.externalId.length > 18 ? `${e.externalId.slice(0, 8)}…${e.externalId.slice(-6)}` : e.externalId}</Td>
                  <Td><Link to={`/entries/${e.id}`} className="text-brand-500 hover:underline">{e.description}</Link></Td>
                  <Td right>{e.currency} {e.amount}</Td>
                </tr>
              ))}
              {data.length === 0 && <tr><Td>Aún no hay asientos.</Td><Td /><Td /><Td /><Td /></tr>}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}
