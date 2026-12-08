import unittest

from clean_steps import clean_steps


class CleanStepsTest(unittest.TestCase):
    def test_drops_reader_comments(self):
        self.assertEqual(clean_steps("Bake 20 minutes. Comments: Looks delicious!\nMe too"), "Bake 20 minutes.")

    def test_drops_only_the_sentence_with_a_link(self):
        self.assertEqual(clean_steps("Serve warm. Visit www.example.com for more!\nEnjoy."), "Serve warm.\nEnjoy.")

    def test_keeps_the_step_around_an_aside(self):
        self.assertEqual(clean_steps("Clean the artichokes (click here for help) and soak them."),
                         "Clean the artichokes and soak them.")

    def test_leaves_normal_steps_alone(self):
        text = "Heat to 350 F.\nStir until it makes clicking noises."
        self.assertEqual(clean_steps(text), text)


if __name__ == "__main__":
    unittest.main()
