package dev.neolao.omniretro.folder

import java.io.IOException

/** Simulates a process death: not an IOException, so no cleanup code gets to run. */
class Crash : RuntimeException("simulated crash")

/**
 * A [Folder] over [inner] that fails the [failAt]th changing call (create, write, rename, delete),
 * as an [IOException] or, with [crash], as a [Crash]. [renamedTo] lets a provider give another name.
 */
class FaultyFolder(
    private val inner: Folder,
    private val failAt: Int = Int.MAX_VALUE,
    private val crash: Boolean = false,
    private val renamedTo: (String) -> String = { it },
    private val listingFails: Boolean = false,
) : Folder {
    var changes = 0
        private set

    /** Every name given to a created or renamed file. */
    val namesGiven = mutableListOf<String>()

    private fun change() {
        changes++
        if (changes == failAt) {
            if (crash) {
                throw Crash()
            }
            throw IOException("injected failure at change $failAt")
        }
    }

    override fun find(name: String): Entry? {
        if (listingFails) {
            throw IOException("cannot list")
        }
        return inner.find(name)
    }

    override fun names(): List<String> = inner.names()

    override fun entries(): List<Entry> = inner.entries()

    override fun folders(): Map<String, Folder> = inner.folders()

    override fun subfolder(
        name: String,
        create: Boolean,
    ): Folder? = inner.subfolder(name, create)

    override fun create(name: String): Entry {
        change()
        namesGiven.add(name)
        return inner.create(name)
    }

    override fun rename(
        entry: Entry,
        name: String,
    ): String {
        change()
        namesGiven.add(name)
        return inner.rename(entry, renamedTo(name))
    }

    override fun delete(entry: Entry) {
        change()
        inner.delete(entry)
    }

    override fun read(entry: Entry): ByteArray = inner.read(entry)

    override fun writeSynced(
        entry: Entry,
        bytes: ByteArray,
    ) {
        change()
        inner.writeSynced(entry, bytes)
    }
}
