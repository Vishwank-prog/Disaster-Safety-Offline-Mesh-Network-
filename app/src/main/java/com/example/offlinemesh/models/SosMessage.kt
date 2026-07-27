package com.example.offlinemesh.models

import org.json.JSONObject
import java.util.*

data class SosMessage(
    val id: String,
    val senderId: String,
    val lat: Double?,
    val lon: Double?,
    val timestamp: Long,
    val ttl: Int,
    val text: String
) {
    fun toJsonBytes(): ByteArray {
        val j = JSONObject()
        j.put("id", id)
        j.put("senderId", senderId)
        j.put("lat", lat)
        j.put("lon", lon)
        j.put("timestamp", timestamp)
        j.put("ttl", ttl)
        j.put("text", text)
        return j.toString().toByteArray(Charsets.UTF_8)
    }

    companion object {
        fun fromJsonBytes(bytes: ByteArray): SosMessage? {
            return try {
                val j = JSONObject(String(bytes, Charsets.UTF_8))
                SosMessage(
                    id = j.getString("id"),
                    senderId = j.optString("senderId", "unknown"),
                    lat = if (j.has("lat") && !j.isNull("lat")) j.getDouble("lat") else null,
                    lon = if (j.has("lon") && !j.isNull("lon")) j.getDouble("lon") else null,
                    timestamp = j.optLong("timestamp", System.currentTimeMillis()),
                    ttl = j.optInt("ttl", 3),
                    text = j.optString("text", "")
                )
            } catch (e: Exception) {
                null
            }
        }

        fun createSos(lat: Double?, lon: Double?, text: String, ttl: Int = 4): SosMessage {
            return SosMessage(
                id = UUID.randomUUID().toString(),
                senderId = android.os.Build.MODEL + "-" + UUID.randomUUID().toString().take(4),
                lat = lat,
                lon = lon,
                timestamp = System.currentTimeMillis(),
                ttl = ttl,
                text = text
            )
        }
    }
}
