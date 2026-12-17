package com.cardly.vault

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class CardItem(
    val id: String = UUID.randomUUID().toString(),
    val organization: String,
    val title: String,
    val category: String,
    val color: String,
    val imagePath: String = "",
    val showOverlay: Boolean = true,
    val glassSheen: Boolean = true,
    val networkOverride: String = "Auto",
    val fields: Map<String, String> = emptyMap(),
)

class CardlyStorage(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = EncryptedSharedPreferences.create(
        appContext,
        "cardly_vault",
        MasterKey.Builder(appContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun cards(): List<CardItem> {
        val saved = preferences.getString("cards", "[]") ?: "[]"
        val array = JSONArray(saved)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val fieldsJson = item.optJSONObject("fields") ?: JSONObject()
            val fields = fieldsJson.keys().asSequence().associateWith { fieldsJson.optString(it) }
            CardItem(
                id = item.getString("id"),
                organization = item.getString("organization"),
                title = item.getString("title"),
                category = item.getString("category"),
                color = item.getString("color"),
                imagePath = item.optString("imagePath"),
                showOverlay = item.optBoolean("showOverlay", true),
                glassSheen = item.optBoolean("glassSheen", true),
                networkOverride = item.optString("networkOverride", "Auto"),
                fields = fields,
            )
        }
    }

    fun saveCards(cards: List<CardItem>) {
        val array = JSONArray()
        cards.forEach { card ->
            val fields = JSONObject()
            card.fields.forEach { (key, value) -> fields.put(key, value) }
            array.put(
                JSONObject()
                    .put("id", card.id)
                    .put("organization", card.organization)
                    .put("title", card.title)
                    .put("category", card.category)
                    .put("color", card.color)
                    .put("imagePath", card.imagePath)
                    .put("showOverlay", card.showOverlay)
                    .put("glassSheen", card.glassSheen)
                    .put("networkOverride", card.networkOverride)
                    .put("fields", fields),
            )
        }
        preferences.edit().putString("cards", array.toString()).apply()
    }

    fun hasPin(): Boolean = preferences.contains("pin_hash")

    fun pinLength(): Int = preferences.getInt("pin_length", 4)

    fun savePin(pin: String) {
        val salt = ByteArray(32).also(SecureRandom()::nextBytes)
        preferences.edit()
            .putString("pin_salt", salt.joinToString("") { "%02x".format(it) })
            .putString("pin_hash", hashPin(pin, salt))
            .putInt("pin_length", pin.length)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saltHex = preferences.getString("pin_salt", null) ?: return false
        val expected = preferences.getString("pin_hash", null) ?: return false
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.US_ASCII),
            hashPin(pin, salt).toByteArray(Charsets.US_ASCII),
        )
    }

    fun saveCardImage(uri: Uri): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri).use { stream ->
            requireNotNull(stream) { "Unable to open selected image" }
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unable to decode selected image" }
        val sampleSize = generateSequence(1) { it * 2 }
            .takeWhile { maxOf(bounds.outWidth, bounds.outHeight) / it > 2400 }
            .lastOrNull() ?: 1
        val source = appContext.contentResolver.openInputStream(uri).use { stream ->
            requireNotNull(stream) { "Unable to reopen selected image" }
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        } ?: error("Unable to decode selected image")

        val targetRatio = 1.586f
        val sourceRatio = source.width.toFloat() / source.height
        val cropWidth: Int
        val cropHeight: Int
        if (sourceRatio > targetRatio) {
            cropHeight = source.height
            cropWidth = (source.height * targetRatio).toInt()
        } else {
            cropWidth = source.width
            cropHeight = (source.width / targetRatio).toInt()
        }
        val croppedSource = Bitmap.createBitmap(
            source,
            (source.width - cropWidth) / 2,
            (source.height - cropHeight) / 2,
            cropWidth,
            cropHeight,
        )
        if (croppedSource !== source) source.recycle()
        val cropped = Bitmap.createScaledBitmap(croppedSource, 1586, 1000, true)
        if (cropped !== croppedSource) croppedSource.recycle()

        val imageFile = File(appContext.filesDir, "card-${UUID.randomUUID()}.jpg")
        imageFile.outputStream().use { output ->
            check(cropped.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                "Unable to save selected image"
            }
        }
        cropped.recycle()
        return imageFile.absolutePath
    }

    fun deleteCardImage(path: String) {
        if (path.isNotBlank()) {
            val file = File(path).canonicalFile
            if (file.parentFile == appContext.filesDir.canonicalFile) file.delete()
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(pin.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
