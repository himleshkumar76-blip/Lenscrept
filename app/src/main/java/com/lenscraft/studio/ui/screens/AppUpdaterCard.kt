package com.lenscraft.studio.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** In-app GitHub Release APK updater (uses standard HttpURLConnection — zero extra Gradle deps). */
@Composable
fun AppUpdaterCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("lenscraft_updater", Context.MODE_PRIVATE) }
    val currentVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    var repoSlug by remember { mutableStateOf(prefs.getString("repo_slug", "himleshkumar76-blip/Lenscrept") ?: "himleshkumar76-blip/Lenscrept") }
    var status by remember { mutableStateOf("Current version: v$currentVersion") }
    var busy by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioColors.BgCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔄 In-App Update (GitHub Releases)", color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = repoSlug,
                onValueChange = {
                    repoSlug = it.trim()
                    prefs.edit().putString("repo_slug", repoSlug).apply()
                },
                label = { Text("GitHub Repo (owner/repo)", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(status, color = StudioColors.CyanAccent, fontSize = 12.sp)
            Button(
                enabled = !busy && repoSlug.contains("/"),
                onClick = {
                    busy = true
                    status = "Checking latest release..."
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val conn = (URL("https://api.github.com/repos/$repoSlug/releases/latest").openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 8000
                                    readTimeout = 8000
                                    setRequestProperty("User-Agent", "LensCraftStudio")
                                }
                                val code = conn.responseCode
                                if (code != 200) throw IllegalStateException("GitHub API HTTP $code (check repo name or publish a Release)")
                                val text = conn.inputStream.bufferedReader().readText()
                                val obj = JSONObject(text)
                                val tag = obj.optString("tag_name", "").removePrefix("v")
                                val assets = obj.optJSONArray("assets")
                                var apkUrl = ""
                                if (assets != null) {
                                    for (i in 0 until assets.length()) {
                                        val u = assets.optJSONObject(i)?.optString("browser_download_url") ?: ""
                                        if (u.endsWith(".apk", ignoreCase = true)) {
                                            apkUrl = u
                                            break
                                        }
                                    }
                                }
                                Triple(tag, apkUrl, obj.optString("html_url", ""))
                            }
                        }
                        result.onSuccess { (tag, apkUrl, htmlUrl) ->
                            if (tag.isBlank() || tag == currentVersion) {
                                busy = false
                                status = "✅ आप नवीनतम वर्ज़न v$currentVersion पर हैं!"
                            } else if (apkUrl.isBlank()) {
                                busy = false
                                status = "नया वर्ज़न v$tag मिला, पर .apk asset नहीं मिला।"
                                if (htmlUrl.isNotBlank()) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl)))
                                }
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                                    busy = false
                                    status = "Install unknown apps अनुमति चालू करें और दोबारा दबाएं।"
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                                    return@launch
                                }
                                status = "Downloading v$tag APK..."
                                val dlFile = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val out = File(context.cacheDir, "lenscraft_update.apk")
                                        val c = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                                            instanceFollowRedirects = true
                                            connectTimeout = 12000
                                            readTimeout = 60000
                                        }
                                        c.inputStream.use { inp ->
                                            out.outputStream().use { inp.copyTo(it) }
                                        }
                                        out
                                    }.getOrNull()
                                }
                                busy = false
                                if (dlFile == null || !dlFile.exists()) {
                                    status = "❌ APK डाउनलोड नहीं हो सका।"
                                } else {
                                    status = "✅ Installing v$tag..."
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dlFile)
                                    val install = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/vnd.android.package-archive")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(install)
                                }
                            }
                        }.onFailure { err ->
                            busy = false
                            status = "Error: ${err.message}"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF041318)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (busy) "Checking..." else "Check & Update APK", fontWeight = FontWeight.Bold)
            }
        }
    }
}
