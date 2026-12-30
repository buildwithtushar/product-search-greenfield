import { useEffect, useState } from 'react'
import { SearchError, searchProducts } from '../api.js'

const PAGE_SIZE = 20
const MAX_PAGE = 1000
const DEBOUNCE_MS = 300

function errorMessage(error) {
  if (error instanceof SearchError && error.status === 401) {
    return 'The local viewer session has expired. Renew the development token and restart the frontend.'
  }
  if (error instanceof SearchError && error.status === 403) {
    return 'The current viewer does not have access to the catalog.'
  }
  return 'Unable to load products. Please try again.'
}

export function useProductSearch() {
  const [input, setInput] = useState('')
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('')
  const [page, setPage] = useState(0)
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState(null)
  const [status, setStatus] = useState('loading')
  const [error, setError] = useState('')
  const trimmedInput = input.trim()

  useEffect(() => {
    if (trimmedInput === query) return
    const timer = window.setTimeout(() => {
      setQuery(trimmedInput)
      setPage(0)
    }, DEBOUNCE_MS)
    return () => window.clearTimeout(timer)
  }, [trimmedInput, query])

  useEffect(() => {
    // The previous effect is cleaned up as soon as the input changes.
    if (trimmedInput !== query) {
      setStatus('loading')
      return
    }
    const controller = new AbortController()
    let current = true
    setStatus('loading')
    setError('')

    searchProducts({ query, category, page, size: PAGE_SIZE, signal: controller.signal })
      .then((data) => {
        if (!current) return
        setResult(data)
        setStatus('success')
      })
      .catch((failure) => {
        if (!current || controller.signal.aborted) return
        setError(errorMessage(failure))
        setStatus('error')
      })

    return () => {
      current = false
      controller.abort()
    }
  }, [trimmedInput, query, category, page, attempt])

  function changeCategory(value) {
    setCategory(value)
    setPage(0)
  }

  function retry() {
    setAttempt((value) => value + 1)
  }

  return {
    input,
    setInput,
    category,
    changeCategory,
    page,
    setPage,
    result,
    status,
    error,
    retry,
    isLoading: status === 'loading' || trimmedInput !== query,
    canGoNext: Boolean(result && page + 1 < result.totalPages && page < MAX_PAGE),
    atPageLimit: Boolean(result && page === MAX_PAGE && result.totalPages > MAX_PAGE + 1),
  }
}
