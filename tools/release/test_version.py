import unittest

import version

LOG = """# Changelog

## [Unreleased]

- New thing.

## [0.1.0] - 2026-12-10

- First.
"""


class VersionTests(unittest.TestCase):
    def test_code_grows_with_version(self):
        self.assertEqual(version.version_code("0.1.0"), 1_000_100)
        self.assertLess(version.version_code("0.9.9"), version.version_code("0.10.0"))
        self.assertLess(version.version_code("0.99.99"), version.version_code("1.0.0"))
        self.assertGreater(version.version_code("0.0.0"), 600_000)  # above the old CI run numbers

    def test_bump(self):
        self.assertEqual(version.next_version("0.1.4", "patch"), "0.1.5")
        self.assertEqual(version.next_version("0.1.4", "minor"), "0.2.0")
        self.assertEqual(version.next_version("0.1.4", "major"), "1.0.0")
        for old, part in [("0.1.99", "patch"), ("0.99.9", "minor"), ("99.0.0", "major")]:
            with self.assertRaises(SystemExit):
                version.next_version(old, part)

    def test_sections(self):
        self.assertEqual(version.section(LOG, "Unreleased"), "- New thing.")
        self.assertEqual(version.section(LOG, "0.1.0"), "- First.")
        self.assertIsNone(version.section(LOG, "0.2.0"))

    def test_release_moves_unreleased(self):
        out = version.release_changelog(LOG, "0.2.0", "2027-01-01")
        self.assertEqual(version.section(out, "Unreleased"), "")
        self.assertEqual(version.section(out, "0.2.0"), "- New thing.")
        with self.assertRaises(SystemExit):
            version.release_changelog(out, "0.2.1", "2027-01-02")


if __name__ == "__main__":
    unittest.main()
