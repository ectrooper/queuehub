package com.ljcf.queuehub.ui

import android.annotation.SuppressLint
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import com.ljcf.queuehub.ScrollableContentWithIndicators
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.AppLanguage
import com.ljcf.queuehub.data.TranslationProvider

enum class TutorialType {
    INITIAL,
    UPDATE
}

data class TutorialStep(
    val id: String,
    val tutorialTitle: String,
    val imageResId: Int?,
    val functionTitle: String,
    val functionDescription: String
)

fun getInitialTutorialSteps(currentLang: AppLanguage): List<TutorialStep> {
    return listOf(
        TutorialStep(
            id = "init_1",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.logo1cv2,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP1_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP1_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_2",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_seleccion,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP2_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP2_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_3",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_mapa,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP3_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP3_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_4",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_ruta,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP4_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP4_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_15",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_calendario_aflu_2,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP15_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP15_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_5",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_clima,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP5_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP5_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_6",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_filtros,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP6_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP6_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_7",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_alertas,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP7_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP7_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_8",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_trafico,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP8_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP8_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_9",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_actualizar,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP9_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP9_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_10",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_accesibilidad,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP10_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP10_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_11",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_contacto,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP11_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP11_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_12",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_widget,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP12_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP12_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_13",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_smartwatch,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP13_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP13_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_14",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_info,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP14_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP14_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_17",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_novedad_estadisticas,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP17_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP17_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_18",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_novedad_dureza_ruta_funcion,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP18_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP18_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_19",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_shows,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP19_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP19_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_20",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.logo1cv2,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP20_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP20_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_21",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_atras,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP21_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP21_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_22",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_personali,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP22_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP22_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_23",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_atras_widget,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP23_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP23_DESC", currentLang)
        ),
        TutorialStep(
            id = "init_16",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
            imageResId = R.drawable.logo1cv2,
            functionTitle = TranslationProvider.translate("TUTO_INIT_STEP16_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_INIT_STEP16_DESC", currentLang)
        )
    )
}

fun getUpdateTutorialSteps(currentLang: AppLanguage, versionName: String = ""): List<TutorialStep> {
    val rawTitle = TranslationProvider.translate("TUTO_UPD_STEP1_TITLE", currentLang)
    val titleWithVersion = if (versionName.isNotEmpty()) {
        try { String.format(rawTitle, versionName) } catch (_: Exception) { "$rawTitle $versionName" }
    } else {
        rawTitle.replace(" %s", "").replace("%s", "")
    }

    return listOf(
        TutorialStep(
            id = "upd_1",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.logo1cv2,
            functionTitle = titleWithVersion,
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP1_DESC", currentLang)
        ),
        TutorialStep(
            id = "upd_2",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_atras,
            functionTitle = TranslationProvider.translate("TUTO_UPD_STEP2_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP2_DESC", currentLang)
        ),
        TutorialStep(
            id = "upd_3",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_personali,
            functionTitle = TranslationProvider.translate("TUTO_UPD_STEP3_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP3_DESC", currentLang)
        ),
        TutorialStep(
            id = "upd_4",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_cuenta_atras_widget,
            functionTitle = TranslationProvider.translate("TUTO_UPD_STEP4_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP4_DESC", currentLang)
        ),
        TutorialStep(
            id = "upd_5",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_wear_shows,
            functionTitle = TranslationProvider.translate("TUTO_UPD_STEP5_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP5_DESC", currentLang)
        ),
        TutorialStep(
            id = "upd_6",
            tutorialTitle = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
            imageResId = R.drawable.ic_tuto_wear_calendar,
            functionTitle = TranslationProvider.translate("TUTO_UPD_STEP6_TITLE", currentLang),
            functionDescription = TranslationProvider.translate("TUTO_UPD_STEP6_DESC", currentLang)
        )
    )
}

@Composable
fun TutorialSheetContent(
    currentLang: AppLanguage,
    initialType: TutorialType? = null,
    onTutorialStepActiveChange: (Boolean) -> Unit = {},
    onDismissSheet: () -> Unit
) {
    var activeType by remember(initialType) { mutableStateOf(initialType) }

    LaunchedEffect(activeType) {
        onTutorialStepActiveChange(activeType != null)
    }

    AnimatedContent(
        targetState = activeType,
        transitionSpec = {
            if (targetState != null) {
                fadeIn(animationSpec = tween(300)) + slideInHorizontally { fullWidth -> fullWidth } togetherWith
                fadeOut(animationSpec = tween(200)) + slideOutHorizontally { fullWidth -> -fullWidth }
            } else {
                fadeIn(animationSpec = tween(300)) + slideInHorizontally { fullWidth -> -fullWidth } togetherWith
                fadeOut(animationSpec = tween(200)) + slideOutHorizontally { fullWidth -> fullWidth }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(350, easing = FastOutSlowInEasing)),
        label = "SheetTutorialStateTransition"
    ) { currentType ->
        if (currentType == null) {
            TutorialSelectionList(
                currentLang = currentLang,
                onSelectTutorial = { type -> activeType = type }
            )
        } else {
            TutorialStepView(
                type = currentType,
                currentLang = currentLang,
                canGoBackToSelection = initialType == null,
                onBackToSelection = { activeType = null },
                onFinish = onDismissSheet
            )
        }
    }
}

@Composable
fun TutorialSelectionList(
    currentLang: AppLanguage,
    onSelectTutorial: (TutorialType) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = TranslationProvider.translate("TUTORIAL_SELECT_TITLE", currentLang),
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = TranslationProvider.translate("TUTORIAL_SELECT_SUBTITLE", currentLang),
            color = Color(0xFFE6E1E5),
            fontSize = 13.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            textAlign = TextAlign.Center
        )

        // Tarjeta 1: Tutorial de Inicio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { onSelectTutorial(TutorialType.INITIAL) }
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD54F).copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TranslationProvider.translate("TUTORIAL_INIT_TITLE", currentLang),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = TranslationProvider.translate("TUTORIAL_INIT_DESC", currentLang),
                        color = Color(0xFFE6E1E5).copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Tarjeta 2: Tutorial de Actualización
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { onSelectTutorial(TutorialType.UPDATE) }
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD54F).copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TranslationProvider.translate("TUTORIAL_UPDATE_TITLE", currentLang),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = TranslationProvider.translate("TUTORIAL_UPDATE_DESC", currentLang),
                        color = Color(0xFFE6E1E5).copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialStepView(
    type: TutorialType,
    currentLang: AppLanguage,
    canGoBackToSelection: Boolean,
    onBackToSelection: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val currentVersionName = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" } catch (_: Exception) { "" }
    }

    val steps = remember(type, currentLang, currentVersionName) {
        if (type == TutorialType.INITIAL) {
            getInitialTutorialSteps(currentLang)
        } else {
            getUpdateTutorialSteps(currentLang, currentVersionName)
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var isMovingForward by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header con Título Dorado
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            if (canGoBackToSelection && currentIndex == 0) {
                IconButton(
                    onClick = onBackToSelection,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Volver",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = if (steps.isNotEmpty()) steps[currentIndex].tutorialTitle else "",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp)
            )
        }

        var totalDrag by remember { mutableFloatStateOf(0f) }
        val stepScrollState = rememberScrollState()

        // Contenido del paso con animación horizontal por capas, soporte de Swipe y scroll vertical
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .pointerInput(currentIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount
                        },
                        onDragEnd = {
                            if (totalDrag < -40f && currentIndex < steps.size - 1) {
                                isMovingForward = true
                                currentIndex++
                            } else if (totalDrag > 40f && currentIndex > 0) {
                                isMovingForward = false
                                currentIndex--
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            ScrollableContentWithIndicators(
                modifier = Modifier.fillMaxWidth(),
                scrollState = stepScrollState
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        slideInHorizontally(
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> direction * fullWidth }
                        ) + fadeIn(animationSpec = tween(350)) togetherWith
                        slideOutHorizontally(
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> -direction * fullWidth }
                        ) + fadeOut(animationSpec = tween(250))
                    },
                    label = "TutorialStepAnimation"
                ) { stepIdx ->
                    val step = steps[stepIdx]

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Contenedor de Imagen / Vídeo
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (step.imageResId != null) {
                                TutorialImagePlayer(
                                    imageResId = step.imageResId,
                                    contentDescription = step.functionTitle,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .wrapContentWidth()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(80.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Título de la Función (Centrado simétrico con la ventana)
                        Text(
                            text = step.functionTitle,
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Descripción explicativa
                        Text(
                            text = step.functionDescription,
                            color = Color(0xFFE6E1E5),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 28.dp, end = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Indicador de Puntos (Page Dots)
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            steps.indices.forEach { index ->
                val isSelected = index == currentIndex
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (isSelected) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.3f)
                        )
                )
            }
        }

        // Controles de Navegación Inferiores (Atrás | Saltar/Cerrar | Avanzar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isFirstStep = currentIndex == 0
            val isLastStep = currentIndex == steps.size - 1

            // Botón Retroceder (Flecha ángulo dorado)
            IconButton(
                onClick = {
                    if (currentIndex > 0) {
                        isMovingForward = false
                        currentIndex--
                    }
                },
                enabled = !isFirstStep,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Atrás",
                    tint = if (!isFirstStep) Color(0xFFFFD54F) else Color(0xFFFFD54F).copy(alpha = 0.25f),
                    modifier = Modifier.size(32.dp)
                )
            }

            // Botón Central (Saltar / Cerrar)
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLastStep) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.12f),
                    contentColor = if (isLastStep) Color.Black else Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(40.dp)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = if (isLastStep) {
                        TranslationProvider.translate("BTN_CLOSE", currentLang)
                    } else {
                        TranslationProvider.translate("BTN_SKIP", currentLang)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            // Botón Avanzar (Flecha ángulo dorado)
            IconButton(
                onClick = {
                    if (currentIndex < steps.size - 1) {
                        isMovingForward = true
                        currentIndex++
                    }
                },
                enabled = !isLastStep,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Siguiente",
                    tint = if (!isLastStep) Color(0xFFFFD54F) else Color(0xFFFFD54F).copy(alpha = 0.25f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Suppress("LocalContextResourcesRead", "ResourcesGetInCompose", "DiscouragedApi")
@SuppressLint("DiscouragedApi", "LocalContextResourcesRead", "ResourcesGetInCompose")
@Composable
fun TutorialImagePlayer(
    imageResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val drawableState = remember(imageResId) {
            try {
                val source = ImageDecoder.createSource(context.resources, imageResId)
                val drawable = ImageDecoder.decodeDrawable(source)
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    drawable.start()
                }
                drawable
            } catch (_: Exception) {
                null
            }
        }

        // Detener la animación al cambiar de paso, cerrar el diálogo o pasar a segundo plano
        DisposableEffect(lifecycleOwner, drawableState) {
            val animDrawable = drawableState as? AnimatedImageDrawable
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> if (animDrawable != null && !animDrawable.isRunning) animDrawable.start()
                    Lifecycle.Event.ON_PAUSE -> animDrawable?.stop()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                animDrawable?.stop()
            }
        }

        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    if (drawableState != null) {
                        setImageDrawable(drawableState)
                    } else {
                        setImageResource(imageResId)
                    }
                }
            },
            update = { imageView ->
                if (drawableState != null) {
                    imageView.setImageDrawable(drawableState)
                    if (drawableState is AnimatedImageDrawable && !drawableState.isRunning) {
                        drawableState.start()
                    }
                } else {
                    imageView.setImageResource(imageResId)
                }
            },
            onRelease = { imageView ->
                (imageView.drawable as? AnimatedImageDrawable)?.stop()
                imageView.setImageDrawable(null)
            },
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = imageResId),
            contentDescription = contentDescription,
            modifier = modifier
        )
    }
}
