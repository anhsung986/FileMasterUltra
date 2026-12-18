package com.filemaster.ultra.core

import android.content.Context
import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.TimeUnit

/** Local-only helper suggestions; no remote AI API or file upload is performed. */
object LocalFileAssistant {
    fun suggestFolder(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp", "heic" -> "Hình ảnh"
        "mp4", "mkv", "mov", "avi" -> "Video"
        "mp3", "wav", "flac", "ogg" -> "Âm thanh"
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx" -> "Tài liệu"
        "apk", "xapk", "apks" -> "Ứng dụng"
        "zip", "rar", "7z", "tar", "gz" -> "Tệp nén"
        "kt", "java", "js", "ts", "py", "html", "css", "json", "xml" -> "Mã nguồn"
        else -> "Khác"
    }
}

/** Explicitly started LAN server. Serves only the selected shared directory. */
class LocalShareServer(private val directory: DocumentFile, private val resolver: ContentResolver, port: Int = 8080, private val accessCode: String) : NanoHTTPD(port) {
    override fun serve(session: IHTTPSession): Response {
        if (session.parameters["key"]?.firstOrNull() != accessCode) return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "Access denied")
        val requested = session.uri.removePrefix("/").substringBefore("?")
        val file = if (requested.isBlank()) null else directory.findFile(requested)
        if (file == null || !file.isFile) {
            val listing = directory.listFiles().joinToString("\n") { "${if (it.isDirectory) "DIR" else "FILE"}\t${it.name}" }
            return newFixedLengthResponse(Response.Status.OK, "text/plain; charset=utf-8", listing)
        }
        val input = resolver.openInputStream(file.uri) ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File unavailable")
        return newChunkedResponse(Response.Status.OK, file.type ?: "application/octet-stream", input)
    }
}


/** Safe terminal: only read-only, app-sandbox operations are accepted. Never invokes a shell. */
object SafeTerminal {
    fun execute(command: String, files: List<DocumentFile>): String {
        val parts = command.trim().split(Regex("\\s+"), limit = 2)
        return when (parts.firstOrNull()?.lowercase()) {
            "help" -> "Lệnh: help, ls, find <tên>, count, pwd"
            "pwd" -> "SAF://thư-mục-được-cấp-quyền"
            "ls" -> files.joinToString("\n") { (if (it.isDirectory) "[DIR] " else "[FILE] ") + it.name }
            "count" -> "${files.size} mục"
            "find" -> { val q = parts.getOrNull(1).orEmpty(); files.filter { it.name.orEmpty().contains(q, true) }.joinToString("\n") { it.name.orEmpty() } }
            else -> "Lệnh bị chặn. Terminal không chạy shell/root tùy ý để bảo vệ dữ liệu. Gõ help."
        }
    }
}

object GitHubClient {
    private val client = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
    fun listRepos(token: String): Result<String> = runCatching {
        require(token.startsWith("ghp_") || token.startsWith("github_pat_")) { "Token GitHub không hợp lệ" }
        val request = Request.Builder().url("https://api.github.com/user/repos?per_page=100&sort=updated").header("Authorization", "Bearer $token").header("Accept", "application/vnd.github+json").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub trả về HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }
}

interface FileMasterPlugin { val id: String; val title: String; fun onEnable(context: Context); fun onDisable() }
object PluginRegistry {
    private val plugins = linkedMapOf<String, FileMasterPlugin>()
    fun register(plugin: FileMasterPlugin) { require(plugin.id.matches(Regex("[a-zA-Z0-9_.-]{2,64}"))); plugins[plugin.id] = plugin }
    fun all(): List<FileMasterPlugin> = plugins.values.toList()
    fun remove(id: String) { plugins.remove(id)?.onDisable() }
}
