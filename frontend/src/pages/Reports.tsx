import { useState } from 'react'
import { Badge, Card, ErrorBox, Field, Input, Loading, PageTitle, Table, Td, Th } from '../components/ui'
import { formatDateTime } from '../lib/format'
import { useBalanceSheet, useIncomeStatement, useReportsStatus } from '../lib/queries'
import type { ReportLine } from '../lib/types'

const day = (offset = 0) => new Date(Date.now() + offset * 86_400_000).toISOString().slice(0, 10)

function Section({ title, lines, total, currency }: { title: string; lines: ReportLine[]; total: string; currency: string }) {
  return (
    <>
      <tr className="bg-gray-50"><Td><strong>{title}</strong></Td><Td>{currency}</Td><Td right><strong>{total}</strong></Td></tr>
      {lines.map((l) => (
        <tr key={l.code}><Td><span className="pl-4">{l.code} <span className="text-gray-500">{l.name}</span></span></Td><Td>{currency}</Td><Td right>{l.amount}</Td></tr>
      ))}
    </>
  )
}

function Freshness() {
  const status = useReportsStatus()
  if (status.isError) return <p className="mb-3 text-sm text-red-600">No se pudo consultar hasta cuándo llegan los datos del ledger.</p>
  if (!status.data) return null
  const last = status.data.lastEntryPostedAt
  return (
    <p className="mb-3 text-sm text-gray-600">
      {last ? `Datos del ledger hasta ${formatDateTime(last)}. Un asiento más reciente puede faltar en los reportes.` : 'Todavía no ha llegado ningún asiento del ledger a este servicio.'}
    </p>
  )
}

function BalanceSheetCard() {
  const [asOf, setAsOf] = useState('')
  const sheet = useBalanceSheet(asOf)
  return (
    <Card title="Balance general">
      <div className="mb-4 max-w-xs">
        <Field label="Hasta (incluye el día; vacío = ahora)"><Input type="date" value={asOf} onChange={(e) => setAsOf(e.target.value)} /></Field>
      </div>
      {sheet.isLoading && <Loading />}
      <ErrorBox error={sheet.error} />
      {sheet.data && !sheet.data.currencies.length && <p className="text-sm text-gray-600">No hay movimientos hasta esa fecha.</p>}
      {sheet.data?.currencies.map((c) => (
        <div key={c.currency} className="mb-6">
          <Table>
            <thead className="border-b border-gray-200"><tr><Th>Cuenta</Th><Th>Moneda</Th><Th right>Saldo</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              <Section title="Activos" lines={c.assets} total={c.totalAssets} currency={c.currency} />
              <Section title="Pasivos" lines={c.liabilities} total={c.totalLiabilities} currency={c.currency} />
              <Section title="Patrimonio (con resultado del ejercicio)" lines={[...c.equity, { code: 'resultado', name: 'Resultado acumulado', amount: c.currentEarnings }]} total={c.totalEquity} currency={c.currency} />
            </tbody>
            <tfoot className="border-t border-gray-300">
              <tr className="font-semibold"><Td>Activos = Pasivos + Patrimonio <Badge tone={c.balanced ? 'success' : 'error'}>{c.balanced ? 'Cuadra' : 'No cuadra'}</Badge></Td><Td>{c.currency}</Td><Td right>{c.totalAssets}</Td></tr>
            </tfoot>
          </Table>
        </div>
      ))}
    </Card>
  )
}

function IncomeStatementCard() {
  const [from, setFrom] = useState(day(-30))
  const [to, setTo] = useState(day(1))
  const result = useIncomeStatement(from, to)
  return (
    <Card title="Estado de resultados">
      <div className="mb-4 grid max-w-xl gap-3 sm:grid-cols-2">
        <Field label="Desde (incluye)"><Input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></Field>
        <Field label="Hasta (excluye)"><Input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></Field>
      </div>
      {from >= to && <p className="text-sm text-red-600">La fecha inicial debe ser anterior a la final.</p>}
      {result.isLoading && <Loading />}
      <ErrorBox error={result.error} />
      {result.data && !result.data.currencies.length && <p className="text-sm text-gray-600">No hay movimientos en ese rango.</p>}
      {result.data?.currencies.map((c) => (
        <div key={c.currency} className="mb-6">
          <Table>
            <thead className="border-b border-gray-200"><tr><Th>Cuenta</Th><Th>Moneda</Th><Th right>Monto</Th></tr></thead>
            <tbody className="divide-y divide-gray-100">
              <Section title="Ingresos" lines={c.revenue} total={c.totalRevenue} currency={c.currency} />
              <Section title="Gastos" lines={c.expenses} total={c.totalExpenses} currency={c.currency} />
            </tbody>
            <tfoot className="border-t border-gray-300">
              <tr className="font-semibold"><Td>Resultado neto</Td><Td>{c.currency}</Td><Td right>{c.netIncome}</Td></tr>
            </tfoot>
          </Table>
        </div>
      ))}
    </Card>
  )
}

export function Reports() {
  return (
    <>
      <PageTitle>Reportes</PageTitle>
      <Freshness />
      <BalanceSheetCard />
      <IncomeStatementCard />
    </>
  )
}
