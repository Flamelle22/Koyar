package com.soft.koyar.ui.studio

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.soft.koyar.data.model.LaunchpadButton
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.components.NeonCard
import com.soft.koyar.ui.theme.DarkGray
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Studio Screen (Portrait) in Dark Smoked Frosted Glass style.
 * Features 15 Pads total (6 Presets, 3 Music Modes, 6 Manual Commands) and
 * internal software system audio capture Music Reactivity Mode with 3 Audio Frequency Level Bars
 * (Bass, Mid, Treble) and dual rising-edge threshold sliders per bar.
 */
@Composable
fun StudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeColors = LocalKoyarColors.current

    // Enforce Portrait mode for Studio screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { }
    }

    val launchpadState by viewModel.launchpadButtons.collectAsState()
    val isMusicActive by viewModel.isMusicReactivityActive.collectAsState()
    val audioLevels by viewModel.audioLevels.collectAsState()
    val audioThresholds by viewModel.audioThresholds.collectAsState()

    var editableLaunchpad by remember { mutableStateOf<List<LaunchpadButton>>(emptyList()) }
    var isEditMode by remember { mutableStateOf(false) }

    var colorHue by remember { mutableFloatStateOf(0f) }
    var brightnessVal by remember { mutableFloatStateOf(255f) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleMusicReactivity(true)
        } else {
            Toast.makeText(
                context,
                "Permission Audio requise pour le mode réactivité musicale",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(isMusicActive) {
        if (isMusicActive) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(launchpadState) {
        if (editableLaunchpad.isEmpty() && launchpadState.isNotEmpty()) {
            editableLaunchpad = launchpadState.take(15)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = themeColors.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "STUDIO LAUNCHPAD (15 PADS)",
                    color = themeColors.textPrimary,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            IconButton(onClick = { isEditMode = !isEditMode }) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit Launchpad",
                    tint = if (isEditMode) themeColors.primary else themeColors.textSecondary
                )
            }
        }

        // Music Reactivity Mode Toggle Card
        NeonCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (isMusicActive) themeColors.primary else themeColors.textSecondary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "MODE RÉACTIVITÉ MUSICALE",
                            color = themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Capture audio système - Master Hybrid DSP (Spectral Flux, HFC & EMA Envelope)",
                        color = themeColors.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                NeonButton(
                    text = if (isMusicActive) "ACTIF" else "INACTIF",
                    icon = Icons.Rounded.GraphicEq,
                    onClick = {
                        val nextState = !isMusicActive
                        if (nextState) {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                viewModel.toggleMusicReactivity(true)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            viewModel.toggleMusicReactivity(false)
                        }
                    },
                    isFilled = isMusicActive
                )
            }
        }

        // 3 Audio Frequency Level Bars & Dual Rising-Edge Threshold Sliders (shown when Music Mode is ACTIVE)
        AnimatedVisibility(
            visible = isMusicActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            NeonCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "BARRES DE SIGNAL DSP POST-TRAITÉ (ONSET FLUX & HFC)",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    // Sensibilité Globale (Safety Guardrail: 0 crash prevention)
                    val safeSens = kotlin.math.max(
                        if (audioThresholds.sensitivity.isNaN() || audioThresholds.sensitivity.isInfinite()) 0.01f else audioThresholds.sensitivity,
                        0.01f
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SENSIBILITÉ GLOBALE: ${(safeSens * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = safeSens,
                            onValueChange = { newSens ->
                                viewModel.setSensitivity(kotlin.math.max(newSens, 0.01f))
                            },
                            valueRange = 0.01f..2f,
                            colors = SliderDefaults.colors(
                                thumbColor = themeColors.primary,
                                activeTrackColor = themeColors.primary,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.height(24.dp)
                        )
                    }

                    // Bar 1: BASS (Flux Onset / Kicks)
                    FrequencyBarWithThresholds(
                        title = "BASS (Flux Onset / Kicks)",
                        commandLow = "M:a",
                        commandHigh = "M:A",
                        currentLevel = audioLevels.bass,
                        lowThreshold = audioThresholds.bassLow,
                        highThreshold = audioThresholds.bassHigh,
                        activeColor = Color(0xFFFF3366),
                        onThresholdsChanged = { low, high ->
                            viewModel.setBassThresholds(low, high)
                        }
                    )

                    // Bar 2: MID (Flux & HFC Transient)
                    FrequencyBarWithThresholds(
                        title = "MID (Flux & HFC Transient)",
                        commandLow = "M:b",
                        commandHigh = "M:B",
                        currentLevel = audioLevels.mid,
                        lowThreshold = audioThresholds.midLow,
                        highThreshold = audioThresholds.midHigh,
                        activeColor = Color(0xFF00FF66),
                        onThresholdsChanged = { low, high ->
                            viewModel.setMidThresholds(low, high)
                        }
                    )

                    // Bar 3: TREBLE (HFC Weighting & Plucks)
                    FrequencyBarWithThresholds(
                        title = "TREBLE (HFC Weighting & Plucks)",
                        commandLow = "M:c",
                        commandHigh = "M:C",
                        currentLevel = audioLevels.treble,
                        lowThreshold = audioThresholds.trebleLow,
                        highThreshold = audioThresholds.trebleHigh,
                        activeColor = Color(0xFF00E5FF),
                        onThresholdsChanged = { low, high ->
                            viewModel.setTrebleThresholds(low, high)
                        }
                    )
                }
            }
        }

        // Edit Mode Banner
        AnimatedVisibility(
            visible = isEditMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            NeonCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MODE ÉDITION: Configurer les 15 Pads",
                        color = themeColors.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    NeonButton(
                        text = "ENREGISTRER",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            val toSave = if (editableLaunchpad.isNotEmpty()) {
                                editableLaunchpad.take(15)
                            } else {
                                launchpadState.take(15)
                            }
                            viewModel.saveLaunchpadButtons(toSave)
                            isEditMode = false
                        },
                        isFilled = true
                    )
                }
            }
        }

        val displayButtons = (if (editableLaunchpad.size == 15) editableLaunchpad else launchpadState).take(15)

        if (isEditMode) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                displayButtons.forEachIndexed { index, button ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val fieldShape = RoundedCornerShape(14.dp)

                        OutlinedTextField(
                            value = button.label,
                            onValueChange = { newLabel ->
                                val updated = displayButtons.toMutableList()
                                updated[index] = button.copy(label = newLabel)
                                editableLaunchpad = updated
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Pad ${index + 1} Label", fontSize = 9.sp) },
                            textStyle = TextStyle(
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xCC0E0E14),
                                unfocusedContainerColor = Color(0xCC0E0E14),
                                focusedBorderColor = Color(0x99FFFFFF),
                                unfocusedBorderColor = Color(0x66FFFFFF),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = fieldShape
                        )

                        OutlinedTextField(
                            value = button.command,
                            onValueChange = { newCmd ->
                                val updated = displayButtons.toMutableList()
                                updated[index] = button.copy(command = newCmd)
                                editableLaunchpad = updated
                            },
                            modifier = Modifier.weight(1.2f),
                            label = { Text("Cmd (C:P1, M:1, A...)", fontSize = 9.sp) },
                            textStyle = TextStyle(
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xCC0E0E14),
                                unfocusedContainerColor = Color(0xCC0E0E14),
                                focusedBorderColor = Color(0x99FFFFFF),
                                unfocusedBorderColor = Color(0x66FFFFFF),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = fieldShape
                        )
                    }
                }
            }
        } else {
            // 15 Pads Grid (3 cols x 5 rows)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(displayButtons) { index, btn ->
                        val padShape = RoundedCornerShape(12.dp)
                        val isPreset = index < 6
                        val isMusicMode = index in 6..8
                        val padBorder = when {
                            isPreset -> Color(0x6600FF66)      // Green for Pads 1..6 (Presets C:P1 to C:P6)
                            isMusicMode -> Color(0x6600E5FF)   // Cyan for Pads 7..9 (Music Modes M:1 to M:3)
                            else -> Color(0x66FF9900)          // Orange for Pads 10..15 (Manual Commands A, B, C, 1, 2, 3...)
                        }

                        val padModifier = Modifier
                            .height(48.dp)
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xEE161622), Color(0xBB0A0A10))
                                ),
                                shape = padShape
                            )
                            .border(1.dp, padBorder, padShape)
                            .clickable {
                                when {
                                    isPreset -> viewModel.sendPresetCommand(btn.command)
                                    isMusicMode -> viewModel.sendCustomCommand(btn.command)
                                    else -> viewModel.sendAudioBeatFrame(btn.command)
                                }
                            }
                            .padding(4.dp)

                        Box(
                            modifier = padModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = btn.label.ifBlank { "PAD ${btn.id}" },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "BIKE LIGHTING SLIDERS",
            color = themeColors.textPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        val currentHex = remember(colorHue) { hueToHex(colorHue) }

        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FULL BIKE COLOR",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "#$currentHex",
                        color = themeColors.primary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Slider(
                    value = colorHue,
                    onValueChange = { newHue ->
                        colorHue = newHue
                        val hex = hueToHex(newHue)
                        viewModel.sendColor(hex)
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = themeColors.primary,
                        activeTrackColor = themeColors.primary,
                        inactiveTrackColor = DarkGray
                    )
                )
            }
        }

        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FULL BIKE BRIGHTNESS",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = brightnessVal.toInt().toString(),
                        color = themeColors.primary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Slider(
                    value = brightnessVal,
                    onValueChange = { newBright ->
                        brightnessVal = newBright
                        viewModel.sendBrightness(newBright.toInt())
                    },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = themeColors.primary,
                        activeTrackColor = themeColors.primary,
                        inactiveTrackColor = DarkGray
                    )
                )
            }
        }
    }
}

@Composable
private fun FrequencyBarWithThresholds(
    title: String,
    commandLow: String,
    commandHigh: String,
    currentLevel: Float,
    lowThreshold: Float,
    highThreshold: Float,
    activeColor: Color,
    onThresholdsChanged: (Float, Float) -> Unit
) {
    val safeLevel = if (currentLevel.isNaN() || currentLevel.isInfinite()) 0f else currentLevel.coerceIn(0f, 1f)
    val safeLow = kotlin.math.max(if (lowThreshold.isNaN() || lowThreshold.isInfinite()) 0.01f else lowThreshold, 0.01f).coerceIn(0.01f, 1f)
    val safeHigh = kotlin.math.max(if (highThreshold.isNaN() || highThreshold.isInfinite()) 0.01f else highThreshold, 0.01f).coerceIn(0.01f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x660E0E14), shape = RoundedCornerShape(10.dp))
            .border(1.dp, Color(0x33FFFFFF), shape = RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${(safeLevel * 100).toInt()}%",
                color = activeColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // Real-Time Level Bar with Threshold Markers
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(Color(0xFF161622), shape = RoundedCornerShape(6.dp))
                .border(1.dp, Color(0x44FFFFFF), shape = RoundedCornerShape(6.dp))
        ) {
            val barWidth = maxWidth
            val fillWidth = (barWidth * safeLevel).let { if (it < 0.dp) 0.dp else it }

            // Live volume level fill
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(fillWidth)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(activeColor.copy(alpha = 0.4f), activeColor)
                        ),
                        shape = RoundedCornerShape(6.dp)
                    )
            )

            // Lower Threshold Marker Line (Yellow)
            val lowPadding = ((barWidth * safeLow) - 1.5.dp).let { if (it < 0.dp) 0.dp else it }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .padding(start = lowPadding)
                    .background(Color(0xFFFFCC00))
            )

            // Upper Threshold Marker Line (Active Accent Color)
            val highPadding = ((barWidth * safeHigh) - 1.5.dp).let { if (it < 0.dp) 0.dp else it }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .padding(start = highPadding)
                    .background(activeColor)
            )
        }

        // Dual Sliders for Lower and Upper Thresholds
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Lower Threshold Slider (Seuil Faible -> a / b / c)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Seuil Faible ('$commandLow'): ${(safeLow * 100).toInt()}%",
                    color = Color(0xCCFFFFFF),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = safeLow,
                onValueChange = { newLow ->
                    val clampedLow = kotlin.math.max(newLow, 0.01f).coerceAtMost((safeHigh - 0.05f).coerceAtLeast(0.01f))
                    onThresholdsChanged(clampedLow, safeHigh)
                },
                valueRange = 0.01f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFCC00),
                    activeTrackColor = Color(0xFFFFCC00),
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier.height(24.dp)
            )

            // Upper Threshold Slider (Seuil Élevé -> A / B / C)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Seuil Élevé ('$commandHigh'): ${(safeHigh * 100).toInt()}%",
                    color = Color(0xCCFFFFFF),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = safeHigh,
                onValueChange = { newHigh ->
                    val clampedHigh = kotlin.math.max(newHigh, 0.01f).coerceAtLeast((safeLow + 0.05f).coerceAtMost(1f))
                    onThresholdsChanged(safeLow, clampedHigh)
                },
                valueRange = 0.01f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = activeColor,
                    activeTrackColor = activeColor,
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier.height(24.dp)
            )
        }
    }
}

private fun hueToHex(hue: Float): String {
    val safeHue = if (hue.isNaN() || hue.isInfinite()) 0f else hue.coerceIn(0f, 360f)
    val hsv = floatArrayOf(safeHue, 1.0f, 1.0f)
    val colorInt = android.graphics.Color.HSVToColor(hsv)
    return String.format("%06X", 0xFFFFFF and colorInt)
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
