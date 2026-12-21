package dev.neolao.omniretro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Comment
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The manifest keeps app data off every Android copy, refuses cleartext traffic and explains each
 * permission it declares (item 017).
 */
class ManifestTest {
    // The tests run in the app module directory.
    private val mainDir = File("src/main")
    private val androidNs = "http://schemas.android.com/apk/res/android"
    private val allDomains = listOf("root", "file", "database", "sharedpref", "external")

    private fun parse(xml: String): Document {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newDocumentBuilder().parse(xml.byteInputStream())
    }

    private fun manifest(): Document = parse(File(mainDir, "AndroidManifest.xml").readText())

    private fun applicationAttribute(
        document: Document,
        name: String,
    ): String {
        val application = document.getElementsByTagName("application").item(0) as Element
        return application.getAttributeNS(androidNs, name)
    }

    private fun excludedDomains(
        document: Document,
        section: String,
    ): List<String>? {
        val node = document.getElementsByTagName(section).item(0) as Element? ?: return null
        val excludes = node.getElementsByTagName("exclude")
        return (0 until excludes.length).map { (excludes.item(it) as Element).getAttribute("domain") }
    }

    private fun rulesProblems(document: Document): List<String> {
        val problems = mutableListOf<String>()
        for (section in listOf("cloud-backup", "device-transfer")) {
            val excluded = excludedDomains(document, section)
            if (excluded == null) {
                problems += "$section section is missing"
            } else if (excluded.sorted() != allDomains.sorted()) {
                problems += "$section excludes $excluded, expected $allDomains"
            }
        }
        return problems
    }

    private fun previousSignificant(node: Node): Node? {
        var previous = node.previousSibling
        while (previous != null && previous.nodeType == Node.TEXT_NODE && previous.textContent.isBlank()) {
            previous = previous.previousSibling
        }
        return previous
    }

    private fun uncommentedPermissions(document: Document): List<String> {
        val permissions = document.getElementsByTagName("uses-permission")
        return (0 until permissions.length)
            .map { permissions.item(it) as Element }
            .filter { permission ->
                val previous = previousSignificant(permission)
                previous !is Comment || previous.data.isBlank()
            }.map { it.getAttributeNS(androidNs, "name") }
    }

    @Test
    fun `manifest refuses Android backup`() {
        assertEquals("false", applicationAttribute(manifest(), "allowBackup"))
    }

    @Test
    fun `manifest refuses cleartext traffic`() {
        assertEquals("false", applicationAttribute(manifest(), "usesCleartextTraffic"))
    }

    @Test
    fun `data extraction rules exclude every domain from cloud backup and device transfer`() {
        val resource = applicationAttribute(manifest(), "dataExtractionRules")
        assertEquals("@xml/data_extraction_rules", resource)
        val rules = parse(File(mainDir, "res/xml/data_extraction_rules.xml").readText())
        val problems = rulesProblems(rules)
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `every declared permission is preceded by a comment`() {
        val missing = uncommentedPermissions(manifest())
        assertTrue("Permissions without a comment: $missing", missing.isEmpty())
    }

    @Test
    fun `reports a permission with no comment`() {
        val xml = """<manifest xmlns:android="$androidNs"><uses-permission android:name="A" /></manifest>"""
        assertEquals(listOf("A"), uncommentedPermissions(parse(xml)))
    }

    @Test
    fun `reports a permission whose comment is separated by another element`() {
        val xml = """<manifest xmlns:android="$androidNs"><!-- why -->
            <uses-permission android:name="A" /><uses-permission android:name="B" /></manifest>"""
        assertEquals(listOf("B"), uncommentedPermissions(parse(xml)))
    }

    @Test
    fun `reports a permission with an empty comment`() {
        val xml = """<manifest xmlns:android="$androidNs"><!-- -->
            <uses-permission android:name="A" /></manifest>"""
        assertEquals(listOf("A"), uncommentedPermissions(parse(xml)))
    }

    @Test
    fun `reports a missing section and an incomplete domain list`() {
        val xml = """<data-extraction-rules>
            <cloud-backup><exclude domain="root"/></cloud-backup></data-extraction-rules>"""
        val problems = rulesProblems(parse(xml))
        assertEquals(2, problems.size)
        assertTrue(problems[0].startsWith("cloud-backup excludes"))
        assertEquals("device-transfer section is missing", problems[1])
    }
}
