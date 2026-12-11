package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.DeleteOutline

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun localProfileName(): String {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("local-profile", 0) }
    var name by remember { mutableStateOf(prefs.getString("name", "").orEmpty()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            name = prefs.getString("name", "").orEmpty()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return name
}

@Composable
internal fun localProfilePhoto(): String? {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("local-profile", 0) }
    var filename by remember { mutableStateOf(prefs.getString("photo", null)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "photo" || key == null) filename = prefs.getString("photo", null)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return filename?.takeIf { it.startsWith("profile-") && !it.contains('/') && !it.contains('\\') }
        ?.let { File(context.filesDir, it).absolutePath }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalProfileSection() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("local-profile", 0) }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(prefs.getString("name", "").orEmpty()) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var profileRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            name = prefs.getString("name", "").orEmpty()
            profileRevision++
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteFailed by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var removePhoto by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(profileRevision) {
        photo = withContext(Dispatchers.IO) {
            prefs.getString("photo", null)?.let { filename ->
                runCatching { BitmapFactory.decodeFile(File(context.filesDir, filename).path) }.getOrNull()
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            error = null
            image = withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    require(bounds.outWidth > 0 && bounds.outHeight > 0)
                    val options = BitmapFactory.Options().apply {
                        while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize.coerceAtLeast(1) > 1536) {
                            inSampleSize = inSampleSize.coerceAtLeast(1) * 2
                        }
                    }
                    requireNotNull(context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    })
                }.getOrNull()
            }
            if (image == null) error = tr("ui_86303bd0f710")
            else removePhoto = false
            zoom = 1f
            pan = Offset.Zero
            busy = false
        }
    }
    ProfileOptionRow(
        headlineContent = { Text(name.ifBlank { tr("ui_c4975897e448") }) },
        supportingContent = { Text(tr("ui_ce3c3fc19e0b")) },
        leadingContent = {
            val bitmap = photo
            if (bitmap != null) Image(bitmap.asImageBitmap(), null,
                Modifier.size(34.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            else Icon(WiIcons.Profile, null)
        },
        trailingContent = { WiActionIcon(WiIcons.Edit, if (name.isBlank()) tr("ui_76fbbbcd298e") else tr("ui_f22314af2726"), {
            draft = name
            image = photo
            removePhoto = false
            zoom = 1f
            pan = Offset.Zero
            error = null
            editing = true
        }) },
    )
    if (name.isNotBlank()) {
        ProfileOptionRow(headlineContent = { Text(tr("ui_d61f17a6fbff")) },
            leadingContent = { Icon(WiIcons.Trash, null) },
            modifier = Modifier.clickable(enabled = !busy) { deleteFailed = false; deleting = true })
    }
    if (deleting) ActionConfirmationSheet(tr("ui_531b28d9d88a"),
        if (deleteFailed) tr("ui_86a53cdf02de") else tr("ui_fd00bf3fb970"),
        dismiss = { if (!busy) deleting = false }, enabled = !busy,
        confirm = {
                busy = true
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        val old = prefs.getString("photo", null)
                        val cleared = prefs.edit().remove("name").remove("photo").commit()
                        if (cleared && old != null && File(old).name == old && old.startsWith("profile-")) {
                            File(context.filesDir, old).delete()
                        }
                        cleared
                    }
                    busy = false
                    deleteFailed = !deleted
                    deleting = !deleted
                }
        })
    if (editing) ModalBottomSheet(onDismissRequest = { if (!busy) editing = false }) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(if (name.isBlank()) tr("ui_0efbde1da005") else tr("ui_e8c33abad269"), style = MaterialTheme.typography.titleLarge)
            Text(tr("ui_b42274960c4b"), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(draft, { draft = it.take(50) }, label = { Text(tr("ui_d2abd1ed8be7")) },
                    singleLine = true, enabled = !busy)
                val bitmap = image
                if (bitmap != null && !removePhoto) {
                    BoxWithConstraints(
                        Modifier.sizeIn(maxWidth = 320.dp, maxHeight = 320.dp).fillMaxWidth().aspectRatio(1f).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        val edge = constraints.maxWidth.toFloat()
                        Image(
                            bitmap.asImageBitmap(), tr("ui_77f6bf38fd45"),
                            Modifier.fillMaxSize().graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = pan.x * edge
                                translationY = pan.y * edge
                            }.pointerInput(bitmap, busy) {
                                detectTransformGestures { _, delta, factor, _ ->
                                    if (!busy) {
                                        zoom = (zoom * factor).coerceIn(1f, 4f)
                                        val xLimit = (bitmap.width * edge / minOf(bitmap.width, bitmap.height) * zoom - edge) / 2 / edge
                                        val yLimit = (bitmap.height * edge / minOf(bitmap.width, bitmap.height) * zoom - edge) / 2 / edge
                                        pan = Offset(
                                            (pan.x + delta.x / edge).coerceIn(-xLimit, xLimit),
                                            (pan.y + delta.y / edge).coerceIn(-yLimit, yLimit),
                                        )
                                    }
                                }
                            },
                            contentScale = ContentScale.Crop,
                        )
                        Text(tr("ui_6603a0f24f52"),
                            Modifier.align(Alignment.BottomCenter).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)).padding(8.dp),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row {
                    TextButton({ picker.launch("image/*") }, enabled = !busy) { Text(tr("ui_54a85e337ffd")) }
                    if (bitmap != null && !removePhoto) TextButton({ removePhoto = true }, enabled = !busy) { Text(tr("ui_d38bc7b3ddd2")) }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), color = MaterialTheme.colorScheme.error) }
                Text(tr("ui_5fe59210eb18"),
                    style = MaterialTheme.typography.bodySmall)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton({ editing = false }, enabled = !busy) { Text(tr("ui_14d2482077ea")) }
            Button({
                busy = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val bitmap = image?.takeUnless { removePhoto }
                            val cropped = bitmap?.let {
                                val crop = profileCrop(it.width, it.height, zoom, pan.x, pan.y)
                                Bitmap.createScaledBitmap(Bitmap.createBitmap(it, crop.left, crop.top,
                                    crop.size, crop.size), 384, 384, true)
                            }
                            val old = prefs.getString("photo", null)
                            val file = cropped?.let { File(context.filesDir, "profile-${UUID.randomUUID()}.jpg") }
                            try {
                                if (file != null) file.outputStream().use {
                                    check(requireNotNull(cropped).compress(Bitmap.CompressFormat.JPEG, 88, it))
                                }
                                check(prefs.edit().putString("name", draft.trim()).putString("photo", file?.name).commit())
                            } catch (failure: Exception) {
                                file?.delete()
                                throw failure
                            }
                            old?.takeIf { it.startsWith("profile-") && !it.contains('/') && !it.contains('\\') }
                                ?.let { File(context.filesDir, it).delete() }
                            cropped
                        }
                    }
                    result.onSuccess {
                        name = draft.trim()
                        photo = it
                        image = null
                        editing = false
                    }.onFailure { error = tr("ui_1a47704ede7e") }
                    busy = false
                }
            }, enabled = draft.isNotBlank() && !busy) { Text(tr("ui_b809440772a6")) }

            }
        }
    }

}

internal data class ProfileCrop(val left: Int, val top: Int, val size: Int)

internal fun profileCrop(width: Int, height: Int, zoom: Float, x: Float, y: Float): ProfileCrop {
    require(width > 0 && height > 0 && zoom.isFinite() && x.isFinite() && y.isFinite())
    val side = (minOf(width, height) / zoom.coerceIn(1f, 4f)).roundToInt().coerceAtLeast(1)
    val left = (width / 2f - side / 2f - x * side).roundToInt().coerceIn(0, width - side)
    val top = (height / 2f - side / 2f - y * side).roundToInt().coerceIn(0, height - side)
    return ProfileCrop(left, top, side)
}
