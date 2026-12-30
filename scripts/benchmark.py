"""Measure local search latency or inspect MongoDB query plans."""

import argparse
import json
import math
import os
import statistics
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen

CASES = {
    "broad": {},
    "prefix": {"q": "item"},
    "category": {"category": "TOOLS"},
    "selective": {"q": "alpha", "category": "TOOLS"},
}


def measure(base_url: str, token: str, params: dict, warmup: int, runs: int) -> dict:
    url = base_url.rstrip("/") + "/api/v1/products/search"
    if params:
        url += "?" + urlencode(params)
    request = Request(url, headers={"Authorization": f"Bearer {token}"})
    samples = []
    for run in range(warmup + runs):
        started = time.perf_counter()
        with urlopen(request, timeout=30) as response:
            body = json.load(response)
        elapsed = (time.perf_counter() - started) * 1000
        if not isinstance(body.get("items"), list) or not isinstance(body.get("total"), int):
            raise ValueError("Unexpected search response")
        if run >= warmup:
            samples.append(elapsed)
    ordered = sorted(samples)
    return {
        "runs": runs,
        "p50_ms": round(statistics.median(samples), 2),
        "p95_ms": round(ordered[math.ceil(0.95 * runs) - 1], 2),
        "max_ms": round(max(samples), 2),
    }


def index_names(plan: object) -> set[str]:
    if isinstance(plan, dict):
        names = {plan["indexName"]} if "indexName" in plan else set()
        for value in plan.values():
            names.update(index_names(value))
        return names
    if isinstance(plan, list):
        return set().union(*(index_names(value) for value in plan))
    return set()


def explain() -> dict:
    from pymongo import MongoClient

    uri = os.environ.get("MONGODB_URI", "mongodb://127.0.0.1:27017/catalog")
    filters = {
        "broad": {"active": True},
        "prefix": {"active": True, "nameKey": {"$regex": "^item"}},
        "category_prefix": {"active": True, "category": "TOOLS", "nameKey": {"$regex": "^alpha"}},
    }
    with MongoClient(uri, serverSelectionTimeoutMS=5000) as client:
        database = client.get_default_database()
        results = {"seed_count": database.products.count_documents({}), "queries": {}}
        for name, query in filters.items():
            plan = database.command(
                "explain",
                {"find": "products", "filter": query, "sort": {"nameKey": 1, "_id": 1}, "limit": 20},
                verbosity="executionStats",
            )
            stats = plan["executionStats"]
            results["queries"][name] = {
                "indexes": sorted(index_names(plan["queryPlanner"]["winningPlan"])),
                "returned": stats["nReturned"],
                "keys_examined": stats["totalKeysExamined"],
                "docs_examined": stats["totalDocsExamined"],
                "execution_ms": stats["executionTimeMillis"],
            }
        return results


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--warmup", type=int, default=5)
    parser.add_argument("--runs", type=int, default=60)
    parser.add_argument("--explain", action="store_true", help="Inspect local MongoDB page-query plans")
    args = parser.parse_args()
    if args.explain:
        print(json.dumps(explain(), indent=2))
        return
    if args.warmup < 0 or args.runs < 1:
        parser.error("warmup must be nonnegative and runs must be positive")
    token = os.environ.get("DEV_VIEWER_TOKEN")
    if not token:
        parser.error("Set DEV_VIEWER_TOKEN to a local viewer token")
    results = {
        name: measure(args.base_url, token, params, args.warmup, args.runs)
        for name, params in CASES.items()
    }
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
