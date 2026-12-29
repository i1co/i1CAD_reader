package com.i1co.icadreader.cad

/**
 * The public repository intentionally does not contain proprietary ODA binaries.
 * Place the licensed ODA Android sample/native libraries in the private integration
 * module before enabling this bridge.
 */
object OdaEngineAvailability {
    val isPackaged: Boolean by lazy {
        try {
            System.loadLibrary("OdaAndroidApp")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
