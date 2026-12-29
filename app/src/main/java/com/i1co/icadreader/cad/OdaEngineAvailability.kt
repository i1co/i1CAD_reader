package com.i1co.icadreader.cad

/**
 * True only after the licensed ODA Android SDK native libraries AND the
 * ICAD-specific JNI rendering adapter are packaged and wired to the viewer.
 * Merely finding a native .so file is not proof that the renderer is usable.
 */
object OdaEngineAvailability {
    const val isPackaged: Boolean = false
}
