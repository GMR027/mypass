package app.mypass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ViewerBackground = Color(0xFF070B10)
private val ViewerChrome = Color.Black.copy(alpha = 0.42f)

@Composable
internal fun ViewerScreen(state: UiState, viewModel: MainViewModel) {
    val path = state.viewerPath
    val mime = state.viewerMime.orEmpty()
    val title = state.viewerName ?: stringResource(R.string.document)
    val isPdf = mime.contains("pdf", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViewerBackground),
    ) {
        ViewerTopBar(
            title = title,
            onBack = viewModel::closeViewer,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                path == null -> ViewerMessage(stringResource(R.string.open_failed))
                isPdf -> PdfDocumentViewer(path)
                mime.startsWith("image/") -> ImageDocumentViewer(path)
                else -> ViewerMessage(stringResource(R.string.preview_unavailable))
            }
        }
    }
}

@Composable
private fun ViewerTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                ),
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ViewerIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back),
            onClick = onBack,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.size(44.dp))
    }
}

@Composable
private fun ViewerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(ViewerChrome)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ViewerMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.74f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ViewerLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
    }
}

@Composable
private fun ImageDocumentViewer(path: String) {
    val image by produceState<ImageDocumentState>(ImageDocumentState.Loading, path) {
        value = withContext(Dispatchers.IO) {
            val bitmap = runCatching { decodeSampledBitmap(path, MAX_IMAGE_EDGE) }.getOrNull()
            if (bitmap == null) {
                ImageDocumentState.Failed
            } else {
                ImageDocumentState.Ready(bitmap)
            }
        }
    }

    when (val state = image) {
        ImageDocumentState.Loading -> ViewerLoading()
        ImageDocumentState.Failed -> ViewerMessage(stringResource(R.string.image_failed))
        is ImageDocumentState.Ready -> {
            val bitmap = state.bitmap
            ZoomableDocument(
                resetKey = path,
                aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat(),
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun PdfDocumentViewer(path: String) {
    var pageIndex by remember(path) { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val targetWidthPx = with(LocalDensity.current) { maxWidth.toPx() }.roundToInt()
        val page by produceState<PdfPageState>(PdfPageState.Loading, path, pageIndex, targetWidthPx) {
            value = withContext(Dispatchers.IO) {
                runCatching { renderPdfPage(path, pageIndex, targetWidthPx) }
                    .fold(
                        onSuccess = { PdfPageState.Ready(it.bitmap, it.pageCount) },
                        onFailure = { PdfPageState.Failed },
                    )
            }
        }

        when (val state = page) {
            PdfPageState.Loading -> ViewerLoading()
            PdfPageState.Failed -> ViewerMessage(stringResource(R.string.open_failed))
            is PdfPageState.Ready -> {
                val bitmap = state.bitmap
                val hasPager = state.pageCount > 1
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (hasPager) 76.dp else 0.dp),
                ) {
                    ZoomableDocument(
                        resetKey = "$path-$pageIndex",
                        aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat(),
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.page_number, pageIndex + 1),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                if (hasPager) {
                    ViewerPageControls(
                        pageIndex = pageIndex,
                        pageCount = state.pageCount,
                        onPrevious = { if (pageIndex > 0) pageIndex -= 1 },
                        onNext = {
                            if (pageIndex < state.pageCount - 1) {
                                pageIndex += 1
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerPageControls(
    pageIndex: Int,
    pageCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.62f),
        contentColor = Color.White,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = pageIndex > 0,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.28f),
                ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.previous),
                )
            }
            Text(
                text = stringResource(R.string.page_of, pageIndex + 1, pageCount),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            IconButton(
                onClick = onNext,
                enabled = pageIndex < pageCount - 1,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.28f),
                ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next),
                )
            }
        }
    }
}

@Composable
private fun ZoomableDocument(
    resetKey: Any?,
    aspectRatio: Float,
    content: @Composable BoxScope.() -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(resetKey) {
        scale = 1f
        offset = Offset.Zero
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { viewport = it }
            .pointerInput(aspectRatio) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * gestureZoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                    val factor = newScale / oldScale
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val nextOffset = offset * factor +
                        (centroid - center) * (1f - factor) +
                        pan
                    val (maxX, maxY) = panBounds(size, aspectRatio, newScale)
                    scale = newScale
                    offset = if (newScale <= MIN_ZOOM) {
                        Offset.Zero
                    } else {
                        Offset(
                            x = nextOffset.x.coerceIn(-maxX, maxX),
                            y = nextOffset.y.coerceIn(-maxY, maxY),
                        )
                    }
                }
            }
            .pointerInput(aspectRatio) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > MIN_ZOOM + 0.05f) {
                            scale = MIN_ZOOM
                            offset = Offset.Zero
                        } else {
                            scale = DOUBLE_TAP_ZOOM
                            offset = Offset.Zero
                        }
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        ) {
            content()
        }
    }
}

private fun panBounds(
    viewport: IntSize,
    aspectRatio: Float,
    scale: Float,
): Pair<Float, Float> {
    if (viewport.width <= 0 || viewport.height <= 0 || aspectRatio <= 0f) {
        return 0f to 0f
    }

    val viewportWidth = viewport.width.toFloat()
    val viewportHeight = viewport.height.toFloat()
    val safeAspect = aspectRatio.coerceAtLeast(0.01f)
    val viewportAspect = viewportWidth / viewportHeight

    val baseWidth: Float
    val baseHeight: Float
    if (safeAspect >= viewportAspect) {
        baseWidth = viewportWidth
        baseHeight = viewportWidth / safeAspect
    } else {
        baseHeight = viewportHeight
        baseWidth = viewportHeight * safeAspect
    }

    val maxX = ((baseWidth * scale - viewportWidth) / 2f).coerceAtLeast(0f)
    val maxY = ((baseHeight * scale - viewportHeight) / 2f).coerceAtLeast(0f)
    return maxX to maxY
}

private sealed interface ImageDocumentState {
    data object Loading : ImageDocumentState
    data class Ready(val bitmap: Bitmap) : ImageDocumentState
    data object Failed : ImageDocumentState
}

private sealed interface PdfPageState {
    data object Loading : PdfPageState
    data class Ready(val bitmap: Bitmap, val pageCount: Int) : PdfPageState
    data object Failed : PdfPageState
}

private data class RenderedPdfPage(
    val bitmap: Bitmap,
    val pageCount: Int,
)

private fun renderPdfPage(path: String, pageIndex: Int, targetWidthPx: Int): RenderedPdfPage {
    val file = File(path)
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            val pageCount = renderer.pageCount
            check(pageCount > 0) { "PDF without pages" }
            val page = renderer.openPage(pageIndex.coerceIn(0, pageCount - 1))
            try {
                val requestedWidth = if (targetWidthPx > 0) {
                    targetWidthPx * PDF_RENDER_SCALE
                } else {
                    MAX_PDF_WIDTH_PX.toFloat()
                }
                val targetWidth = min(requestedWidth, MAX_PDF_WIDTH_PX.toFloat())
                val scale = min(
                    targetWidth / page.width,
                    MAX_PDF_HEIGHT_PX.toFloat() / page.height,
                ).coerceAtLeast(0.1f)
                val bitmapWidth = (page.width * scale).roundToInt().coerceAtLeast(1)
                val bitmapHeight = (page.height * scale).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                val matrix = Matrix().apply { setScale(scale, scale) }
                page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return RenderedPdfPage(bitmap = bitmap, pageCount = pageCount)
            } finally {
                page.close()
            }
        }
    }
}

private fun decodeSampledBitmap(path: String, maxEdge: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
    }

    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxEdge) {
        sampleSize *= 2
    }

    return BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
    )
}

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 5f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val PDF_RENDER_SCALE = 2f
private const val MAX_PDF_WIDTH_PX = 2600
private const val MAX_PDF_HEIGHT_PX = 6000
private const val MAX_IMAGE_EDGE = 3072
