package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SnapshotHelper {

    suspend fun saveAndShareSnapshot(
        context: Context,
        bitmap: Bitmap,
        chooserTitle: String,
        shareMessage: String,
    ): Boolean {
        val file = withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "snapshots")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, "preobrazhensky_bridge_3d.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                outFile
            } catch (_: Throwable) {
                null
            }
        } ?: return false

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareMessage)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return true
    }
}
