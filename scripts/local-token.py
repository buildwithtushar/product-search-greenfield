"""Issue a short-lived viewer token for local development only."""

import base64
import os
from datetime import datetime, timedelta, timezone

import jwt


def main() -> None:
    try:
        key = base64.b64decode(os.environ["JWT_SECRET"], validate=True)
    except (KeyError, ValueError) as exc:
        raise SystemExit("Set JWT_SECRET to a Base64-encoded signing key.") from exc
    if len(key) < 32:
        raise SystemExit("JWT_SECRET must contain at least 32 random bytes.")

    now = datetime.now(timezone.utc)
    print(jwt.encode(
        {
            "iss": "codewalnut-catalog",
            "sub": "local-viewer",
            "iat": now,
            "exp": now + timedelta(minutes=30),
            "roles": ["VIEWER"],
        },
        key,
        algorithm="HS256",
    ))


if __name__ == "__main__":
    main()
