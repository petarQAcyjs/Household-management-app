@file:Suppress("SpellCheckingInspection")

package com.petar.smrdici.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.petar.smrdici.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersionCode: Long,
    val latestVersionName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean
)

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data class Available(val info: AppUpdateInfo) : UpdateUiState()
    data class Downloading(val info: AppUpdateInfo, val progress: Float) : UpdateUiState()
    data class NeedsInstallPermission(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState()
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState()
    data class Error(val info: AppUpdateInfo, val message: String) : UpdateUiState()
}

sealed class ManualUpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : ManualUpdateCheckResult()
    data object UpToDate : ManualUpdateCheckResult()
    data object Busy : ManualUpdateCheckResult()
    data class Error(val message: String) : ManualUpdateCheckResult()
}

class AppUpdateManager private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val firestore = FirebaseFirestore.getInstance()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private var hasCheckedThisSession = false
    private var downloadJob: Job? = null

    fun checkForUpdate(force: Boolean = false) {
        if (!force && hasCheckedThisSession) return
        val currentState = _updateState.value
        if (currentState is UpdateUiState.Downloading || currentState is UpdateUiState.NeedsInstallPermission) {
            return
        }

        hasCheckedThisSession = true
        scope.launch {
            try {
                val snapshot = firestore.collection(COLLECTION_CONFIG)
                    .document(DOCUMENT_ANDROID)
                    .get()
                    .await()

                if (!snapshot.exists()) return@launch

                val latestVersionCode = snapshot.getLong("latestVersionCode") ?: return@launch
                val latestVersionName = snapshot.getString("latestVersionName")?.takeIf { it.isNotBlank() }
                    ?: latestVersionCode.toString()
                val apkUrl = snapshot.getString("apkUrl")?.trim().orEmpty()
                val releaseNotes = snapshot.getString("releaseNotes")?.trim().orEmpty()
                val forceUpdate = snapshot.getBoolean("forceUpdate") ?: false

                if (!apkUrl.startsWith("https://")) {
                    Log.w(TAG, "Ignoring non-HTTPS update URL: $apkUrl")
                    return@launch
                }

                val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
                if (latestVersionCode > currentVersionCode) {
                    val info = AppUpdateInfo(
                        latestVersionCode = latestVersionCode,
                        latestVersionName = latestVersionName,
                        apkUrl = apkUrl,
                        releaseNotes = releaseNotes,
                        forceUpdate = forceUpdate
                    )
                    _updateState.value = UpdateUiState.Available(info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check skipped or failed: ${e.message}")
            }
        }
    }

    suspend fun checkForUpdateManually(): ManualUpdateCheckResult {
        val currentState = _updateState.value
        if (currentState is UpdateUiState.Downloading || currentState is UpdateUiState.NeedsInstallPermission) {
            return ManualUpdateCheckResult.Busy
        }
        if (currentState is UpdateUiState.ReadyToInstall) {
            return ManualUpdateCheckResult.UpdateAvailable(currentState.info)
        }

        hasCheckedThisSession = true
        return try {
            val snapshot = firestore.collection(COLLECTION_CONFIG)
                .document(DOCUMENT_ANDROID)
                .get(Source.SERVER)
                .await()

            if (!snapshot.exists()) {
                return ManualUpdateCheckResult.UpToDate
            }

            val latestVersionCode = snapshot.getLong("latestVersionCode")
                ?: return ManualUpdateCheckResult.UpToDate
            val latestVersionName = snapshot.getString("latestVersionName")?.takeIf { it.isNotBlank() }
                ?: latestVersionCode.toString()
            val apkUrl = snapshot.getString("apkUrl")?.trim().orEmpty()
            val releaseNotes = snapshot.getString("releaseNotes")?.trim().orEmpty()
            val forceUpdate = snapshot.getBoolean("forceUpdate") ?: false

            if (!apkUrl.startsWith("https://")) {
                Log.w(TAG, "Ignoring non-HTTPS update URL: $apkUrl")
                return ManualUpdateCheckResult.Error("Неисправан линк за преузимање ажурирања.")
            }

            val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
            if (latestVersionCode > currentVersionCode) {
                val info = AppUpdateInfo(
                    latestVersionCode = latestVersionCode,
                    latestVersionName = latestVersionName,
                    apkUrl = apkUrl,
                    releaseNotes = releaseNotes,
                    forceUpdate = forceUpdate
                )
                _updateState.value = UpdateUiState.Available(info)
                ManualUpdateCheckResult.UpdateAvailable(info)
            } else {
                ManualUpdateCheckResult.UpToDate
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Manual update check failed: ${e.message}")
            ManualUpdateCheckResult.Error(e.message ?: "Провера ажурирања није успела.")
        }
    }

    fun startDownload(info: AppUpdateInfo) {
        if (downloadJob?.isActive == true) return

        downloadJob = scope.launch {
            try {
                _updateState.value = UpdateUiState.Downloading(info, 0f)

                val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply {
                    if (!exists()) mkdirs()
                    listFiles()?.forEach { it.delete() }
                }

                val tempFile = File(updatesDir, "$APK_FILE_NAME.tmp")
                val targetFile = File(updatesDir, APK_FILE_NAME)

                downloadWithRedirects(info.apkUrl, tempFile) { progress ->
                    _updateState.value = UpdateUiState.Downloading(info, progress)
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                if (canRequestPackageInstalls()) {
                    _updateState.value = UpdateUiState.ReadyToInstall(info, targetFile)
                } else {
                    _updateState.value = UpdateUiState.NeedsInstallPermission(info, targetFile)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to download APK update", e)
                _updateState.value = UpdateUiState.Error(
                    info = info,
                    message = e.message ?: "Greška pri preuzimanju ažuriranja."
                )
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext.packageManager.canRequestPackageInstalls()
    }

    fun createInstallPermissionIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${appContext.packageName}".toUri()
            )
        } else {
            null
        }
    }

    fun onInstallPermissionReturned() {
        val state = _updateState.value
        if (state is UpdateUiState.NeedsInstallPermission && canRequestPackageInstalls()) {
            _updateState.value = UpdateUiState.ReadyToInstall(state.info, state.apkFile)
        }
    }

    fun createInstallIntent(apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun dismissUpdate() {
        val isForced = when (val state = _updateState.value) {
            is UpdateUiState.Available -> state.info.forceUpdate
            is UpdateUiState.Downloading -> state.info.forceUpdate
            is UpdateUiState.NeedsInstallPermission -> state.info.forceUpdate
            is UpdateUiState.ReadyToInstall -> state.info.forceUpdate
            is UpdateUiState.Error -> state.info.forceUpdate
            UpdateUiState.Idle -> false
        }
        if (!isForced) {
            downloadJob?.cancel()
            _updateState.value = UpdateUiState.Idle
        }
    }

    private fun downloadWithRedirects(
        urlString: String,
        destination: File,
        onProgress: (Float) -> Unit
    ) {
        var currentUrl = urlString
        var connection: HttpURLConnection? = null

        try {
            var redirects = 0
            while (redirects <= MAX_REDIRECTS) {
                redirects++
                if (!currentUrl.startsWith("https://")) {
                    throw SecurityException("Dozvoljeno je preuzimanje samo preko HTTPS veze.")
                }

                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Smrdici-Android/${BuildConfig.VERSION_NAME}")
                }
                connection = conn

                val code = conn.responseCode
                if (code in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Preusmerenje bez Location zaglavlja.")
                    conn.disconnect()
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }

                if (code !in 200..299) {
                    throw IllegalStateException("Server je vratio HTTP $code")
                }

                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L
                var lastReportedPercent = -1

                conn.inputStream.use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                val percent = ((downloadedBytes * 100L) / totalBytes).toInt()
                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                }
                            } else if (lastReportedPercent == -1) {
                                lastReportedPercent = 0
                                onProgress(-1f)
                            }
                        }
                        output.flush()
                    }
                }
                return
            }
            throw IllegalStateException("Previše preusmeravanja prilikom preuzimanja.")
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val TAG = "AppUpdateManager"
        private const val COLLECTION_CONFIG = "appConfig"
        private const val DOCUMENT_ANDROID = "android"
        private const val UPDATES_DIR = "updates"
        private const val APK_FILE_NAME = "smrdici-update.apk"
        private const val MAX_REDIRECTS = 5
        const val FCM_UPDATE_TOPIC = "app_updates"

        @Volatile
        private var instance: AppUpdateManager? = null

        fun getInstance(context: Context): AppUpdateManager {
            return instance ?: synchronized(this) {
                instance ?: AppUpdateManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
