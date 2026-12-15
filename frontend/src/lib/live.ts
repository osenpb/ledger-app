import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { EntryNotice } from './types'

// Lo que un asiento nuevo deja desactualizado. Las reglas no cambian con los asientos.
const STALE = [['accounts'], ['entries'], ['feed'], ['integrity']]

/**
 * Conecta con el flujo SSE del ledger (`/api/entries/stream`). Por cada asiento nuevo invalida las consultas
 * afectadas, con un pequeño debounce para que una ráfaga de asientos provoque pocas recargas.
 * EventSource reconecta solo; al volver a conectar se recarga todo para recuperar lo que se perdió.
 */
export function useLiveEntries() {
  const qc = useQueryClient()
  const [connected, setConnected] = useState(false)
  const [paused, setPaused] = useState(false)
  const [last, setLast] = useState<EntryNotice | null>(null)
  const timer = useRef<number | undefined>(undefined)

  const refresh = useCallback(() => {
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => STALE.forEach((queryKey) => void qc.invalidateQueries({ queryKey })), 300)
  }, [qc])

  useEffect(() => {
    if (paused) return
    const source = new EventSource('/api/entries/stream')
    source.onopen = () => {
      setConnected(true)
      refresh()
    }
    source.onerror = () => setConnected(false)
    source.addEventListener('entry', (e) => {
      setLast(JSON.parse((e as MessageEvent<string>).data) as EntryNotice)
      refresh()
    })
    return () => {
      source.close()
      window.clearTimeout(timer.current)
      setConnected(false)
    }
  }, [paused, refresh])

  return { connected, paused, last, toggle: () => setPaused((p) => !p) }
}
