import { test, expect } from '@playwright/test'

function response(name, category = 'TOOLS') {
  return {
    items: [{ id: name, name, category, priceCents: 10000 }],
    page: 0,
    size: 20,
    total: 1,
    totalPages: 1,
  }
}

test('searches the real catalog, filters and paginates', async ({ page }) => {
  await page.goto('/')
  await page.getByLabel('Product name').fill('alpha')
  await page.getByLabel('Category').selectOption('TOOLS')
  await expect(page.getByText('3 products found')).toBeVisible()
  await expect(page.getByRole('row', { name: /Alpha Drill/ })).toHaveCount(2)
  await expect(page.getByRole('row', { name: /Alpha Hidden/ })).toHaveCount(0)

  await page.getByLabel('Product name').fill('item')
  await expect(page.getByText('Page 1 of', { exact: false })).toBeVisible()
  await page.getByRole('button', { name: 'Next' }).click()
  await expect(page.getByText('Page 2 of', { exact: false })).toBeVisible()
  await page.getByLabel('Category').selectOption('OFFICE')
  await expect(page.getByText('Page 1 of', { exact: false })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Previous' })).toBeDisabled()
})

test('shows empty and error states and retries', async ({ page }) => {
  let fail = false
  await page.route('**/api/v1/products/search?**', async (route) => {
    if (fail) {
      await route.fulfill({ status: 503, json: { message: 'Unavailable' } })
    } else {
      await route.fulfill({ json: { items: [], page: 0, size: 20, total: 0, totalPages: 0 } })
    }
  })
  await page.goto('/')
  await expect(page.getByText('No products found.', { exact: false })).toBeVisible()
  fail = true
  await page.getByLabel('Product name').fill('broken')
  await expect(page.getByRole('alert')).toContainText('Unable to load products')
  fail = false
  await page.getByRole('button', { name: 'Retry' }).click()
  await expect(page.getByText('No products found.', { exact: false })).toBeVisible()
})

test('debounces typing and ignores an older response', async ({ page }) => {
  const queries = []
  let releaseAlpha
  const alphaDelay = new Promise((resolve) => { releaseAlpha = resolve })
  await page.route('**/api/v1/products/search?**', async (route) => {
    const query = new URL(route.request().url()).searchParams.get('q')
    if (query) queries.push(query)
    if (query === 'alpha') await alphaDelay
    try {
      await route.fulfill({ json: response(query || 'Initial') })
    } catch {
      // The browser can abort a superseded request before fulfillment.
    }
  })
  await page.goto('/')
  await expect(page.getByRole('cell', { name: 'Initial' })).toBeVisible()
  await page.getByLabel('Product name').pressSequentially('alpha', { delay: 25 })
  await expect.poll(() => queries.slice()).toEqual(['alpha'])
  await page.getByLabel('Product name').fill('beta')
  await expect(page.getByRole('cell', { name: 'beta' })).toBeVisible()
  releaseAlpha()
  await expect(page.getByRole('cell', { name: 'beta' })).toBeVisible()
  await expect(page.getByRole('cell', { name: 'alpha' })).toHaveCount(0)
})

test('explains expired sessions and denied access', async ({ page }) => {
  let status = 401
  await page.route('**/api/v1/products/search?**', (route) =>
    route.fulfill({ status, json: {} }),
  )
  await page.goto('/')
  await expect(page.getByRole('alert')).toContainText('local viewer session has expired')
  status = 403
  await page.getByRole('button', { name: 'Retry' }).click()
  await expect(page.getByRole('alert')).toContainText('does not have access')
})
