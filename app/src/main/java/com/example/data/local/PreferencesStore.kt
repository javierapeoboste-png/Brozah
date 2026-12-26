package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.azahDataStore by preferencesDataStore(name = "azah_admin_prefs")

data class PendingOfflineSale(
    val localId: String,
    val branchId: String,
    val branchNombre: String,
    val vendedorNombre: String,
    val clienteId: String,
    val clienteNombre: String,
    val itemsResumen: String,
    val itemsCount: Int,
    val subtotalNeto: Long,
    val ivaMonto: Long,
    val ivaPct: Int,
    val descuentoTotal: Long,
    val totalClp: Long,
    val medioPago: String,
    val productDeductions: List<Pair<String, Int>>
)

class PreferencesStore(private val context: Context) {

    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val selectedBranchIdKey = stringPreferencesKey("selected_branch_id")
    private val pendingSalesKey = stringPreferencesKey("pending_offline_sales")

    val darkModeFlow: Flow<Boolean?> = context.azahDataStore.data.map { prefs ->
        prefs[darkModeKey]
    }

    val selectedBranchIdFlow: Flow<String> = context.azahDataStore.data.map { prefs ->
        prefs[selectedBranchIdKey] ?: ""
    }

    val pendingSalesFlow: Flow<List<PendingOfflineSale>> = context.azahDataStore.data.map { prefs ->
        parsePendingSales(prefs[pendingSalesKey] ?: "[]")
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.azahDataStore.edit { it[darkModeKey] = enabled }
    }

    suspend fun setSelectedBranchId(branchId: String) {
        context.azahDataStore.edit { it[selectedBranchIdKey] = branchId }
    }

    suspend fun enqueueOfflineSale(sale: PendingOfflineSale) {
        context.azahDataStore.edit { prefs ->
            val current = parsePendingSales(prefs[pendingSalesKey] ?: "[]").toMutableList()
            current.add(sale)
            prefs[pendingSalesKey] = serializePendingSales(current)
        }
    }

    suspend fun removeOfflineSale(localId: String) {
        context.azahDataStore.edit { prefs ->
            val current = parsePendingSales(prefs[pendingSalesKey] ?: "[]")
                .filterNot { it.localId == localId }
            prefs[pendingSalesKey] = serializePendingSales(current)
        }
    }

    private fun serializePendingSales(list: List<PendingOfflineSale>): String {
        val arr = JSONArray()
        list.forEach { s ->
            val obj = JSONObject().apply {
                put("localId", s.localId)
                put("branchId", s.branchId)
                put("branchNombre", s.branchNombre)
                put("vendedorNombre", s.vendedorNombre)
                put("clienteId", s.clienteId)
                put("clienteNombre", s.clienteNombre)
                put("itemsResumen", s.itemsResumen)
                put("itemsCount", s.itemsCount)
                put("subtotalNeto", s.subtotalNeto)
                put("ivaMonto", s.ivaMonto)
                put("ivaPct", s.ivaPct)
                put("descuentoTotal", s.descuentoTotal)
                put("totalClp", s.totalClp)
                put("medioPago", s.medioPago)
                val dedArr = JSONArray()
                s.productDeductions.forEach { (pid, qty) ->
                    dedArr.put(JSONObject().apply {
                        put("pid", pid)
                        put("qty", qty)
                    })
                }
                put("deductions", dedArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parsePendingSales(json: String): List<PendingOfflineSale> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val dedArr = obj.optJSONArray("deductions") ?: JSONArray()
                val deductions = (0 until dedArr.length()).map { j ->
                    val d = dedArr.getJSONObject(j)
                    d.getString("pid") to d.getInt("qty")
                }
                PendingOfflineSale(
                    localId = obj.getString("localId"),
                    branchId = obj.optString("branchId", ""),
                    branchNombre = obj.getString("branchNombre"),
                    vendedorNombre = obj.getString("vendedorNombre"),
                    clienteId = obj.optString("clienteId", ""),
                    clienteNombre = obj.getString("clienteNombre"),
                    itemsResumen = obj.getString("itemsResumen"),
                    itemsCount = obj.getInt("itemsCount"),
                    subtotalNeto = obj.getLong("subtotalNeto"),
                    ivaMonto = obj.getLong("ivaMonto"),
                    ivaPct = obj.getInt("ivaPct"),
                    descuentoTotal = obj.getLong("descuentoTotal"),
                    totalClp = obj.getLong("totalClp"),
                    medioPago = obj.getString("medioPago"),
                    productDeductions = deductions
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
