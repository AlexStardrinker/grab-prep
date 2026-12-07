import tempfile
import unittest
from pathlib import Path

import texts


class ParseBlocksTest(unittest.TestCase):
    def parse(self, body):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "00001.txt"
            path.write_text(body, encoding="utf-8")
            return texts.parse_blocks(path)

    def test_reads_title_ingredients_headings_and_steps(self):
        got = self.parse("# 7\nSopa\n## Para a sopa\n- 1 cebola\n> Pique.\n> Cozinhe.\n\n# 8\nBolo\n- ovos\n> Asse.\n")
        self.assertEqual(got[7], ("Sopa", ["## Para a sopa", "1 cebola"], ["Pique.", "Cozinhe."]))
        self.assertEqual(got[8], ("Bolo", ["ovos"], ["Asse."]))

    def test_rejects_unmarked_lines_and_repeats(self):
        with self.assertRaises(ValueError):
            self.parse("# 7\nSopa\n1 cebola\n")
        with self.assertRaises(ValueError):
            self.parse("# 7\nSopa\n> a\n# 7\nSopa\n> a\n")

    def test_export_round_trips(self):
        block = texts.block(5, "Soup", ["## For it", "1 onion"], ["Chop.", "Cook."])
        self.assertEqual(self.parse(block)[5], ("Soup", ["## For it", "1 onion"], ["Chop.", "Cook."]))


if __name__ == "__main__":
    unittest.main()
