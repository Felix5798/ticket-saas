from pathlib import Path
import sys
from sqlalchemy import create_engine, text

sys.path.insert(0, str(Path(__file__).resolve().parent))
from db_config import get_database_url

engine = create_engine(get_database_url())
with engine.begin() as conn:
    conn.execute(text(
        "UPDATE tickets SET approved_at = COALESCE(approved_at, updated_at) "
        "WHERE ticket_status IN ('审批完毕','操作中','操作完毕') AND approved_at IS NULL"
    ))
    print("approved_at count=", conn.execute(text(
        "SELECT COUNT(*) FROM tickets WHERE approved_at IS NOT NULL"
    )).scalar())
