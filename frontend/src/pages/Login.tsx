import { useState, type FormEvent } from 'react'
import { APP_NAME } from '../components/Layout'
import { ErrorBox, Field, Input } from '../components/ui'
import { useAuth } from '../lib/auth'

export function Login() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<unknown>()
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(undefined)
    try {
      await login(email, password)
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="flex min-h-screen bg-white px-6 sm:px-0">
      <main className="flex w-full flex-1 flex-col lg:w-1/2">
        <div className="mx-auto flex w-full max-w-md flex-1 flex-col justify-center py-10">
          <div className="mb-5 sm:mb-8">
            <h1 className="mb-2 text-title-sm font-semibold text-gray-800 sm:text-title-lg">Iniciar sesión</h1>
            <p className="text-sm text-gray-500">Ingresa con tu cuenta para continuar.</p>
          </div>
          <form onSubmit={submit} className="space-y-5">
            <Field label="Correo"><Input type="email" required autoFocus autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} /></Field>
            <Field label="Contraseña"><Input type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} /></Field>
            <ErrorBox error={error} />
            <button className="btn-primary" disabled={busy}>Entrar</button>
          </form>
        </div>
      </main>
      <div className="relative z-1 order-first hidden w-1/2 flex-col items-center justify-center overflow-hidden bg-brand-950 lg:flex">
        <img className="absolute right-0 top-0 -z-1 max-w-[450px]" src="/images/shape/grid-01.svg" alt="" />
        <img className="absolute bottom-0 left-0 -z-1 max-w-[450px] rotate-180" src="/images/shape/grid-01.svg" alt="" />
        <div className="flex items-center gap-4">
          <img width={56} height={56} src="/images/logo/logo.svg" alt="" />
          <span className="text-4xl font-semibold text-white">{APP_NAME}</span>
        </div>
      </div>
    </div>
  )
}
