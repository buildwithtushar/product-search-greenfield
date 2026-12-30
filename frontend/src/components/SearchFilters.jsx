const CATEGORIES = ['TOOLS', 'OFFICE', 'ELECTRONICS']

export default function SearchFilters({ input, category, onInputChange, onCategoryChange }) {
  return (
    <section className="card shadow-sm mb-4" aria-label="Search filters">
      <div className="card-body">
        <div className="row g-3">
          <div className="col-md-8">
            <label className="form-label fw-semibold" htmlFor="product-name">Product name</label>
            <input
              id="product-name"
              className="form-control"
              type="search"
              placeholder="Search by name prefix"
              maxLength={80}
              value={input}
              onChange={(event) => onInputChange(event.target.value)}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label fw-semibold" htmlFor="category">Category</label>
            <select
              id="category"
              className="form-select"
              value={category}
              onChange={(event) => onCategoryChange(event.target.value)}
            >
              <option value="">All categories</option>
              {CATEGORIES.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </div>
        </div>
      </div>
    </section>
  )
}
