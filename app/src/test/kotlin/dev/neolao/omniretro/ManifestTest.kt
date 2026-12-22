package dev.neolao.omniretro

import dev.neolao.omniretro.folder.FOLDER_AUTHORITY_SUFFIX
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

    private fun mainActivity(document: Document): Element {
        val activities = document.getElementsByTagName("activity")
        return (0 until activities.length)
            .map { activities.item(it) as Element }
            .first { it.getAttributeNS(androidNs, "name") == ".MainActivity" }
    }

    private fun launcherCategories(activity: Element): List<String> {
        val categories = activity.getElementsByTagName("category")
        return (0 until categories.length).map { (categories.item(it) as Element).getAttributeNS(androidNs, "name") }
    }

    private fun optionalFeatures(document: Document): Map<String, String> {
        val features = document.getElementsByTagName("uses-feature")
        return (0 until features.length)
            .map { features.item(it) as Element }
            .filter { it.hasAttributeNS(androidNs, "name") }
            .associate { it.getAttributeNS(androidNs, "name") to it.getAttributeNS(androidNs, "required") }
    }

    @Test
    fun `main activity is in both the phone and the television launcher`() {
        val categories = launcherCategories(mainActivity(manifest()))
        assertTrue(categories.contains("android.intent.category.LAUNCHER"))
        assertTrue(categories.contains("android.intent.category.LEANBACK_LAUNCHER"))
    }

    @Test
    fun `application has a television banner that exists`() {
        val banner = applicationAttribute(manifest(), "banner")
        assertEquals("@drawable/banner", banner)
        assertTrue(File(mainDir, "res/drawable-xhdpi/banner.png").isFile)
    }

    @Test
    fun `touchscreen, leanback and gamepad are declared as not required`() {
        val features = optionalFeatures(manifest())
        for (name in listOf("android.hardware.touchscreen", "android.software.leanback", "android.hardware.gamepad")) {
            assertEquals("$name must be optional", "false", features[name])
        }
    }

    @Test
    fun `reports a feature declared without required false`() {
        val xml = """<manifest xmlns:android="$androidNs"><uses-feature android:name="F" /></manifest>"""
        assertEquals("", optionalFeatures(parse(xml))["F"])
    }

    private fun foldersProvider(document: Document): Element {
        val providers = document.getElementsByTagName("provider")
        return (0 until providers.length)
            .map { providers.item(it) as Element }
            .first { it.getAttributeNS(androidNs, "name") == ".folder.FolderDocumentsProvider" }
    }

    @Test
    fun `folder provider is a protected documents provider on the app id`() {
        val provider = foldersProvider(manifest())
        assertEquals(
            "\${applicationId}$FOLDER_AUTHORITY_SUFFIX",
            provider.getAttributeNS(androidNs, "authorities"),
        )
        assertEquals("true", provider.getAttributeNS(androidNs, "exported"))
        assertEquals("true", provider.getAttributeNS(androidNs, "grantUriPermissions"))
        assertEquals("android.permission.MANAGE_DOCUMENTS", provider.getAttributeNS(androidNs, "permission"))
    }

    @Test
    fun `folder provider is not offered to the system pickers`() {
        val provider = foldersProvider(manifest())
        assertEquals(0, provider.getElementsByTagName("intent-filter").length)
    }

    private fun declaredPermissions(document: Document): Map<String, String> {
        val permissions = document.getElementsByTagName("uses-permission")
        return (0 until permissions.length)
            .map { permissions.item(it) as Element }
            .associate { it.getAttributeNS(androidNs, "name") to it.getAttributeNS(androidNs, "maxSdkVersion") }
    }

    @Test
    fun `storage permissions are declared, the runtime ones only up to Android 10`() {
        val permissions = declaredPermissions(manifest())
        assertTrue(permissions.containsKey("android.permission.MANAGE_EXTERNAL_STORAGE"))
        assertEquals("29", permissions["android.permission.READ_EXTERNAL_STORAGE"])
        assertEquals("29", permissions["android.permission.WRITE_EXTERNAL_STORAGE"])
    }

    @Test
    fun `legacy external storage is requested for Android 10`() {
        assertEquals("true", applicationAttribute(manifest(), "requestLegacyExternalStorage"))
    }

    @Test
    fun `the folder pickers can be seen from Android 11`() {
        val queries = manifest().getElementsByTagName("queries").item(0) as Element
        val actions = queries.getElementsByTagName("action")
        val names = (0 until actions.length).map { (actions.item(it) as Element).getAttributeNS(androidNs, "name") }
        assertTrue(names.contains("android.intent.action.OPEN_DOCUMENT_TREE"))
    }

    @Test
    fun `the folder browser is an activity of the app only`() {
        val activities = manifest().getElementsByTagName("activity")
        val browser =
            (0 until activities.length)
                .map { activities.item(it) as Element }
                .first { it.getAttributeNS(androidNs, "name") == ".settings.FolderBrowserActivity" }
        assertEquals("false", browser.getAttributeNS(androidNs, "exported"))
    }
}
