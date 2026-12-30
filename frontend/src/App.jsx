import SearchFilters from './components/SearchFilters.jsx'
import ProductTable from './components/ProductTable.jsx'
import Pagination from './components/Pagination.jsx'
import { useProductSearch } from './hooks/useProductSearch.js'

export default function App() {
  const search = useProductSearch()

  return (
    <main>
      <header className="bg-dark text-white">
        <div className="container py-4">
          <p className="text-info text-uppercase small fw-semibold mb-1">Inventory workspace</p>
          <h1 className="h2 mb-1">Product catalog search</h1>
          <p className="text-light mb-0">Find active products by name and category.</p>
        </div>
      </header>

      <div className="container py-4">
        <SearchFilters
          input={search.input}
          category={search.category}
          onInputChange={search.setInput}
          onCategoryChange={search.changeCategory}
        />

        <section aria-label="Search results" aria-busy={search.isLoading}>
          {search.isLoading && <p role="status" className="text-muted">Loading products…</p>}
          {!search.isLoading && search.status === 'error' && (
            <div role="alert" className="alert alert-danger">
              <p className="mb-2">{search.error}</p>
              <button className="btn btn-outline-danger btn-sm" onClick={search.retry}>Retry</button>
            </div>
          )}
          {!search.isLoading && search.status === 'success' && search.result && (
            <>
              <ProductTable items={search.result.items} total={search.result.total} />
              <Pagination
                page={search.page}
                totalPages={search.result.totalPages}
                canGoNext={search.canGoNext}
                atPageLimit={search.atPageLimit}
                onPageChange={search.setPage}
              />
            </>
          )}
        </section>
      </div>
    </main>
  )
}
