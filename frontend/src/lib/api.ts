export class ApiError extends Error {
  readonly status: number
  readonly code?: string
  constructor(status: number, message: string, code?: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

let onUnauthenticated: () => void = () => {}
export function setUnauthenticatedHandler(handler: () => void) {
  onUnauthenticated = handler
}

function cookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((c) => c.startsWith(`${name}=`))
    ?.slice(name.length + 1)
}

/** Spring responde ProblemDetail ({detail}) en el ledger y {code,message} en auth_kt. */
async function toError(res: Response): Promise<ApiError> {
  let message = res.statusText
  let code: string | undefined
  try {
    const body = await res.json()
    message = body.detail ?? body.message ?? message
    code = body.code
  } catch {
    /* sin cuerpo JSON */
  }
  return new ApiError(res.status, message, code)
}

export async function api<T>(path: string, init: { method?: string; body?: unknown; csv?: string } = {}): Promise<T> {
  const method = init.method ?? 'GET'
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (init.body !== undefined) headers['Content-Type'] = 'application/json'
  if (init.csv !== undefined) headers['Content-Type'] = 'text/csv'
  if (method !== 'GET') {
    const csrf = cookie('XSRF-TOKEN')
    if (csrf) headers['X-XSRF-TOKEN'] = decodeURIComponent(csrf)
  }
  const res = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: init.csv !== undefined ? init.csv : init.body === undefined ? undefined : JSON.stringify(init.body),
  })
  if (res.status === 401) onUnauthenticated()
  if (!res.ok) throw await toError(res)
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T)
}
