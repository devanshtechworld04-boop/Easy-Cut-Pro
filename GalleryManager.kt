package com.easycutpro.editor.engine

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class ExportedVideo(val id: Long, val name: String, val uri: Uri)

object GalleryManager {
    fun listEasyCutVideos(context: Context): List<ExportedVideo> {
        val result = mutableListOf<ExportedVideo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH
        )
        val selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("%Easy Cut Pro%")
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol)
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                result.add(ExportedVideo(id, name, uri))
            }
        }
        return result
    }

    fun deleteVideo(context: Context, video: ExportedVideo): Boolean {
        return try {
            context.contentResolver.delete(video.uri, null, null) > 0
        } catch (_: SecurityException) {
            false
        }
    }
}
