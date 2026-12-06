package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyMenuItem
import com.example.data.DietaryTag
import com.example.ui.theme.BrassAmber
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class DishPhotoPreset(
    val key: String,
    val label: String,
    @DrawableRes val drawableRes: Int
) {
    THALI("THALI", "Ghar Thali", R.drawable.img_dish_thali_1796505935755),
    BIRYANI("BIRYANI", "Dum Biryani", R.drawable.img_dish_biryani_1796503316647),
    JAIN_BOWL("JAIN_BOWL", "Sattvik Bowl", R.drawable.img_dish_jain_bowl_1796505936309),
    MILLET_BOWL("MILLET_BOWL", "Millet Bowl", R.drawable.img_indian_millet_bowl_1796566390552),
    FEAST_PLATTER("FEAST_PLATTER", "Royal Feast", R.drawable.img_indian_feast_banner_1796530929661),
    STEEL_TIFFIN("STEEL_TIFFIN", "Steel Tiffin", R.drawable.img_indian_tiffin_banner_1796530932373);

    companion object {
        fun fromKey(key: String): DishPhotoPreset? =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
    }
}

object DishPhotoCodec {
    private const val MAX_DIMENSION_PX = 480
    private const val MAX_BASE64_CHARS = 240_000

    private val bitmapCache = LruCache<String, ImageBitmap>(24)

    fun encodeUriToBase64(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > MAX_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val sampled = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val maxSide = max(sampled.width, sampled.height)
        val scaled = if (maxSide > MAX_DIMENSION_PX) {
            val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
            val targetW = (sampled.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (sampled.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(sampled, targetW, targetH, true).also {
                if (it !== sampled) sampled.recycle()
            }
        } else {
            sampled
        }

        var quality = 78
        var encoded = ""
        while (quality >= 38) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val bytes = baos.toByteArray()
            val candidate = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (candidate.length <= MAX_BASE64_CHARS) {
                encoded = candidate
                break
            }
            quality -= 12
        }
        scaled.recycle()
        encoded.ifBlank { null }
    }.getOrNull()

    fun decodeBase64(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val cacheKey = "${base64.length}_${base64.hashCode()}"
        bitmapCache.get(cacheKey)?.let { return it }
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            bmp.asImageBitmap().also { bitmapCache.put(cacheKey, it) }
        }.getOrNull()
    }
}

@DrawableRes
fun resolveDishFallbackDrawable(dish: DailyMenuItem): Int {
    DishPhotoPreset.fromKey(dish.photoPreset)?.let { return it.drawableRes }
    return when {
        dish.category.contains("Thali", ignoreCase = true) ||
            dish.name.contains("Thali", ignoreCase = true) ||
            dish.name.contains("Roti", ignoreCase = true) ||
            dish.name.contains("Maach", ignoreCase = true) ->
            R.drawable.img_dish_thali_1796505935755
        dish.category.contains("Biryani", ignoreCase = true) ||
            dish.name.contains("Biryani", ignoreCase = true) ||
            dish.name.contains("Pondicherry", ignoreCase = true) ->
            R.drawable.img_dish_biryani_1796503316647
        dish.dietaryEnum == DietaryTag.JAIN ||
            dish.name.contains("Khichdi", ignoreCase = true) ||
            dish.name.contains("Paneer", ignoreCase = true) ||
            dish.name.contains("Ajwain", ignoreCase = true) ->
            R.drawable.img_dish_jain_bowl_1796505936309
        else ->
            R.drawable.img_indian_millet_bowl_1796566390552
    }
}

@Composable
fun FramedDishPhoto(
    dish: DailyMenuItem,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color = BrassAmber.copy(alpha = 0.55f),
    borderWidth: Dp = 1.5.dp,
    shadowElevation: Dp = 2.dp
) {
    FramedDishPhotoPreview(
        photoData = dish.photoData,
        photoPreset = dish.photoPreset,
        fallbackRes = resolveDishFallbackDrawable(dish),
        contentDescription = dish.name,
        modifier = modifier,
        shape = shape,
        borderColor = borderColor,
        borderWidth = borderWidth,
        shadowElevation = shadowElevation
    )
}

@Composable
fun FramedDishPhotoPreview(
    photoData: String,
    photoPreset: String,
    @DrawableRes fallbackRes: Int = R.drawable.img_dish_thali_1796505935755,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color = BrassAmber.copy(alpha = 0.55f),
    borderWidth: Dp = 1.5.dp,
    shadowElevation: Dp = 2.dp
) {
    val decodedBitmap = remember(photoData) {
        if (photoData.isNotBlank()) DishPhotoCodec.decodeBase64(photoData) else null
    }
    val presetDrawable = remember(photoPreset, fallbackRes) {
        DishPhotoPreset.fromKey(photoPreset)?.drawableRes ?: fallbackRes
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = shadowElevation
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = presetDrawable),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
