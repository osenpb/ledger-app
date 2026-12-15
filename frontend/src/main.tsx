import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { Layout } from './components/Layout'
import { Loading } from './components/ui'
import '@fontsource-variable/outfit'
import './index.css'
import { AUTH_ENABLED, AuthProvider, useAuth } from './lib/auth'
import { AccountDetail } from './pages/AccountDetail'
import { Accounts } from './pages/Accounts'
import { EntryDetail } from './pages/EntryDetail'
import { Integrity } from './pages/Integrity'
import { Login } from './pages/Login'
import { Movements } from './pages/Movements'
import { NewEntry } from './pages/NewEntry'
import { Reconcile } from './pages/Reconcile'
import { Reports } from './pages/Reports'
import { DeadLetters } from './pages/DeadLetters'
import { TrialBalancePage } from './pages/TrialBalance'
import { Rules } from './pages/Rules'

const queryClient = new QueryClient({ defaultOptions: { queries: { staleTime: 10_000, retry: false } } })

function Gate() {
  const { me, loading } = useAuth()
  if (loading) return <div className="p-8"><Loading /></div>
  if (AUTH_ENABLED && !me) return <Login />
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Accounts />} />
        <Route path="movements" element={<Movements />} />
        <Route path="accounts/:id" element={<AccountDetail />} />
        <Route path="entries/new" element={<NewEntry />} />
        <Route path="entries/:id" element={<EntryDetail />} />
        <Route path="reconcile" element={<Reconcile />} />
        <Route path="reconcile/:runId" element={<Reconcile />} />
        <Route path="dead-letters" element={<DeadLetters />} />
        <Route path="trial-balance" element={<TrialBalancePage />} />
        <Route path="reports" element={<Reports />} />
        <Route path="rules" element={<Rules />} />
        <Route path="integrity" element={<Integrity />} />
      </Route>
    </Routes>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Gate />
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
)
