const currencyFormatter = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })
const numberFormatter = new Intl.NumberFormat('en-US')

export default function ProductTable({ items, total }) {
  return (
    <>
      <p role="status" className="text-muted">{numberFormatter.format(total)} products found</p>
      {items.length === 0 ? (
        <div className="alert alert-light border">No products found. Try another name or category.</div>
      ) : (
        <div className="table-responsive border rounded">
          <table className="table table-striped align-middle mb-0">
            <caption className="visually-hidden">Matching active products</caption>
            <thead className="table-light">
              <tr><th scope="col">Name</th><th scope="col">Category</th><th scope="col">Price</th></tr>
            </thead>
            <tbody>
              {items.map((product) => (
                <tr key={product.id}>
                  <td>{product.name}</td>
                  <td>{product.category}</td>
                  <td>{currencyFormatter.format(product.priceCents / 100)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
