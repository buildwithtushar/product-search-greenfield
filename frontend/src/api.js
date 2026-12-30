export class SearchError extends Error {
  constructor(status) {
    super(`Product search failed (${status})`)
    this.status = status
  }
}

export async function searchProducts({ query, category, page, size, signal }) {
  const params = new URLSearchParams({
    q: query,
    page: String(page),
    size: String(size),
  })
  if (category) params.set('category', category)

  const response = await fetch(`/api/v1/products/search?${params}`, { signal })
  if (!response.ok) throw new SearchError(response.status)
  return response.json()
}
