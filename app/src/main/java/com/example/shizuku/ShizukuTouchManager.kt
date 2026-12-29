package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.IBinder
import android.view.Display
import android.view.Surface
import com.example.BuildConfig
import com.example.data.recording.RecordingSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import rikka.shizuku.Shizuku

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
    LISTENING,
    ERROR
}

data class ShizukuUiState(
    val status: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val detectedDevice: TouchDeviceInfo? = null,
    val lastError: String? = null,
    val panelIsPortrait: Boolean = true
) {
    val isReadyOrListening: Boolean
        get() = status == ShizukuStatus.READY || status == ShizukuStatus.LISTENING
}

/**
 * Coordinates Shizuku binder state, permission flow, read-only UserService binding,
 * DisplayManager rotation mapping, and forwarding real BGMI taps to RecordingSessionManager.
 */
class ShizukuTouchManager(
    private val context: Context,
    private val recordingManager: RecordingSessionManager
) {
    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val REQUEST_CODE_PERMISSION = 4910
    }

    private val _state = MutableStateFlow(ShizukuUiState())
    val state: StateFlow<ShizukuUiState> = _state.asStateFlow()

    @Volatile
    private var touchService: ITouchEventService? = null

    @Volatile
    private var listeningActive = false

    private var pendingStartAfterBind = false

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        touchService = null
        listeningActive = false
        pendingStartAfterBind = false
        refreshStatus()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_PERMISSION) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                refreshStatus()
                bindAndDetect()
            } else {
                _state.update {
                    it.copy(
                        status = ShizukuStatus.PERMISSION_REQUIRED,
                        lastError = "Shizuku permission denied."
                    )
                }
            }
        }
    }

    private val tapCallback = object : ITouchEventCallback.Stub() {
        override fun onTapDown(normalizedX: Float, normalizedY: Float, timestampMs: Long) {
            val rotation = readCurrentDisplayRotation()
            val mapped = TouchEventParser.mapNativeToDisplay(
                nativeX = normalizedX,
                nativeY = normalizedY,
                displayRotation = rotation,
                panelIsPortrait = _state.value.panelIsPortrait
            )
            recordingManager.recordTap(mapped.first, mapped.second)
        }

        override fun onDeviceDetected(devicePath: String?, maxX: Int, maxY: Int) {
            // Device metadata handled synchronously via detectTouchDevice()
        }

        override fun onError(message: String?) {
            listeningActive = false
            _state.update {
                it.copy(
                    status = ShizukuStatus.ERROR,
                    lastError = message ?: "Touch listener error"
                )
            }
        }
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuTouchUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("clawlab_touch_reader")
            .debuggable(BuildConfig.DEBUG)
            .version(1)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val svc = ITouchEventService.Stub.asInterface(binder)
            touchService = svc
            detectDeviceInternal(svc)
            if (pendingStartAfterBind) {
                pendingStartAfterBind = false
                startStreamInternal(svc)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            touchService = null
            listeningActive = false
            refreshStatus()
        }
    }

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
    }

    fun isShizukuInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    }.getOrDefault(false)

    fun refreshStatus() {
        val status = when {
            !isShizukuInstalled() -> ShizukuStatus.NOT_INSTALLED
            !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> ShizukuStatus.NOT_RUNNING
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) -> {
                if (listeningActive) ShizukuStatus.LISTENING else ShizukuStatus.READY
            }
            else -> ShizukuStatus.PERMISSION_REQUIRED
        }
        _state.update {
            it.copy(
                status = status,
                lastError = if (status == ShizukuStatus.READY || status == ShizukuStatus.LISTENING) null else it.lastError
            )
        }
    }

    fun requestPermission() {
        refreshStatus()
        val current = _state.value.status
        if (current == ShizukuStatus.READY || current == ShizukuStatus.LISTENING) {
            bindAndDetect()
            return
        }
        if (current == ShizukuStatus.PERMISSION_REQUIRED) {
            runCatching {
                if (!Shizuku.shouldShowRequestPermissionRationale()) {
                    Shizuku.requestPermission(REQUEST_CODE_PERMISSION)
                } else {
                    Shizuku.requestPermission(REQUEST_CODE_PERMISSION)
                }
            }.onFailure { t ->
                _state.update { it.copy(status = ShizukuStatus.ERROR, lastError = t.message) }
            }
        }
    }

    fun setPanelIsPortrait(isPortrait: Boolean) {
        _state.update { it.copy(panelIsPortrait = isPortrait) }
    }

    fun bindAndDetect() {
        refreshStatus()
        if (!_state.value.isReadyOrListening) return
        val existing = touchService
        if (existing != null) {
            detectDeviceInternal(existing)
            return
        }
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure { t ->
            _state.update { it.copy(status = ShizukuStatus.ERROR, lastError = t.message) }
        }
    }

    fun startListening(): Boolean {
        refreshStatus()
        if (!_state.value.isReadyOrListening) return false
        val svc = touchService
        if (svc == null) {
            pendingStartAfterBind = true
            bindAndDetect()
            return true
        }
        return startStreamInternal(svc)
    }

    private fun detectDeviceInternal(svc: ITouchEventService): TouchDeviceInfo? {
        return runCatching {
            val raw = svc.detectTouchDevice().orEmpty()
            if (raw.startsWith("ERR|")) {
                _state.update { it.copy(status = ShizukuStatus.ERROR, lastError = raw.removePrefix("ERR|")) }
                null
            } else if (raw.isBlank()) {
                _state.update { it.copy(detectedDevice = null, lastError = "No multi-touch device found via getevent.") }
                null
            } else {
                val parts = raw.split("|")
                val info = TouchDeviceInfo(
                    devicePath = parts[0],
                    minX = parts[1].toInt(),
                    maxX = parts[2].toInt(),
                    minY = parts[3].toInt(),
                    maxY = parts[4].toInt()
                )
                _state.update {
                    it.copy(
                        detectedDevice = info,
                        status = if (listeningActive) ShizukuStatus.LISTENING else ShizukuStatus.READY,
                        lastError = null
                    )
                }
                info
            }
        }.onFailure { t ->
            _state.update { it.copy(status = ShizukuStatus.ERROR, lastError = t.message) }
        }.getOrNull()
    }

    private fun startStreamInternal(svc: ITouchEventService): Boolean {
        val device = _state.value.detectedDevice ?: detectDeviceInternal(svc) ?: return false
        return runCatching {
            svc.startListening(
                device.devicePath,
                device.minX,
                device.maxX,
                device.minY,
                device.maxY,
                tapCallback
            )
            listeningActive = true
            _state.update { it.copy(status = ShizukuStatus.LISTENING, lastError = null) }
            true
        }.onFailure { t ->
            listeningActive = false
            _state.update { it.copy(status = ShizukuStatus.ERROR, lastError = t.message) }
            false
        }.getOrDefault(false)
    }

    fun stopListening() {
        pendingStartAfterBind = false
        listeningActive = false
        runCatching { touchService?.stopListening() }
        refreshStatus()
    }

    fun release() {
        stopListening()
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
        }
        touchService = null
    }

    /**
     * Reads display rotation cleanly via DisplayManager per Android API 24-37+ guidelines.
     */
    private fun readCurrentDisplayRotation(): Int {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }
}
