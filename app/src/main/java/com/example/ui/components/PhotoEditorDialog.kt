package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.repository.LocalPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Seller Photo Editor (Section 5.4):
 * Allows selecting a photo, cropping/reframing with zoom & drag, resetting crop,
 * previewing the result, and saving to app storage.
 */
@Composable
fun PhotoEditorDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetXFraction by remember { mutableFloatStateOf(0f) }
    var offsetYFraction by remember { mutableFloatStateOf(0f) }
    var aspectRatioChoice by remember { mutableStateOf(1 to 1) } // 1:1 or 4:3
    var previewMode by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        isLoading = true
        sourceBitmap = withContext(Dispatchers.IO) {
            LocalPhotoStorage.loadBitmapFromUri(context, sourceUri)
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Crop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Éditeur photo vendeur", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer l'éditeur")
                    }
                }

                Text(
                    text = "Recadrez et ajustez votre photo avant publication.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))

                // Crop / Preview Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1614)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = sourceBitmap
                    when {
                        isLoading -> CircularProgressIndicator()
                        bmp == null -> Text(
                            "Impossible de charger cette image.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        else -> {
                            val ratio = aspectRatioChoice.first.toFloat() / aspectRatioChoice.second.toFloat()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (previewMode) 0.dp else 2.dp,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            offsetXFraction = (offsetXFraction + dragAmount.x / 220f).coerceIn(-1f, 1f)
                                            offsetYFraction = (offsetYFraction + dragAmount.y / 220f).coerceIn(-1f, 1f)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Aperçu recadrage",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoom,
                                            scaleY = zoom,
                                            translationX = offsetXFraction * 110f * (zoom - 1f + 0.3f),
                                            translationY = offsetYFraction * 110f * (zoom - 1f + 0.3f)
                                        )
                                )
                                if (!previewMode) {
                                    // Rule-of-thirds crop grid overlay
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val thirdW = size.width / 3f
                                        val thirdH = size.height / 3f
                                        val gridColor = Color.White.copy(alpha = 0.35f)
                                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1f)
                                        drawLine(gridColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), 1f)
                                        drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1f)
                                        drawLine(gridColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), 1f)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Format & Preview toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = aspectRatioChoice == (1 to 1),
                        onClick = { aspectRatioChoice = 1 to 1 },
                        label = { Text("Carré 1:1") }
                    )
                    FilterChip(
                        selected = aspectRatioChoice == (4 to 3),
                        onClick = { aspectRatioChoice = 4 to 3 },
                        label = { Text("Catalogue 4:3") }
                    )
                    FilterChip(
                        selected = previewMode,
                        onClick = { previewMode = !previewMode },
                        label = { Text(if (previewMode) "Grille" else "Prévisualiser") }
                    )
                }

                // Zoom Slider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zoom", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Actions: Reset crop + Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            zoom = 1f
                            offsetXFraction = 0f
                            offsetYFraction = 0f
                            previewMode = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reset_crop_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Recommencer")
                    }
                    Button(
                        enabled = sourceBitmap != null && !isSaving,
                        onClick = {
                            val bmp = sourceBitmap ?: return@Button
                            isSaving = true
                            scope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    LocalPhotoStorage.saveCroppedBitmap(
                                        context = context,
                                        source = bmp,
                                        zoom = zoom,
                                        offsetXFraction = offsetXFraction,
                                        offsetYFraction = offsetYFraction,
                                        aspectWidth = aspectRatioChoice.first,
                                        aspectHeight = aspectRatioChoice.second
                                    )
                                }
                                isSaving = false
                                if (savedPath != null) onSaved(savedPath)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_cropped_photo_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Valider photo")
                        }
                    }
                }
            }
        }
    }
}
