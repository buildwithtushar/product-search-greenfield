# Design decisions

## Application structure

One Spring Boot application owns the product collection. The controller handles HTTP, the service validates input and maps responses, and the MongoDB repository executes search queries. DTOs expose only public fields. React provides a single search page.

## Search and pagination

Product names are trimmed and lowercased with `Locale.ROOT` into `nameKey`. The repository escapes regex metacharacters before anchoring a literal prefix. Results sort by `nameKey` and ID, with pagination and exact counts executed in MongoDB.

The `Product` document declares two compound indexes with `@CompoundIndex`. Spring Data automatic index creation is enabled in `application.yml`. The indexes support searches with and without a category. MongoDB chooses the winning plan.

Offset pagination follows the requested API contract, with a maximum page of 1000 and size of 100. Deep offsets and broad exact counts can scan many index entries. Cursor pagination could reduce deep-page work in a future API.

## Local security

The API verifies the signature, issuer, expiry and viewer or admin role using Spring Security. A development-only script issues a 30-minute viewer token. Vite attaches it from the server environment to the local search route. The development server and Compose database bind to localhost.

This setup is intended for local review. A deployed application would need an identity provider, TLS, managed key rotation and database authentication. Login and admin operations are outside the exercise scope.

## Seed data

The local profile inserts 50,000 generated products and seven explicit fixtures into an empty collection. On restart, it skips seeding when the total count and all seven fixtures match. It does not verify every generated document. Other nonempty collections are left untouched and startup fails with guidance to use a fresh local database. `MONGODB_URI` selects another local database.

## Browser behavior

`useProductSearch` debounces input by 300 ms, resets pagination on filter changes and aborts superseded requests. An effect-local guard prevents late responses from updating the current view. `SearchFilters`, `ProductTable` and `Pagination` render the screen sections. Loading, empty and error states are visible and accessible.
