const numberFormatter = new Intl.NumberFormat('en-US')

export default function Pagination({ page, totalPages, canGoNext, atPageLimit, onPageChange }) {
  if (totalPages === 0) return null

  return (
    <>
      <nav aria-label="Search result pages" className="d-flex flex-wrap align-items-center gap-3 mt-3">
        <button className="btn btn-outline-secondary" disabled={page === 0} onClick={() => onPageChange(page - 1)}>
          Previous
        </button>
        <span>Page {numberFormatter.format(page + 1)} of {numberFormatter.format(totalPages)}</span>
        <button className="btn btn-outline-secondary" disabled={!canGoNext} onClick={() => onPageChange(page + 1)}>
          Next
        </button>
      </nav>
      {atPageLimit && <p className="text-muted mt-2">Refine your search to see more specific results.</p>}
    </>
  )
}
