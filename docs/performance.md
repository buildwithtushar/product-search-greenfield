# Local performance evidence

Measured on 31 December 2026 on Windows 11, Intel Core Ultra 5 125H, 15.4 GiB RAM, Java 25.0.1 targeting Java 21 and MongoDB 7.0.50. The application and database ran on the same machine in an isolated local test environment. Results can vary with machine load.

The local profile seeded 50,007 synthetic products. Each case used 5 warmup requests followed by 60 sequential authenticated HTTP requests. Latency includes reading the response body and the server-side exact count.

| Query | p50 (ms) | p95 (ms) | Max (ms) |
|---|---:|---:|---:|
| Broad | 33.49 | 64.96 | 70.57 |
| Prefix `item` | 40.89 | 65.15 | 77.29 |
| Category `TOOLS` | 26.83 | 45.74 | 58.36 |
| Prefix `alpha` + `TOOLS` | 14.12 | 41.76 | 201.57 |

The broad p95 was below the 200 ms diagnostic target on this run. The selective case had a 201.57 ms maximum, so individual requests can be slower than the p95.

## MongoDB execution plans

These page-query plans use a limit of 20. The HTTP benchmark also includes the separate exact-count query.

| Query | Winning index | Returned | Keys examined | Documents examined |
|---|---|---:|---:|---:|
| Broad | `active_name_id` | 20 | 20 | 20 |
| Prefix `item` | `active_name_id` | 20 | 20 | 20 |
| Prefix `alpha` + `TOOLS` | `active_category_name_id` | 3 | 4 | 3 |

Exact counts can scan many matching index entries. Offset pagination can also scan earlier entries on deep pages. The API caps the page and size.

## Reproduce

With the local backend running, set `DEV_VIEWER_TOKEN` to a valid local viewer token. Create the `.venv` and install the script dependencies as described in the root README. From the repository root, run

```powershell
.\.venv\Scripts\python.exe scripts/benchmark.py --explain
.\.venv\Scripts\python.exe scripts/benchmark.py --runs 60 --warmup 5
```

Use the same `MONGODB_URI` as the backend if overriding the default. For a backend on another port, pass `--base-url` to the HTTP benchmark. The script does not print the token.
