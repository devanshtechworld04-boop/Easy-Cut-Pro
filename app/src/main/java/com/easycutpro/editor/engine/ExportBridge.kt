package com.easycutpro.editor.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.effect.RgbFilter
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.easycutpro.editor.catalog.AssetKind
import com.easycutpro.editor.catalog.CatalogAsset
import java.io.File

object ExportBridge {

    fun exportToGallery(
        context: Context,
        sourceUri: Uri,
        asset: CatalogAsset?,
        intensity: Float,
        onComplete: (Boolean, String) -> Unit
    ) {
        val tempFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.mp4")
        val effects = mutableListOf<Effect>()
        if (asset != null && intensity > 0.02f) {
            when (asset.kind) {
                AssetKind.FILTER -> effects.add(
                    if (asset.category.contains("Black", true)) RgbFilter.createGrayscaleFilter()
                    else RgbFilter.createInvertedFilter()
                )
                else -> Unit
            }
        }

        val mediaItem = MediaItem.fromUri(sourceUri)
        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), effects))
            .build()

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, "EasyCutPro_${System.currentTimeMillis()}.mp4")
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Easy Cut Pro")
                    }
                    val outUri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    if (outUri != null) {
                        tempFile.inputStream().use { input ->
                            context.contentResolver.openOutputStream(outUri)?.use { output -> input.copyTo(output) }
                        }
                        tempFile.delete()
                        onComplete(true, "Saved to Gallery/Movies/Easy Cut Pro")
                    } else {
                        tempFile.delete()
                        onComplete(false, "Failed to create gallery entry")
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    tempFile.delete()
                    onComplete(false, "Export error: ${exportException.errorCodeName}")
                }
            })
            .build()

        transformer.start(editedItem, tempFile.absolutePath)
    }
}
