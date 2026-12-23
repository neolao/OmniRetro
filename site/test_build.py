"""Tests of the site: python3 -m unittest discover site"""

import re
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import build


def release(tag="v9.8.7", names=("OmniRetro-v9.8.7.apk", "OmniRetro-v9.8.7-32bit.apk")):
    assets = [{"name": name, "size": 97_400_000, "url": f"https://example.org/{name}"} for name in names]
    return {"tagName": tag, "assets": assets}


class SiteTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.output = Path(folder.name) / "out"

    def pages(self, data=None):
        build.build(data or release(), self.output)
        return [(self.output / path).read_text("utf-8") for path in ("index.html", "fr/index.html")]

    def test_each_page_links_the_two_apks_of_the_release(self):
        for page in self.pages():
            self.assertIn('href="https://example.org/OmniRetro-v9.8.7.apk"', page)
            self.assertIn('href="https://example.org/OmniRetro-v9.8.7-32bit.apk"', page)
            self.assertIn("releases/tag/v9.8.7", page)
            self.assertIn("9.8.7", page)

    def test_the_readme_lists_every_console_of_the_app_and_no_other(self):
        readme = (build.ROOT / "README.md").read_text("utf-8")
        table = readme.split("\n## Consoles\n")[1].split("\n## ")[0]
        names = re.findall(r"^\| ([^|]+) \| `", table, re.MULTILINE)
        strings = build.app_strings("values")
        self.assertCountEqual(build.consoles(strings, strings), names)
        self.assertIn(f"from {len(names)} systems", readme)

    def test_the_readme_lists_every_required_bios_and_no_other(self):
        readme = (build.ROOT / "README.md").read_text("utf-8")
        table = readme.split("\n### BIOS files\n")[1].split("\n## ")[0]
        names = [name for row in re.findall(r"^\| .+", table, re.MULTILINE) for name in re.findall(r"`([^`]+)`", row)]
        catalog = (build.ROOT / "app/src/main/kotlin/dev/neolao/omniretro/bios/BiosCatalog.kt").read_text("utf-8")
        constants = dict(re.findall(r'const val (\w+) = "([^"]+)"', catalog))
        required = re.findall(r'BiosEntry\("\w+", (\w+), .*required = true\)', catalog)
        self.assertEqual(catalog.count("required = true)"), len(required))
        self.assertCountEqual([constants[name] for name in required], names)

    def test_lists_every_console_of_the_app(self):
        english, french = self.pages()
        strings = (build.ROOT / "app/src/main/res/values/strings.xml").read_text("utf-8")
        count = len(re.findall(r'<string name="system_', strings))
        self.assertGreater(count, 20)
        for page in (english, french):
            self.assertEqual(count, page.count("<li style="))
            self.assertIn(">Mega Drive</li>", page)
        self.assertIn(f"{count} systems", english)
        self.assertIn(f"{count} consoles", french)

    def test_each_page_says_its_language_and_links_the_other(self):
        english, french = self.pages()
        self.assertIn('<html lang="en">', english)
        self.assertIn('href="./fr/"', english)
        self.assertIn('<html lang="fr">', french)
        self.assertIn('href="../"', french)
        self.assertIn('hreflang="fr" aria-current="page"', french)

    def test_loads_nothing_from_another_site_and_runs_no_script(self):
        for page in self.pages():
            self.assertNotIn("<script", page)
            self.assertEqual([], re.findall(r'src="https?:', page))
        self.assertNotIn("http", (self.output / "style.css").read_text("utf-8"))

    def test_no_placeholder_is_left(self):
        for page in self.pages():
            self.assertEqual([], re.findall(r"\$\w+|\{\w+\}", page))

    def test_the_android_version_is_the_one_the_app_needs(self):
        self.assertIn("minSdk = 23\n", (build.ROOT / "app/build.gradle.kts").read_text("utf-8"))
        self.assertIn("Android 6 ", self.pages()[0])

    def test_refuses_a_release_without_its_32_bit_apk(self):
        with self.assertRaisesRegex(build.SiteError, "32bit"):
            build.build(release(names=("OmniRetro-v9.8.7.apk",)), self.output)
        self.assertFalse(self.output.exists())

    def test_refuses_a_text_missing_from_one_language(self):
        texts = {"en": {"a": "x", "b": "y"}, "fr": {"a": "x"}}
        with self.assertRaisesRegex(build.SiteError, "b"):
            build.check_texts(texts)

    def test_refuses_a_missing_image(self):
        with mock.patch.object(build.shutil, "copytree"):
            with self.assertRaisesRegex(build.SiteError, "images"):
                build.build(release(), self.output)


if __name__ == "__main__":
    unittest.main()
