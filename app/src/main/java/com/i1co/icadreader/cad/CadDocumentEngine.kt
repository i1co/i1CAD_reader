package com.i1co.icadreader.cad

import android.content.Context
import android.net.Uri
import android.view.View

/** Read-only boundary for a native CAD renderer (for example, an ODA Android SDK adapter). */
interface CadDocumentEngine {
    val supportedExtensions: Set<String>
    fun canOpen(uri: Uri, displayName: String?): Boolean
    fun createViewer(context: Context, uri: Uri): View
    fun close()
}

/** The UI must report this state until a licensed CAD engine is installed and initialized. */
sealed interface CadOpenResult {
    data class Opened(val viewer: View) : CadOpenResult
    data class Unsupported(val extension: String?) : CadOpenResult
    data class EngineUnavailable(val reason: String) : CadOpenResult
    data class Failed(val reason: String) : CadOpenResult
}
