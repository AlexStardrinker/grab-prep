"""Checks for meal types and cooking times. Run: python -m unittest discover tools/recipes"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from enrich import is_lunch, meal_type, step_minutes, total_minutes  # noqa: E402


class MealTypes(unittest.TestCase):
    def test_dinners(self):
        self.assertEqual(meal_type("Black-Peppered Chicken Spaghetti", "chicken|spaghetti|pepper|garlic"), "main")
        self.assertEqual(meal_type("Bolognese Sauce and Penne Pasta", "beef|onion|tomato sauce|pasta"), "main")
        self.assertEqual(meal_type("Broiled Tofu Over Cilantro Pesto", "tofu|cilantro|lime|soy sauce"), "main")
        self.assertEqual(meal_type("Ham and Onion Pie", "flour|ham|onion|eggs|cream"), "main")
        self.assertEqual(meal_type("Washington Salad", "carrots|celery|shrimp|mayonnaise"), "main")

    def test_sides(self):
        self.assertEqual(meal_type("Roasted Radish and Carrot Medley", "radishes|carrots|olive oil|salt"), "side")
        self.assertEqual(meal_type("Arugula Salad", "garlic|lettuce|arugula|mushrooms"), "side")

    def test_sauces_and_basics_leave_dinner(self):
        self.assertEqual(meal_type("Teriyaki Sauce", "soy sauce|sugar|wine|garlic|ginger"), "basics")
        self.assertEqual(meal_type("Light Walnut and Basil Pesto", "basil|walnuts|olive oil|parmesan"), "basics")
        self.assertEqual(meal_type("Grill Seasoning", "salt|pepper|paprika|garlic powder"), "basics")

    def test_dish_with_a_basic_is_the_dish(self):
        self.assertEqual(meal_type("Strawberry Tart & Balsamic Glaze", "strawberries|sugar|flour|butter|balsamic vinegar"), "sweet")

    def test_sweets_drinks_breakfast(self):
        self.assertEqual(meal_type("Spritz Cookies", "powdered sugar|butter|vanilla extract|eggs|flour"), "sweet")
        self.assertEqual(meal_type("Applesauce Brownies", "oil|applesauce|cocoa powder|sugar|flour"), "sweet")
        self.assertEqual(meal_type("Nanajenns Pumpkin Bread", "sugar|eggs|pumpkin|flour|cinnamon|molasses"), "sweet")
        self.assertEqual(meal_type("Dulce De Leche Hot Chocolate", "milk|cream|condensed milk|cocoa powder"), "drink")
        self.assertEqual(meal_type("Banana Smoothie", "bananas|milk|honey"), "drink")
        self.assertEqual(meal_type("Classic Waffles", "flour|salt|baking powder|sugar|eggs|milk"), "breakfast")
        self.assertEqual(meal_type("Apple Dutch Baby Pancake", "butter|apples|sugar|eggs|flour|milk"), "breakfast")


class Lunch(unittest.TestCase):
    def test_lunches(self):
        self.assertTrue(is_lunch("Barbecue Chicken Sandwiches", "main"))
        self.assertTrue(is_lunch("Corn and Shrimp Chowder", "main"))
        self.assertTrue(is_lunch("Spicy Basil Chicken Lettuce Wraps", "main"))
        self.assertTrue(is_lunch("Strawberry and Pecan Salad", "side"))
        self.assertTrue(is_lunch("Onion Chicken Soup With Sauteed Mushrooms", "main"))
        self.assertTrue(is_lunch("Cabbage Fried Rice", "side"))

    def test_not_lunches(self):
        self.assertFalse(is_lunch("Black-Peppered Chicken Spaghetti", "main"))
        self.assertFalse(is_lunch("Roasted Radish and Carrot Medley", "side"))
        self.assertFalse(is_lunch("Fruit Salad", "sweet"))
        self.assertFalse(is_lunch("Teriyaki Sauce", "basics"))
        self.assertFalse(is_lunch("Breakfast Burrito", "breakfast"))


class Times(unittest.TestCase):
    def test_longest_time_in_a_step(self):
        self.assertEqual(step_minutes("Bake for 20-25 minutes, checking after 15 minutes."), 25)
        self.assertEqual(step_minutes("Simmer for 1 1/2 hours."), 90)
        self.assertEqual(step_minutes("Chill overnight."), 480)
        self.assertEqual(step_minutes("Stir well."), 0)
        self.assertEqual(step_minutes("Cook for a few minutes."), 3)

    def test_total_adds_prep_and_rounds(self):
        self.assertEqual(total_minutes(["Fry 5 minutes.", "Bake 10 minutes."], "eggs|cheese|butter|salt"), 20)
        self.assertIsNone(total_minutes(["Mix and serve."], "eggs|cheese"))


if __name__ == "__main__":
    unittest.main()
