# -*- coding: utf-8 -*-
"""Load DATABASE_URL / MySQL settings from project-root .env"""
from __future__ import print_function

import os
from pathlib import Path


def project_root():
    return Path(__file__).resolve().parents[1]


def load_dotenv(env_path=None):
    path = Path(env_path) if env_path else project_root() / ".env"
    if not path.exists():
        return False
    with path.open("r", encoding="utf-8") as f:
        for raw in f:
            line = raw.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            key = key.strip()
            value = value.strip().strip('"').strip("'")
            os.environ.setdefault(key, value)
    return True


def get_database_url():
    load_dotenv()
    url = os.environ.get("DATABASE_URL")
    if not url:
        raise RuntimeError(
            "DATABASE_URL missing. Copy .env.example to .env and fill MySQL settings."
        )
    return url
