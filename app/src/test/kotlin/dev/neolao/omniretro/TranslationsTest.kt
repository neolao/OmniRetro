package dev.neolao.omniretro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * French must cover every default string with the same placeholders, and no Kotlin UI call may
 * carry a plain-text literal (item 037). Android lint cannot run offline here, hence this test.
 */
class TranslationsTest {
    // The tests run in the app module directory.
    private val mainDir = File("src/main")
    private val sourceDirs = listOf(mainDir, File("src/drive"))

    @Test
    fun `French covers every default string and plural with the same placeholders`() {
        val problems = mutableListOf<String>()
        for (dir in sourceDirs) {
            val default = parseResources(File(dir, "res/values/strings.xml").readText())
            val french = parseResources(File(dir, "res/values-fr/strings.xml").readText())
            problems += translationProblems(default, french)
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `Kotlin UI calls carry no plain-text literal`() {
        val problems = mutableListOf<String>()
        for (dir in sourceDirs) {
            File(dir, "kotlin").walkTopDown().filter { it.extension == "kt" }.forEach { file ->
                problems += hardcodedTexts(file.relativeTo(dir).path, file.readText())
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `reports a default name missing from French and a French name absent from default`() {
        val default = mapOf("a" to listOf("x"), "b" to listOf("y"))
        val french = mapOf("a" to listOf("x"), "c" to listOf("z"))
        val problems = translationProblems(default, french)
        assertEquals(2, problems.size)
        assertTrue(problems.any { "b" in it && "missing" in it })
        assertTrue(problems.any { "c" in it && "unknown" in it })
    }

    @Test
    fun `reports a placeholder mismatch and accepts a reordered one`() {
        val default = mapOf("a" to listOf("%1\$s needs %2\$d"), "b" to listOf("%1\$s and %2\$d"))
        val french = mapOf("a" to listOf("%1\$s veut"), "b" to listOf("%2\$d et %1\$s"))
        val problems = translationProblems(default, french)
        assertEquals(1, problems.size)
        assertTrue("a" in problems.single())
    }

    @Test
    fun `parses plural quantities and skips untranslatable strings`() {
        val xml =
            """<resources>
              <string name="brand" translatable="false">Brand</string>
              <string name="s">Hi %1${'$'}s</string>
              <plurals name="p"><item quantity="one">%1${'$'}d save</item><item quantity="other">%1${'$'}d saves</item></plurals>
            </resources>"""
        val parsed = parseResources(xml)
        assertEquals(setOf("s", "p"), parsed.keys)
        assertEquals(listOf("Hi %1\$s"), parsed.getValue("s"))
        assertEquals(listOf("%1\$d save", "%1\$d saves"), parsed.getValue("p"))
    }

    @Test
    fun `reports a literal in Text, text, contentDescription, label, title and Toast`() {
        val source =
            """
            Text("Hello")
            Foo(text = "Play")
            Icon(contentDescription = "Star")
            Bar(label = "Name")
            Dialog(title = "Sure?")
            Toast.makeText(context, "Saved", Toast.LENGTH_SHORT)
            """.trimIndent()
        assertEquals(6, hardcodedTexts("Sample.kt", source).size)
    }

    @Test
    fun `accepts resources, templates without words, empty literals and allowlisted animation label`() {
        val source =
            """
            Text(stringResource(R.string.ok))
            Text("${'$'}label")
            Text("")
            Text("42")
            Foo(text = name)
            """.trimIndent()
        assertTrue(hardcodedTexts("Sample.kt", source).isEmpty())
        val focus = "val s by animateFloatAsState(t, tween(1), label = \"focus\")"
        assertTrue(hardcodedTexts("kotlin/dev/neolao/omniretro/ui/FocusRing.kt", focus).isEmpty())
        assertEquals(1, hardcodedTexts("Other.kt", focus).size)
    }

    @Test
    fun `reports a literal on the line after a wrapped Text or Toast call`() {
        val source =
            """
            Text(
                "Hello",
                style = x,
            )
            Toast.makeText(
                context,
                "Saved",
                Toast.LENGTH_SHORT,
            )
            """.trimIndent()
        val found = hardcodedTexts("Sample.kt", source)
        assertEquals(2, found.size)
        assertTrue(found[0], found[0].startsWith("Sample.kt:2:"))
        assertTrue(found[1], found[1].startsWith("Sample.kt:7:"))
    }

    private val placeholder = Regex("%(\\d+\\$)?[sd]")

    private fun placeholdersOf(text: String): List<String> =
        placeholder
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private fun translationProblems(
        default: Map<String, List<String>>,
        french: Map<String, List<String>>,
    ): List<String> {
        val problems = mutableListOf<String>()
        for ((name, texts) in default) {
            val translated = french[name]
            if (translated == null) {
                problems += "$name: missing in values-fr"
                continue
            }
            // A plural quantity is compared with the default's placeholders (each translated quantity is checked against the last default quantity; quantity sets differ per language).
            val expected = placeholdersOf(texts.last())
            for (text in translated) {
                if (placeholdersOf(text) != expected) {
                    problems += "$name: placeholders of \"$text\" differ from $expected"
                }
            }
        }
        for (name in french.keys - default.keys) {
            problems += "$name: unknown in values"
        }
        return problems
    }

    /** Name to texts: one text for a string, one per quantity for plurals. Untranslatable names are left out. */
    private fun parseResources(xml: String): Map<String, List<String>> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream())
        val result = linkedMapOf<String, List<String>>()
        val nodes = document.documentElement.childNodes
        for (index in 0 until nodes.length) {
            val node = nodes.item(index) as? Element ?: continue
            if (node.getAttribute("translatable") == "false") continue
            val name = node.getAttribute("name")
            if (node.tagName == "string") {
                result[name] = listOf(node.textContent)
            }
            if (node.tagName == "plurals") {
                val items = node.getElementsByTagName("item")
                result[name] = (0 until items.length).map { items.item(it).textContent }
            }
        }
        return result
    }

    // Animation labels are debug names, not user text: one named file:literal pair.
    private val allowedLiterals = setOf("ui/FocusRing.kt" to "focus")

    private val textSlots =
        listOf(
            Regex("""\bText\(\s*"((?:[^"\\]|\\.)*)""""),
            Regex("""\b(?:text|contentDescription|label|title)\s*=\s*"((?:[^"\\]|\\.)*)""""),
            Regex("""Toast\.makeText\((?:[^"()]|\(\))*,\s*"((?:[^"\\]|\\.)*)""""),
        )

    private val template = Regex("""\$\{[^}]*}|\$\w+""")

    /** Lines of [source] that give a literal with a letter to a UI text slot (templates removed first). */
    private fun hardcodedTexts(
        path: String,
        source: String,
    ): List<String> {
        val found = mutableListOf<String>()
        for (slot in textSlots) {
            for (match in slot.findAll(source)) {
                val literal = match.groupValues[1]
                val hasLetter = template.replace(literal, "").any { it.isLetter() }
                val allowed = allowedLiterals.any { (file, text) -> path.endsWith(file) && literal == text }
                val line = source.substring(0, match.groups[1]!!.range.first).count { it == '\n' } + 1
                if (hasLetter && !allowed) found += "$path:$line: \"$literal\""
            }
        }
        return found
    }
}
