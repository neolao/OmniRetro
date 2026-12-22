package dev.neolao.omniretro.folder

import java.io.FileNotFoundException

/** What the browser shows: nothing yet, the storage volumes, or the folder [id] shown as [path]. */
sealed interface BrowserPlace {
    data object LoadingVolumes : BrowserPlace

    data object Volumes : BrowserPlace

    // Compared by value: the browser lists the folder again only when the place changes.
    data class Folder(
        val id: String,
        val path: String,
    ) : BrowserPlace
}

/**
 * Where the browser stands given the [volumes] (null while they load) and the open folder [folderId], which may have
 * been saved by a previous run: a folder on a volume that is gone (a removed card) leaves the volumes list.
 */
fun browserPlace(
    volumes: List<StorageVolume>?,
    folderId: String?,
): BrowserPlace {
    if (volumes == null) {
        return BrowserPlace.LoadingVolumes
    }
    if (folderId == null) {
        return BrowserPlace.Volumes
    }
    val path = pathLabelOf(folderId, volumes)
    if (path == null) {
        return BrowserPlace.Volumes
    }
    return BrowserPlace.Folder(folderId, path)
}

sealed interface Listing {
    data object Loading : Listing

    data object Unreadable : Listing

    class Folders(
        val folders: List<DocumentChild>,
    ) : Listing
}

/** The folders of [folderId] to browse; [Listing.Unreadable] when it is gone or cannot be read. Blocking. */
fun listingOf(
    documents: DirectoryDocuments,
    folderId: String,
): Listing {
    try {
        return Listing.Folders(browsableFolders(documents.children(folderId)))
    } catch (e: FileNotFoundException) {
        return Listing.Unreadable
    }
}
