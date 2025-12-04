export async function http<T = any>(
  url: string,
  options: RequestInit = {}
): Promise<T> {

  const headers = options.body
    ? { "Content-Type": "application/json", ...(options.headers || {}) }
    : { ...(options.headers || {}) };   // ⭐ body 为空则不加 Content-Type

  const res = await fetch(url, {
    headers,
    ...options
  });

  if (!res.ok) {
    const errorText = await res.text();
    throw new Error(errorText || `Request failed: ${res.status}`);
  }

  return res.json() as Promise<T>;
}