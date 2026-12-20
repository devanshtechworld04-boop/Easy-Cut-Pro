package com.easycutpro.editor.catalog

import android.content.Context
import com.easycutpro.editor.engine.AccessTier
import org.json.JSONObject

enum class AssetKind { EFFECT, TRANSITION, FILTER, TEMPLATE }

data class CatalogAsset(
    val id: String,
    val name: String,
    val category: String,
    val kind: AssetKind,
    val access: AccessTier,
    val shaderMode: Int,
    val defaultIntensity: Float,
    val defaultDurationMs: Long
)

class CatalogRepository(private val context: Context) {
    private fun loadJson(path: String, kind: AssetKind): List<CatalogAsset> {
        val text = context.assets.open(path).bufferedReader().use { it.readText() }
        val arr = JSONObject(text).getJSONArray("assets")
        return List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            CatalogAsset(
                id = o.getString("id"),
                name = o.getString("name"),
                category = o.getString("category"),
                kind = kind,
                access = if (o.getString("access") == "FREE") AccessTier.FREE else AccessTier.PRO,
                shaderMode = o.getInt("shaderMode"),
                defaultIntensity = o.getDouble("defaultIntensity").toFloat(),
                defaultDurationMs = o.getLong("defaultDurationMs")
            )
        }
    }

    fun loadAll(): List<CatalogAsset> =
        loadJson("catalog/effects_catalog.json", AssetKind.EFFECT) +
        loadJson("catalog/transitions_catalog.json", AssetKind.TRANSITION) +
        loadJson("catalog/filters_catalog.json", AssetKind.FILTER) +
        loadJson("catalog/templates_catalog.json", AssetKind.TEMPLATE)
}
