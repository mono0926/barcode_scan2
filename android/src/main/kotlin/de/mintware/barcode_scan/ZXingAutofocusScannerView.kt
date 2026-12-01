package de.mintware.barcode_scan

import android.content.Context
import android.hardware.Camera
import android.os.Handler
import android.os.Looper
import me.dm7.barcodescanner.core.CameraWrapper
import me.dm7.barcodescanner.zxing.ZXingScannerView
import java.util.concurrent.atomic.AtomicInteger

class ZXingAutofocusScannerView(context: Context) : ZXingScannerView(context) {

    private val session = AtomicInteger(0)
    private var callbackFocus = false
    private var autofocusPresence = false

    override fun startCamera(cameraId: Int) {
        val sessionId = session.incrementAndGet()
        Thread {
            val camera = try {
                if (cameraId == -1) Camera.open() else Camera.open(cameraId)
            } catch (ex: Exception) {
                null
            }
            configureFocus(camera)
            Handler(Looper.getMainLooper()).post {
                if (sessionId != session.get()) {
                    try {
                        camera?.release()
                    } catch (ex: Exception) {
                    }
                    return@post
                }
                super.setupCameraPreview(CameraWrapper.getWrapper(camera, cameraId))
            }
        }.start()
    }

    override fun stopCamera() {
        session.incrementAndGet()
        super.stopCamera()
    }

    override fun setupCameraPreview(cameraWrapper: CameraWrapper?) {
        super.setupCameraPreview(cameraWrapper)
    }

    private fun configureFocus(camera: Camera?) {
        try {
            val parameters = camera?.parameters ?: return
            val modes = parameters.supportedFocusModes
            autofocusPresence = modes?.contains(Camera.Parameters.FOCUS_MODE_AUTO) == true
            if (modes != null &&
                modes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)
            ) {
                parameters.focusMode = Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE
                camera.parameters = parameters
            }
        } catch (ex: Exception) {
            callbackFocus = true
        }
    }

    override fun setAutoFocus(state: Boolean) {
        //Fix to avoid crash on devices without autofocus (Issue #226)
        if (autofocusPresence) {
            super.setAutoFocus(callbackFocus)
        }
    }
}
