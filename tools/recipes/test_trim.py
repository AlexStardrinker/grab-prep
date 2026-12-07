import sqlite3
import unittest
from pathlib import Path

from build import left_out

HERE = Path(__file__).resolve().parent
DB = HERE.parents[1] / "app/src/main/assets/recipes.db"


class TrimTest(unittest.TestCase):
    def test_bundled_database_matches_the_kept_and_dropped_lists(self):
        con = sqlite3.connect(DB)
        ids = {i for (i,) in con.execute("SELECT id FROM recipe")}
        urls = {u for (u,) in con.execute("SELECT url FROM recipe")}
        con.close()
        kept = {int(x) for x in (HERE / "kept-ids.txt").read_text().split()}
        self.assertEqual(kept, ids)
        self.assertEqual(set(), urls & left_out())


if __name__ == "__main__":
    unittest.main()
