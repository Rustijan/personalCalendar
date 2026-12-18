/**
 * The one place where the frontend talks to the backend.
 * Every feature calls getJson() instead of fetch(), so error handling,
 * and later the login session and CSRF token, are written only once.
 */

/** Spring Boot error body (RFC 9457 "ProblemDetail"). */
interface ProblemDetail {
  title?: string;
  detail?: string;
  status?: number;
}

export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

const NETWORK_ERROR = 'Сервер недоступен. Проверьте, что backend запущен.';

export async function getJson<T>(path: string): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, { headers: { Accept: 'application/json' } });
  } catch {
    // fetch() itself fails only when no answer arrived at all.
    throw new ApiError(0, NETWORK_ERROR);
  }

  if (!response.ok) {
    throw new ApiError(response.status, await readErrorMessage(response));
  }
  return (await response.json()) as T;
}

async function readErrorMessage(response: Response): Promise<string> {
  // The Vite proxy and Nginx answer 502/504 when Spring Boot is not running.
  if (response.status === 502 || response.status === 504) {
    return NETWORK_ERROR;
  }
  try {
    const problem = (await response.json()) as ProblemDetail;
    if (problem.detail) {
      return problem.detail;
    }
  } catch {
    // The body was not JSON; fall through to the generic message.
  }
  return `Ошибка сервера (код ${response.status}).`;
}
