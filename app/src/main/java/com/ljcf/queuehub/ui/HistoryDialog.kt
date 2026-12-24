package com.ljcf.queuehub.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.text.LineBreaker
import android.os.Build
import android.text.Html
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.URLSpan
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.text.HtmlCompat
import androidx.core.text.parseAsHtml
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.LongTextProvider
import com.ljcf.queuehub.data.ThemePark
import com.ljcf.queuehub.data.TranslationProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("DiscouragedApi")
@Composable
fun AuthorSection(
    logoResName: String,
    name: String,
    url: String,
    language: AppLanguage,
    context: Context
) {
    val uriHandler = LocalUriHandler.current
    val resId = context.resources.getIdentifier(logoResName, "drawable", context.packageName)

    Row(
        modifier = Modifier
            .padding(top = 8.dp, bottom = 12.dp)
            .fillMaxWidth()
            .then(
                if (url.isNotEmpty()) Modifier.clickable { uriHandler.openUri(url) } 
                else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo a la izquierda
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Dos líneas de texto a la derecha
        Column {
            Text(
                text = TranslationProvider.translate("ESCRITO_POR", language),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            Text(
                text = name,
                color = Color(0xFFFFD54F),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HistoryDialog(
    park: ThemePark,
    currentLanguage: AppLanguage,
    initialPosition: Offset? = null,
    logoRes: Int = 0,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val historyText = remember(park, currentLanguage) {
        LongTextProvider.getParkHistory(context, park, currentLanguage)
    }

    val (cleanText, authorData) = remember(historyText) {
        val regex = Regex("\\[AUTOR:(.*?)\\|(.*?)\\|(.*?)]")
        val match = regex.find(historyText)
        if (match != null) {
            val cleaned = historyText.replace(match.value, "").trim()
            val data = Triple(match.groupValues[1], match.groupValues[2], match.groupValues[3])
            cleaned to data
        } else {
            historyText to null
        }
    }

    val animProgress = remember { Animatable(0f) }
    val closingProgress = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }
    val isAnimating = initialPosition != null && logoRes != 0

    LaunchedEffect(Unit) {
        if (isAnimating) {
            animProgress.animateTo(1f, tween(1000))
        } else {
            animProgress.snapTo(1f)
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Ventana de Historia (Surface)
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.85f)
                    .graphicsLayer {
                        if (isClosing) {
                            // Efecto Embudo: desplazamiento abajo + estrechamiento hacia el centro
                            translationY = (size.height * 0.6f) * closingProgress.value
                            scaleX = 1f - closingProgress.value
                            scaleY = 1f - closingProgress.value
                            alpha = (1f - closingProgress.value).coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0.5f, 1f) // Succión hacia el borde inferior central
                        } else {
                            // Aparece cuando el logo ha cubierto suficiente pantalla (ej. progress > 0.5)
                            alpha = if (animProgress.value >= 0.5f) 1f else 0f
                        }
                    },
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF131524),
                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxSize()
                ) {
                    Text(
                        text = park.displayName.uppercase(),
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp, modifier = Modifier.padding(bottom = 16.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        val scrollState = rememberScrollState()
                        val canScroll by remember { derivedStateOf { scrollState.maxValue > 0 } }
                        val isAtTop by remember { derivedStateOf { scrollState.value == 0 } }
                        val isAtBottom by remember { derivedStateOf { scrollState.value == scrollState.maxValue } }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(end = 16.dp)
                        ) {
                            val textColor = Color.White.copy(alpha = 0.9f).toArgb()
                            val linkColor = Color(0xFFFFD54F).toArgb()
                            
                            AndroidView(
                                factory = { context ->
                                    TextView(context).apply {
                                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                                        setTextColor(textColor)
                                        setLinkTextColor(linkColor)
                                        // Habilita que los enlaces sean clicables
                                        movementMethod = LinkMovementMethod.getInstance()
                                        // Ajuste de interlineado para que sea igual al de Compose
                                        setLineSpacing(0f, 1.2f)
                                        // Justificación del texto (API 26+)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                justificationMode = LineBreaker.JUSTIFICATION_MODE_INTER_WORD
                                            } else {
                                                @Suppress("WrongConstant")
                                                justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
                                            }
                                        }
                                    }
                                },
                                update = { textView ->
                                    val imageGetter = Html.ImageGetter { source: String? ->
                                        // Usamos el contexto del TextView para evitar problemas de configuración
                                        val viewContext = textView.context
                                        val resourceName = source?.substringAfterLast("/")?.substringBeforeLast(".") ?: ""
                                        
                                        @SuppressLint("DiscouragedApi")
                                        val resId = viewContext.resources.getIdentifier(resourceName, "drawable", viewContext.packageName)
                                        
                                        if (resId != 0) {
                                            viewContext.getDrawable(resId)?.apply {
                                                // Usamos el tamaño original del recurso tal cual esté guardado
                                                setBounds(0, 0, intrinsicWidth, intrinsicHeight)
                                            }
                                        } else null
                                    }

                                    val spanned = cleanText.parseAsHtml(
                                        flags = HtmlCompat.FROM_HTML_MODE_LEGACY,
                                        imageGetter = imageGetter
                                    )
                                    
                                    // Quitamos el subrayado de los enlaces
                                    val spannable = SpannableStringBuilder(spanned)
                                    val spans = spannable.getSpans(0, spannable.length, URLSpan::class.java)
                                    for (span in spans) {
                                        val start = spannable.getSpanStart(span)
                                        val end = spannable.getSpanEnd(span)
                                        spannable.removeSpan(span)
                                        spannable.setSpan(object : URLSpan(span.url) {
                                            override fun updateDrawState(ds: TextPaint) {
                                                super.updateDrawState(ds)
                                                ds.isUnderlineText = false
                                            }
                                        }, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                                    }
                                    
                                    textView.text = spannable
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Si detectamos un autor, mostramos la sección maquetada
                            authorData?.let { (logo, name, url) ->
                                AuthorSection(logo, name, url, currentLanguage, context)
                            }
                        }

                        if (canScroll) {
                            // Flecha Arriba
                            if (!isAtTop) {
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    null,
                                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp).size(16.dp)
                                )
                            }

                            // Barra de Scroll (Thumb)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(2.dp)
                                    .fillMaxHeight(0.7f)
                                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.15f)
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer {
                                            val scrollFraction = if (scrollState.maxValue > 0) scrollState.value.toFloat() / scrollState.maxValue.toFloat() else 0f
                                            val thumbHeight = size.height
                                            val trackHeight = thumbHeight / 0.15f
                                            val scrollRange = trackHeight - thumbHeight
                                            translationY = scrollRange * scrollFraction
                                        }
                                        .background(Color(0xFFFFD54F).copy(alpha = 0.4f), CircleShape)
                                )
                            }

                            // Flecha Abajo
                            if (!isAtBottom) {
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    null,
                                    tint = Color(0xFFFFD54F).copy(alpha = 0.6f),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp).size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                isClosing = true
                                // Lanzamos la animación en paralelo
                                launch {
                                    closingProgress.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
                                }
                                // Esperamos 450ms para cerrar el fondo oscuro antes de que termine visualmente la succión
                                delay(450.milliseconds)
                                onDismissRequest()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(TranslationProvider.translate("CERRAR", currentLanguage), color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Animación del Logo (Capa Superior)
            if (isAnimating && animProgress.value < 1f) {
                val windowInfo = LocalWindowInfo.current
                val density = LocalDensity.current
                val screenWidthPx = windowInfo.containerSize.width.toFloat()
                val screenHeightPx = windowInfo.containerSize.height.toFloat()
                val logoSizePx = with(density) { 60.dp.toPx() }
                
                // Centro de la pantalla
                val centerX = screenWidthPx / 2f
                val centerY = screenHeightPx / 2f

                // Cálculo de la escala necesaria para cubrir TODA la pantalla
                val screenDiagonal = sqrt(screenWidthPx * screenWidthPx + screenHeightPx * screenHeightPx)
                val maxRequiredScale = (screenDiagonal / logoSizePx) * 1.2f

                // El logo se desplaza desde initialPosition al centro durante toda la animación
                // Compensamos el desfase vertical restando el grosor de la barra de estado y un pequeño ajuste fino
                val travelProgress = animProgress.value
                val statusBarHeightPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
                val fineTuneOffsetPx = with(density) { 25.dp.toPx() } // Ajuste fino para subirlo un poco más
                
                val initialX = initialPosition.x
                val initialY = initialPosition.y - statusBarHeightPx - fineTuneOffsetPx
                
                val currentX = initialX + (centerX - initialX) * travelProgress
                val currentY = initialY + (centerY - initialY) * travelProgress

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .offset { 
                            IntOffset(
                                (currentX - centerX).toInt(), 
                                (currentY - centerY).toInt()
                            ) 
                        }
                        .graphicsLayer {
                            // Escala: empieza un poco más pequeño (0.7f) para que parezca nacer del interior
                            val scale = 0.7f + animProgress.value * (maxRequiredScale + 0.1f)
                            scaleX = scale
                            scaleY = scale
                            
                            // Alpha: se desvanece gradualmente después de que la ventana aparece
                            // pero se mantiene opaco lo suficiente para tapar la aparición
                            alpha = if (animProgress.value < 0.6f) 1f else 1f - (animProgress.value - 0.6f) * 2.5f
                            
                            transformOrigin = TransformOrigin.Center
                        }
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}
