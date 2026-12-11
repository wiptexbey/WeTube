"""Execute checked-in Room migration SQL against real SQLite with preserved sample data."""
import json
from pathlib import Path
import re
import sqlite3

ROOT = Path(__file__).resolve().parents[1]
SCHEMAS = ROOT / "core/database/schemas/dev.PLACEHOLDER.app.database.LibraryDatabase"
SOURCE = ROOT / "core/database/src/main/kotlin/dev/PLACEHOLDER/app/database/LibraryMigration.kt"


def schema(version):
    return json.loads((SCHEMAS / f"{version}.json").read_text(encoding="utf-8"))["database"]["entities"]


def table_shape(db, table):
    return [(row[1], row[2], row[3], row[4], row[5]) for row in db.execute(f'PRAGMA table_info("{table}")')]


def verify():
    source = SOURCE.read_text(encoding="utf-8")
    block = source.split("internal val LIBRARY_V2_SQL = listOf(", 1)[1].split("\n)", 1)[0]
    migration_2 = re.findall(r'^\s*"(CREATE TABLE[^"\n]+)"', block, re.M)
    alters = re.findall(r'db.execSQL\("(ALTER TABLE[^"\n]+)"\)', source)
    if len(migration_2) != 9 or len(alters) != 2:
        raise RuntimeError("Migration declarations changed; update the migration verifier")
    with sqlite3.connect(":memory:") as expected:
        for entity in schema(4):
            expected.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
        for version in (1, 2, 3):
            with sqlite3.connect(":memory:") as db:
                for entity in schema(version):
                    db.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
                db.execute("INSERT INTO videos (id,title,channel,url,thumbnailUrl,durationSeconds,viewCount,saved,watchedAt) VALUES (?,?,?,?,?,?,?,?,?)",
                           ("preserved", "Saved video", "Channel", "https://example.test/video", None, 120, 42, 1, 123456))
                if version >= 2:
                    db.execute("INSERT INTO follows VALUES (?,?,?,?,?)", ("https://example.test/channel", "Follow", 1, 0, "[]"))
                    db.execute("INSERT INTO playlists VALUES (?,?,?)", ("list", "My list", 123))
                    db.execute("INSERT INTO playlist_entries VALUES (?,?,?)", ("list", "preserved", 0))
                    db.execute("INSERT INTO progress VALUES (?,?)", ("preserved", 45000))
                    db.execute("INSERT INTO downloads (videoId,state,downloadedBytes,totalBytes,path,error,workId,validator) VALUES (?,?,?,?,?,?,?,?)",
                               ("preserved", "completed", 100, 100, "offline.mp4", None, "work", "etag"))
                    db.execute("INSERT INTO queue_entries VALUES (?,?)", (0, "preserved"))
                    db.execute("INSERT INTO library_settings VALUES (?,?)", ("profile", "retained"))
                if version == 1:
                    for sql in migration_2:
                        db.execute(sql)
                if version <= 2:
                    db.execute(alters[0])
                db.execute(alters[1])
                for entity in schema(4):
                    table = entity["tableName"]
                    if table_shape(db, table) != table_shape(expected, table):
                        raise AssertionError(f"Schema mismatch from v{version}: {table}")
                assert db.execute("SELECT saved,watchedAt,isMusic FROM videos WHERE id='preserved'").fetchone() == (1, 123456, 0)
                if version >= 2:
                    assert db.execute("SELECT videoId,position FROM playlist_entries").fetchone() == ("preserved", 0)
                    assert db.execute("SELECT positionMs FROM progress").fetchone() == (45000,)
                    assert db.execute("SELECT name FROM follows").fetchone() == ("Follow",)
                    assert db.execute("SELECT path,qualityHeight FROM downloads").fetchone() == ("offline.mp4", 0)
                    assert db.execute("SELECT videoId FROM queue_entries").fetchone() == ("preserved",)
                    assert db.execute("SELECT value FROM library_settings").fetchone() == ("retained",)
                print(f"PASS: SQLite migration {version}->4 preserves data and matches the Room schema")


if __name__ == "__main__":
    verify()
