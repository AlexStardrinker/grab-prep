"""Checks for the ingredient-line cleaner and food mapping. Run: python -m unittest discover tools/recipes"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from clean_line import clean, is_section_header  # noqa: E402
from vocab import Vocab  # noqa: E402
from build import split_numbered_steps  # noqa: E402

V = Vocab()


def foods(line):
    phrase, _ = clean(line)
    return V.map(phrase)


class CleanAndMap(unittest.TestCase):
    def test_quantities_units_and_prep_words_go(self):
        self.assertEqual(foods("2 large onions, finely chopped"), ["onion"])
        self.assertEqual(foods("1 1/2 cups all-purpose flour"), ["flour"])
        self.assertEqual(foods("½ cup (100 g) rolled oats"), ["oats"])
        self.assertEqual(foods("3 cloves garlic, minced"), ["garlic"])

    def test_food_after_the_comma(self):
        self.assertEqual(foods("3 cups thinly sliced, raw zucchini"), ["zucchini"])

    def test_aliases(self):
        self.assertEqual(foods("3 scallions, sliced"), ["green onion"])
        self.assertEqual(foods("1 tbsp extra virgin olive oil"), ["olive oil"])
        self.assertEqual(foods("2 tablespoons fresh lemon juice"), ["lemon"])
        self.assertEqual(foods("1 lb ground beef"), ["beef"])

    def test_and_or(self):
        self.assertEqual(foods("Salt and pepper to taste"), ["salt", "pepper"])
        self.assertEqual(foods("1/2 cup butter or margarine"), ["butter"])

    def test_cut_names_do_not_win(self):
        self.assertEqual(foods("2 swordfish steaks"), ["fish"])

    def test_optional(self):
        self.assertTrue(clean("Fresh basil, to garnish")[1])
        self.assertFalse(clean("2 eggs")[1])

    def test_non_foods_are_dropped(self):
        self.assertEqual(foods("Ice cubes"), [])

    def test_unknown(self):
        self.assertIsNone(foods("1 cup unobtainium shavings"))

    def test_section_headers(self):
        self.assertTrue(is_section_header("For the sauce:"))
        self.assertTrue(is_section_header("FOR THE CRUST:"))
        self.assertFalse(is_section_header("2 cups milk"))


class Steps(unittest.TestCase):
    def test_numbered_steps_split(self):
        self.assertEqual(
            split_numbered_steps("1 Boil 2 cups of water. 2 Add the pasta. 3 Drain."),
            ["Boil 2 cups of water.", "Add the pasta.", "Drain."],
        )


if __name__ == "__main__":
    unittest.main()
