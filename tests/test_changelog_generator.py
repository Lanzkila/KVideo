import unittest

from scripts.generate_changelog import classify, render


class ChangelogGeneratorTests(unittest.TestCase):
    def test_conventional_commit_categories(self):
        self.assertEqual(classify("feat(player): add subtitle picker"), ("Features", "add subtitle picker"))
        self.assertEqual(classify("fix: release player on exit"), ("Fixes", "release player on exit"))

    def test_non_conventional_commit_falls_back_to_other(self):
        self.assertEqual(classify("Update documentation"), ("Other", "Update documentation"))

    def test_render_groups_dates_and_escapes_markdown_brackets(self):
        output = render({
            "2026-12-07": {"Features": [("abc1234", "add [queue] screen")]},
            "2026-12-08": {"Fixes": [("def5678", "fix player release")]},
        })
        self.assertLess(output.index("2026-12-08"), output.index("2026-12-07"))
        self.assertIn(r"add \[queue\] screen", output)
        self.assertIn("https://github.com/Lanzkila/KVideo/commit/abc1234", output)

    def test_empty_history(self):
        self.assertEqual(render({}), "_No tracked commits yet._")


if __name__ == "__main__":
    unittest.main()
