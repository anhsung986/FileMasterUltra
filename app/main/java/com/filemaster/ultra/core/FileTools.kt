package com.filemaster.ultra.core

import android.graphics.BitmapFactory
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import java.security.MessageDigest
import java.util.Locale

object FileTools {
    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble(); var index = -1
        do { value /= 1024.0; index++ } while (value >= 1024 && index < units.lastIndex)
        return String.format(Locale.getDefault(), "%.2f %s", value, units[index.coerceAtMost(units.lastIndex)])
    }
    fun iconFor(name: String): ImageVector = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg", "png", "webp", "gif" -> Icons.Default.Image
        "mp4", "mkv", "mov", "webm" -> Icons.Default.Movie
        "mp3", "wav", "ogg", "flac" -> Icons.Default.AudioFile
        "apk", "xapk", "apks" -> Icons.Default.Android
        "zip", "rar", "7z", "tar", "gz" -> Icons.Default.FolderZip
        "pdf" -> Icons.Default.PictureAsPdf
        "txt", "md", "json", "xml", "html", "css", "js", "kt", "java" -> Icons.Default.Code
        else -> Icons.Default.InsertDriveFile
    }
    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
