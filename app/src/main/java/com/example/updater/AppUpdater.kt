package com.example.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.PreferenceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

enum class UpdateChannel(val tag: String, val displayName: String) {
    PRODUCTION("latest", "Kararlı Sürüm"),
    TEST("test", "Test Sürümü")
}

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val isMandatory: Boolean = false,
    val minSupportedVersionCode: Int = 0,
    val isTestChannel: Boolean = false
)

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(
        val versionName: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressFraction: Float?
    ) : UpdateDownloadState()

    data class ReadyToInstall(
        val versionName: String,
        val filePath: String,
        val totalBytes: Long
    ) : UpdateDownloadState()

    data class Failed(
        val versionName: String,
        val message: String
    ) : UpdateDownloadState()
}

class AppUpdater(context: Context) {

    private val appContext: Context = context.applicationContext

    companion object {
        // GitHub Actions tarafından her zaman en son resmi sürüme işaret eden kalıcı APK indirme adresi
        const val LATEST_APK_DOWNLOAD_URL = "https://github.com/CHNZL/ButceTakip/releases/download/latest/ButceTakip.apk"
        const val LATEST_UPDATE_JSON_URL = "https://github.com/CHNZL/ButceTakip/releases/download/latest/version.json"

        // Sadece Test Kanalı açık cihazlar için ön izleme sürümü adresi
        const val TEST_APK_DOWNLOAD_URL = "https://github.com/CHNZL/ButceTakip/releases/download/test/ButceTakip.apk"
        const val TEST_UPDATE_JSON_URL = "https://github.com/CHNZL/ButceTakip/releases/download/test/version.json"

        // Geriye dönük uyumluluk
        const val UPDATE_JSON_URL = LATEST_UPDATE_JSON_URL

        private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
        val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

        @Volatile
        private var activeDownloadJob: Job? = null

        @Volatile
        private var pendingInstallAfterPermission: Boolean = false

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()
        }

        fun cancelActiveDownload() {
            activeDownloadJob?.cancel()
            activeDownloadJob = null
            _downloadState.value = UpdateDownloadState.Idle
        }

        fun shareLatestAppLink(context: Context) {
            val shareText = buildString {
                append("Bütçe Takip uygulamasının en güncel sürümünü aşağıdaki bağlantıdan indirebilirsiniz:\n\n")
                append(LATEST_APK_DOWNLOAD_URL)
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Bütçe Takip — En Güncel Sürüm")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            val chooserIntent = Intent.createChooser(sendIntent, "Uygulamayı Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(chooserIntent)
            } catch (e: Exception) {
                Log.e("AppUpdater", "Uygulama paylaşılırken hata", e)
            }
        }
    }

    fun isTestChannelEnabled(): Boolean {
        return PreferenceManager(appContext).useTestUpdateChannel
    }

    fun activeChannel(): UpdateChannel {
        return if (isTestChannelEnabled()) UpdateChannel.TEST else UpdateChannel.PRODUCTION
    }

    fun canInstallPackages(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            appContext.packageManager.canRequestPackageInstalls()
    }

    suspend fun checkForUpdate(overrideChannel: UpdateChannel? = null): UpdateInfo? = withContext(Dispatchers.IO) {
        val channel = overrideChannel ?: activeChannel()
        val manifestUrl = if (channel == UpdateChannel.TEST) {
            TEST_UPDATE_JSON_URL
        } else {
            LATEST_UPDATE_JSON_URL
        }

        var connection: HttpURLConnection? = null
        try {
            var url = URL("$manifestUrl?t=${System.currentTimeMillis()}")
            var redirectCount = 0

            while (true) {
                connection?.disconnect()
                val conn = url.openConnection() as HttpURLConnection
                connection = conn
                conn.requestMethod = "GET"
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                conn.useCaches = false
                conn.setRequestProperty("Cache-Control", "no-cache")
                conn.instanceFollowRedirects = false // Biz manuel yöneteceğiz

                val status = conn.responseCode
                if (status == HttpURLConnection.HTTP_MOVED_TEMP ||
                    status == HttpURLConnection.HTTP_MOVED_PERM ||
                    status == HttpURLConnection.HTTP_SEE_OTHER ||
                    status == 307 ||
                    status == 308
                ) {
                    val newUrl = conn.getHeaderField("Location") ?: break
                    url = URL(newUrl)
                    redirectCount++
                    if (redirectCount > 5) break
                } else {
                    break
                }
            }

            val finalConn = connection
            if (finalConn != null && finalConn.responseCode == HttpURLConnection.HTTP_OK) {
                val response = finalConn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)

                val remoteVersionCode = json.optInt("versionCode", -1)
                val remoteVersionName = json.optString("versionName", "")
                val downloadUrl = json.optString("downloadUrl", "")
                val releaseNotes = json.optString("releaseNotes", "")
                val minSupportedVersionCode = json.optInt("minSupportedVersionCode", 0)
                val jsonMandatory = json.optBoolean("isMandatory", false)
                val effectiveMandatory = if (minSupportedVersionCode > 0) {
                    BuildConfig.VERSION_CODE < minSupportedVersionCode
                } else {
                    jsonMandatory
                }

                if (remoteVersionCode > BuildConfig.VERSION_CODE && downloadUrl.isNotEmpty()) {
                    return@withContext UpdateInfo(
                        versionCode = remoteVersionCode,
                        versionName = remoteVersionName,
                        downloadUrl = downloadUrl,
                        releaseNotes = releaseNotes,
                        isMandatory = effectiveMandatory,
                        minSupportedVersionCode = minSupportedVersionCode,
                        isTestChannel = channel == UpdateChannel.TEST
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("AppUpdater", "Error checking for update (${channel.tag})", e)
        } finally {
            connection?.disconnect()
        }
        return@withContext null
    }

    fun downloadAndInstallUpdate(updateInfo: UpdateInfo) {
        val current = _downloadState.value
        if (current is UpdateDownloadState.Downloading && current.versionName == updateInfo.versionName) {
            return
        }
        if (current is UpdateDownloadState.ReadyToInstall && current.versionName == updateInfo.versionName) {
            val existingFile = File(current.filePath)
            if (existingFile.exists() && existingFile.length() > 0L) {
                launchInstallerOrRequestPermission(existingFile, openSettingsIfDenied = true)
                return
            }
        }

        activeDownloadJob?.cancel()
        activeDownloadJob = downloadScope.launch {
            val targetDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appContext.cacheDir
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            val tempFile = File(targetDir, "update_temp.apk")
            val apkFile = File(targetDir, "update.apk")

            try {
                if (tempFile.exists()) tempFile.delete()
                _downloadState.value = UpdateDownloadState.Downloading(
                    versionName = updateInfo.versionName,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    progressFraction = null
                )

                val request = Request.Builder()
                    .url(updateInfo.downloadUrl)
                    .header("Cache-Control", "no-cache")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        _downloadState.value = UpdateDownloadState.Failed(
                            versionName = updateInfo.versionName,
                            message = "Sunucu hatası (HTTP ${response.code})"
                        )
                        return@launch
                    }

                    val body = response.body
                    if (body == null) {
                        _downloadState.value = UpdateDownloadState.Failed(
                            versionName = updateInfo.versionName,
                            message = "İndirme verisi alınamadı."
                        )
                        return@launch
                    }

                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L
                    var lastEmitTime = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitTime >= 100L) {
                                    lastEmitTime = now
                                    val fraction = if (totalBytes > 0L) {
                                        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        null
                                    }
                                    _downloadState.value = UpdateDownloadState.Downloading(
                                        versionName = updateInfo.versionName,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                        progressFraction = fraction
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (downloadedBytes <= 0L || (totalBytes > 0L && downloadedBytes < totalBytes)) {
                        tempFile.delete()
                        _downloadState.value = UpdateDownloadState.Failed(
                            versionName = updateInfo.versionName,
                            message = "Dosya eksik indirildi, lütfen tekrar deneyin."
                        )
                        return@launch
                    }

                    if (apkFile.exists()) {
                        apkFile.delete()
                    }
                    if (!tempFile.renameTo(apkFile)) {
                        tempFile.copyTo(apkFile, overwrite = true)
                        tempFile.delete()
                    }

                    _downloadState.value = UpdateDownloadState.ReadyToInstall(
                        versionName = updateInfo.versionName,
                        filePath = apkFile.absolutePath,
                        totalBytes = downloadedBytes
                    )

                    withContext(Dispatchers.Main) {
                        launchInstallerOrRequestPermission(apkFile, openSettingsIfDenied = false)
                    }
                }
            } catch (ce: CancellationException) {
                if (tempFile.exists()) tempFile.delete()
                throw ce
            } catch (e: Exception) {
                if (tempFile.exists()) tempFile.delete()
                Log.e("AppUpdater", "Error downloading update APK", e)
                _downloadState.value = UpdateDownloadState.Failed(
                    versionName = updateInfo.versionName,
                    message = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "İnternet bağlantısı kesildi."
                )
            }
        }
    }

    fun installDownloadedUpdate(): Boolean {
        val ready = _downloadState.value as? UpdateDownloadState.ReadyToInstall ?: return false
        val file = File(ready.filePath)
        if (!file.exists() || file.length() == 0L) {
            _downloadState.value = UpdateDownloadState.Failed(
                versionName = ready.versionName,
                message = "İndirilen kurulum dosyası bulunamadı."
            )
            return false
        }
        return launchInstallerOrRequestPermission(file, openSettingsIfDenied = true)
    }

    fun resumePendingInstallIfPermitted() {
        if (pendingInstallAfterPermission && canInstallPackages()) {
            pendingInstallAfterPermission = false
            installDownloadedUpdate()
        }
    }

    private fun launchInstallerOrRequestPermission(file: File, openSettingsIfDenied: Boolean): Boolean {
        if (!canInstallPackages()) {
            pendingInstallAfterPermission = true
            if (openSettingsIfDenied && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    appContext.startActivity(settingsIntent)
                } catch (e: Exception) {
                    Log.e("AppUpdater", "Error opening unknown app sources settings", e)
                }
            }
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.provider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e("AppUpdater", "Error installing APK", e)
            false
        }
    }
}
