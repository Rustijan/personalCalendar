/**
 * The one place where the frontend talks to the backend. Features call
 * getJson / sendJson / sendForm and never fetch() directly, so the session,
 * the CSRF token and error messages are handled once, here.
 *
 * Session: the browser sends the HttpOnly SESSION_ID cookie by itself.
 * CSRF: for changing requests we copy the XSRF-TOKEN cookie into the
 * X-XSRF-TOKEN header. Another website cannot read our cookie, so it
 * cannot add this header (see SecurityConfig.java).
 */

/** Spring Boot error body (RFC 9457 "ProblemDetail"). */
interface ProblemDetail {
  detail?: string;
  errors?: Record<string, string>;
}

export class ApiError extends Error {
  readonly status: number;
  /** Messages per form field, e.g. { birthDate: 'Дата рождения не может быть в будущем.' } */
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export const NETWORK_ERROR = 'Сервер недоступен. Проверьте, что backend запущен.';

const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';

export function getJson<T>(path: string): Promise<T> {
  return request<T>('GET', path);
}

export function sendJson<T>(method: 'POST' | 'PUT' | 'PATCH' | 'DELETE', path: string, body?: unknown): Promise<T> {
  return request<T>(method, path, {
    body: body === undefined ? undefined : JSON.stringify(body),
    contentType: 'application/json',
  });
}

/** Form encoding, used only by login: Spring Security's form login expects it. */
export function sendForm<T>(path: string, fields: Record<string, string>): Promise<T> {
  return request<T>('POST', path, {
    body: new URLSearchParams(fields).toString(),
    contentType: 'application/x-www-form-urlencoded',
  });
}

async function request<T>(
  method: string,
  path: string,
  options: { body?: string; contentType?: string } = {},
): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (options.contentType) {
    headers['Content-Type'] = options.contentType;
  }
  if (method !== 'GET') {
    headers[CSRF_HEADER] = await csrfToken();
  }

  let response: Response;
  try {
    response = await fetch(path, { method, headers, body: options.body, credentials: 'same-origin' });
  } catch {
    // fetch() itself fails only when no answer arrived at all.
    throw new ApiError(0, NETWORK_ERROR);
  }

  if (!response.ok) {
    throw await toApiError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

/** The token from the cookie; if there is none yet, ask the backend to set it. */
async function csrfToken(): Promise<string> {
  const existing = readCookie(CSRF_COOKIE);
  if (existing) {
    return existing;
  }
  try {
    const response = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
    if (!response.ok) {
      throw await toApiError(response);
    }
    // The cookie is now set; the body has the same token as a fallback.
    const body = (await response.json()) as { token: string };
    return readCookie(CSRF_COOKIE) ?? body.token;
  } catch (error) {
    throw error instanceof ApiError ? error : new ApiError(0, NETWORK_ERROR);
  }
}

function readCookie(name: string): string | undefined {
  const prefix = `${name}=`;
  const cookie = document.cookie.split('; ').find((part) => part.startsWith(prefix));
  return cookie ? decodeURIComponent(cookie.slice(prefix.length)) : undefined;
}

async function toApiError(response: Response): Promise<ApiError> {
  // The Vite proxy and Nginx answer 502/504 when Spring Boot is not running.
  if (response.status === 502 || response.status === 504) {
    return new ApiError(response.status, NETWORK_ERROR);
  }
  try {
    const problem = (await response.json()) as ProblemDetail;
    return new ApiError(
      response.status,
      problem.detail ?? `Ошибка сервера (код ${response.status}).`,
      problem.errors ?? {},
    );
  } catch {
    return new ApiError(response.status, `Ошибка сервера (код ${response.status}).`);
  }
}
