import { usePendingDeadLetters } from '../lib/queries'
import { useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { AUTH_ENABLED, useAuth } from '../lib/auth'
import { useLiveEntries } from '../lib/live'

export const APP_NAME = 'Ledger'

interface NavItem { label: string; to: string; icon: string; permission?: string; end?: boolean }

// `icon` es el atributo `d` de un icono outline de 24x24, como en el panel de auth_angular.
const NAV: NavItem[] = [
  { label: 'Movimientos', to: '/movements', icon: 'M3 12h4l3-8 4 16 3-8h4' },
  { label: 'Cuentas', to: '/', end: true, icon: 'M4 6h16M4 12h16M4 18h10' },
  { label: 'Nuevo asiento', to: '/entries/new', permission: 'ledger:post', icon: 'M12 5v14M5 12h14' },
  { label: 'Conciliación', to: '/reconcile', permission: 'ledger:reconcile', icon: 'M7 7h13l-3-3M17 17H4l3 3' },
  { label: 'Mensajes fallidos', to: '/dead-letters', permission: 'ledger:reconcile', icon: 'M12 9v4m0 4h.01M10.3 3.9L2.4 18a2 2 0 001.7 3h15.8a2 2 0 001.7-3L13.7 3.9a2 2 0 00-3.4 0Z' },
  { label: 'Balance', to: '/trial-balance', icon: 'M12 3v18M5 7h14M7 7l-3 7a3 3 0 006 0L7 7ZM17 7l-3 7a3 3 0 006 0l-3-7Z' },
  { label: 'Reportes', to: '/reports', icon: 'M4 20V10M10 20V4M16 20v-7M22 20H2' },
  { label: 'Reglas', to: '/rules', permission: 'ledger:rules', icon: 'M5 4h14l-5 7v7l-4 2v-9L5 4Z' },
  { label: 'Integridad', to: '/integrity', icon: 'M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6l8-3ZM9 12l2 2 4-4' },
]

export function Layout() {
  const { me, logout, can } = useAuth()
  const [drawer, setDrawer] = useState(false)
  const [collapsed, setCollapsed] = useState(false)
  const [menu, setMenu] = useState(false)
  const live = useLiveEntries()
  const pending = usePendingDeadLetters().data

  const item = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium ${
      isActive ? 'bg-brand-50 text-brand-500' : 'text-gray-700 hover:bg-gray-100'
    } ${collapsed ? 'lg:justify-center' : ''}`

  return (
    <>
      {drawer && <div className="fixed inset-0 z-40 bg-gray-900/50 lg:hidden" onClick={() => setDrawer(false)} />}

      <aside
        className={`fixed inset-y-0 left-0 z-50 border-r border-gray-200 bg-white px-5 transition-all duration-300 lg:translate-x-0 ${
          drawer ? '' : '-translate-x-full'
        } ${collapsed ? 'w-[290px] lg:w-[90px]' : 'w-[290px]'}`}
      >
        <NavLink to="/" className={`flex items-center gap-3 py-8 ${collapsed ? 'lg:justify-center' : ''}`}>
          <img src="/images/logo/logo.svg" alt="" width={32} height={32} />
          <span className={`text-xl font-semibold text-gray-800 ${collapsed ? 'lg:hidden' : ''}`}>{APP_NAME}</span>
        </NavLink>

        <nav>
          <h2 className={`mb-4 text-xs uppercase text-gray-400 ${collapsed ? 'lg:text-center' : ''}`}>Menú</h2>
          <ul className="flex flex-col gap-1">
            {NAV.filter((n) => !n.permission || can(n.permission)).map((n) => (
              <li key={n.to}>
                <NavLink to={n.to} end={n.end} className={item} onClick={() => setDrawer(false)} title={n.label}>
                  <svg className="size-6 shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                    <path d={n.icon} />
                  </svg>
                  <span className={collapsed ? 'lg:sr-only' : ''}>{n.label}</span>
                  {n.to === '/dead-letters' && !!pending && (
                    <span className="ml-auto rounded-full bg-error-500 px-2 text-xs font-semibold text-white" aria-label={`${pending} mensajes pendientes`}>{pending}</span>
                  )}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
      </aside>

      <div className={`min-h-screen transition-all duration-300 ${collapsed ? 'lg:ml-[90px]' : 'lg:ml-[290px]'}`}>
        <header className="sticky top-0 z-30 flex items-center justify-between gap-3 border-b border-gray-200 bg-white px-4 py-3 md:px-6 md:py-4">
          <button
            type="button"
            onClick={() => (window.innerWidth >= 1024 ? setCollapsed((v) => !v) : setDrawer((v) => !v))}
            aria-label="Abrir o cerrar el menú"
            className="inline-flex size-11 items-center justify-center rounded-[10px] border border-gray-300 text-gray-500 hover:bg-gray-50"
          >
            <svg width="16" height="12" viewBox="0 0 16 12" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" aria-hidden="true">
              <path d="M1 1h14M1 6h8M1 11h14" />
            </svg>
          </button>

          <button
            type="button"
            onClick={live.toggle}
            title={live.paused ? 'Reanudar actualizaciones en vivo' : 'Pausar actualizaciones en vivo'}
            className="ml-auto mr-4 flex items-center gap-2 rounded-full border border-gray-200 px-3 py-1.5 text-sm text-gray-600 hover:bg-gray-50"
          >
            <span className={`size-2.5 rounded-full ${live.paused ? 'bg-gray-300' : live.connected ? 'bg-success-500' : 'bg-warning-500'}`} />
            {live.paused ? 'En pausa' : live.connected ? 'En vivo' : 'Reconectando…'}
          </button>

          {AUTH_ENABLED && me && (
            <div className="relative min-w-0">
              <button type="button" onClick={() => setMenu((v) => !v)} aria-expanded={menu} className="flex max-w-full items-center gap-3 text-sm font-medium text-gray-700">
                <span className="inline-flex size-11 shrink-0 items-center justify-center rounded-full bg-brand-500 uppercase text-white">{me.email.charAt(0)}</span>
                <span className="truncate">{me.email}</span>
                <span aria-hidden="true">▾</span>
              </button>
              {menu && (
                <>
                  <div className="fixed inset-0" onClick={() => setMenu(false)} />
                  <div className="absolute right-0 mt-3 flex w-56 flex-col rounded-2xl border border-gray-200 bg-white p-3 shadow-theme-lg">
                    <button type="button" onClick={() => void logout()} className="rounded-lg px-3 py-2 text-left text-sm font-medium text-gray-700 hover:bg-gray-100">
                      Cerrar sesión
                    </button>
                  </div>
                </>
              )}
            </div>
          )}
        </header>

        <main className="mx-auto w-full max-w-(--breakpoint-2xl) space-y-6 p-4 md:p-6">
          <Outlet />
        </main>
      </div>
    </>
  )
}
