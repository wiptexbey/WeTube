"""Desktop SQLite checks against the production Kotlin SQL, without an Android device."""
import json
import pathlib
import re
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[5]
DB = ROOT / "core/database"


class LibrarySqlTest(unittest.TestCase):
    def test_cancelled_download_worker_cannot_overwrite_replacement(self):
        connection = sqlite3.connect(":memory:")
        source = (DB / "src/main/kotlin/dev/PLACEHOLDER/app/database/LibraryMigration.kt").read_text()
        for sql in re.findall(r'"(CREATE (?:TABLE|INDEX)[^"]+)"', source):
            connection.execute(sql)
        connection.execute("INSERT INTO downloads VALUES('v','QUEUED',100,200,NULL,NULL,'new','etag')")
        dao = (DB / "src/main/kotlin/dev/PLACEHOLDER/app/database/LocalLibraryDao.kt").read_text()
        sql = re.search(r'@Query\(\s*"([^"]+)"\s*,?\s*\)\s*suspend fun updateDownload', dao).group(1)
        values = dict(id="v", workId="old", state="PAUSED", bytes=150, total=200, path=None, validator="etag", error=None)
        connection.execute(sql, values)
        self.assertEqual(("QUEUED",100,"new"), connection.execute("SELECT state,downloadedBytes,workId FROM downloads").fetchone())
        values.update(workId="new",state="RUNNING")
        connection.execute(sql, values)
        self.assertEqual(("RUNNING",150,"new"), connection.execute("SELECT state,downloadedBytes,workId FROM downloads").fetchone())

    def test_v1_migration_preserves_saved_and_history_and_adds_library_tables(self):
        connection = sqlite3.connect(":memory:")
        schema = json.loads((DB / "schemas/dev.PLACEHOLDER.app.database.LibraryDatabase/1.json").read_text())
        connection.execute(schema["database"]["entities"][0]["createSql"].replace("${TABLE_NAME}", "videos"))
        connection.execute("INSERT INTO videos VALUES('saved','title','channel','https://example.test',NULL,42,100,1,123)")
        migration = DB / "src/main/kotlin/dev/PLACEHOLDER/app/database/LibraryMigration.kt"
        statements = re.findall(r'"(CREATE (?:TABLE|INDEX)[^"]+)"', migration.read_text()) if migration.exists() else []
        for sql in statements:
            connection.execute(sql)
        tables = {row[0] for row in connection.execute("SELECT name FROM sqlite_master WHERE type='table'")}
        self.assertTrue({"videos", "follows", "playlists", "playlist_entries", "downloads", "progress", "queue_entries", "queue_state", "local_notifications", "library_settings"}.issubset(tables))
        self.assertEqual((1,123), connection.execute("SELECT saved,watchedAt FROM videos WHERE id='saved'").fetchone())
        v2 = json.loads((DB / "schemas/dev.PLACEHOLDER.app.database.LibraryDatabase/2.json").read_text())
        expected = sqlite3.connect(":memory:")
        for entity in v2["database"]["entities"]:
            table = entity["tableName"]
            expected.execute(entity["createSql"].replace("${TABLE_NAME}", table))
            self.assertEqual(expected.execute(f"PRAGMA table_info(`{table}`)").fetchall(), connection.execute(f"PRAGMA table_info(`{table}`)").fetchall(), table)

    def test_v3_to_v4_preserves_history_and_adds_music_classification(self):
        connection = sqlite3.connect(":memory:")
        schema = json.loads((DB / "schemas/dev.PLACEHOLDER.app.database.LibraryDatabase/3.json").read_text())
        for entity in schema["database"]["entities"]:
            connection.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
        connection.execute("INSERT INTO videos VALUES('saved','title','channel','https://example.test',NULL,42,100,1,123)")
        source = (DB / "src/main/kotlin/dev/PLACEHOLDER/app/database/LibraryMigration.kt").read_text()
        sql = re.search(r'db.execSQL\("(ALTER TABLE videos[^\"]+)"\)', source).group(1)
        connection.execute(sql)
        self.assertEqual((1, 123, 0), connection.execute("SELECT saved,watchedAt,isMusic FROM videos WHERE id='saved'").fetchone())
        expected_schema = DB / "schemas/dev.PLACEHOLDER.app.database.LibraryDatabase/4.json"
        if expected_schema.exists():
            expected = sqlite3.connect(":memory:")
            for entity in json.loads(expected_schema.read_text())["database"]["entities"]:
                expected.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
                self.assertEqual(expected.execute(f"PRAGMA table_info(`{entity['tableName']}`)").fetchall(), connection.execute(f"PRAGMA table_info(`{entity['tableName']}`)").fetchall())

    def test_pruning_preserves_playlist_and_download_metadata(self):
        connection = sqlite3.connect(":memory:")
        schema = json.loads((DB / "schemas/dev.PLACEHOLDER.app.database.LibraryDatabase/1.json").read_text())
        connection.execute(schema["database"]["entities"][0]["createSql"].replace("${TABLE_NAME}", "videos"))
        connection.execute("CREATE TABLE playlist_entries(playlistId TEXT, videoId TEXT, position INTEGER)")
        connection.execute("CREATE TABLE downloads(videoId TEXT)")
        connection.execute("CREATE TABLE queue_entries(position INTEGER, videoId TEXT)")
        connection.execute("CREATE TABLE local_notifications(videoId TEXT)")
        for i in range(104):
            connection.execute("INSERT INTO videos VALUES(?,?,?,?,?,?,?,?,?)", (str(i), "title", "channel", "https://example.test", None, 1, 1, 0, i))
        connection.execute("INSERT INTO playlist_entries VALUES('p','0',0)")
        connection.execute("INSERT INTO downloads VALUES('1')")
        connection.execute("INSERT INTO queue_entries VALUES(0,'2')")
        connection.execute("INSERT INTO local_notifications VALUES('3')")
        source = (DB / "src/main/kotlin/dev/PLACEHOLDER/app/database/VideoRecord.kt").read_text()
        sql = re.search(r'@Query\(\s*"([^"]+)"\s*,?\s*\)\s*protected abstract suspend fun pruneHistory', source).group(1)
        connection.execute(sql)
        self.assertEqual([("0",), ("1",), ("2",), ("3",)], connection.execute("SELECT id FROM videos WHERE CAST(id AS INTEGER)<4 ORDER BY id").fetchall())


if __name__ == "__main__":
    unittest.main()
