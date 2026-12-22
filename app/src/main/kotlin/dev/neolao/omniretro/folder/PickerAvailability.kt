package dev.neolao.omniretro.folder

/** The package a television answers a folder or file request with when it has no picker: an app that does nothing. */
private const val TELEVISION_STUBS_PACKAGE = "com.android.tv.frameworkpackagestubs"

/** Whether the system folder picker works: [resolverPackage], the app that answers the request, is null or the television stub when it does not. */
fun isUsablePickerPackage(resolverPackage: String?): Boolean =
    resolverPackage != null && resolverPackage != TELEVISION_STUBS_PACKAGE
