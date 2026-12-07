import unittest

from dedupe import dedupe, title_key


def row(title, foods, steps="Mix everything together and bake until golden.", ingredients=None, source="foodista"):
    ingredients = ingredients or "\n".join("1 cup " + f for f in foods)
    return (source, title, "someone", "https://example.org/" + title, "|".join(foods), ingredients, steps)


class TitleKeyTest(unittest.TestCase):
    def test_numbered_and_filler_variants_match(self):
        self.assertEqual(title_key("Crêpes II"), title_key("Crepes"))
        self.assertEqual(title_key("Hummus 3"), title_key("Easy Hummus!"))
        self.assertEqual(title_key("Sausage-Rice Casserole"), title_key("Sausage Rice Casserole"))
        self.assertEqual(title_key("Roast Chicken (Rosemary Flavored)"), title_key("Roast Chicken"))

    def test_different_dishes_and_diets_differ(self):
        self.assertNotEqual(title_key("Apple Pie"), title_key("Apple Cake"))
        self.assertNotEqual(title_key("Chocolate Chip Cookies (Gluten-Free)"), title_key("Chocolate Chip Cookies"))
        self.assertNotEqual(title_key("Vegan Chili"), title_key("Chili"))


class DedupeTest(unittest.TestCase):
    def test_keeps_the_most_complete_version(self):
        short = row("Crêpes II", ["flour", "eggs", "milk"], steps="Mix and fry.")
        full = row("Crepes", ["flour", "eggs", "milk", "butter"],
                   steps="Whisk the flour, eggs and milk.\nRest the batter for 30 minutes.\nFry thin crepes in butter.")
        kept, removed = dedupe([short, full])
        self.assertEqual(kept, [full])
        self.assertEqual(removed, [(short, full)])

    def test_same_name_different_foods_both_stay(self):
        a = row("Apple Cake", ["apples", "flour", "oil", "walnuts", "vanilla extract"])
        b = row("Apple Cake", ["apples", "flour", "butter", "nutmeg", "whipped cream"])
        kept, removed = dedupe([a, b])
        self.assertEqual(len(kept), 2)
        self.assertEqual(removed, [])

    def test_salt_pepper_and_water_do_not_count(self):
        a = row("Fried Rice", ["rice", "eggs", "soy sauce", "salt", "pepper", "water"])
        b = row("Fried Rice", ["rice", "eggs", "peas", "carrots"])
        kept, _ = dedupe([a, b])
        self.assertEqual(len(kept), 2)  # 2 of 5 real foods shared

    def test_reposts_with_identical_steps_are_duplicates(self):
        steps = "Cut the chicken into strips.\nStir fry with the vegetables and soy sauce for five minutes."
        a = row("Oriental Chicken Stir Fry", ["chicken", "soy sauce", "broccoli", "carrots"], steps=steps)
        b = row("Asian Chicken Stir Fry", ["chicken", "soy sauce", "broccoli", "carrots"], steps=steps)
        kept, removed = dedupe([a, b])
        self.assertEqual(len(kept), 1)
        self.assertEqual(len(removed), 1)

    def test_shared_generic_steps_alone_are_not_enough(self):
        steps = "Blend until smooth."
        a = row("Banana Smoothie", ["bananas", "yogurt", "honey"], steps=steps)
        b = row("Berry Smoothie", ["raspberries", "almond milk", "chia seeds"], steps=steps)
        kept, _ = dedupe([a, b])
        self.assertEqual(len(kept), 2)

    def test_order_of_input_is_kept(self):
        a = row("Zucchini Bread", ["zucchini", "flour", "sugar"])
        b = row("Apple Pie", ["apples", "flour", "butter"])
        kept, _ = dedupe([a, b])
        self.assertEqual(kept, [a, b])


if __name__ == "__main__":
    unittest.main()
