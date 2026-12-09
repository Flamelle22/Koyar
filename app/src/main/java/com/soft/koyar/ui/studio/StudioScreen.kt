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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
 * Features 12 Pads total (6 Presets, 6 Manual Beats/Custom Commands) and
 * internal software system audio capture Music Reactivity Mode.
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

    LaunchedEffect(launchpadState) {
        if (editableLaunchpad.isEmpty() && launchpadState.isNotEmpty()) {
            editableLaunchpad = launchpadState.take(12)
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
                    text = "STUDIO LAUNCHPAD (12 PADS)",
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
                        text = "Capture audio système (Visualizer session 0 - FFT Bass/Mid/Treble)",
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
                        text = "MODE ÉDITION: Configurer les 12 Pads",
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
                                editableLaunchpad.take(12)
                            } else {
                                launchpadState.take(12)
                            }
                            viewModel.saveLaunchpadButtons(toSave)
                            isEditMode = false
                        },
                        isFilled = true
                    )
                }
            }
        }

        val displayButtons = (if (editableLaunchpad.size == 12) editableLaunchpad else launchpadState).take(12)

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
                            label = { Text("Command (A/a, B/b, C:P1...)", fontSize = 9.sp) },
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
            // 12 Pads Grid (3x4)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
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
                        val padBorder = if (isPreset) Color(0x6600FF66) else Color(0x66FF9900)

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
                                if (isPreset) {
                                    // Pads 1 to 6: Presets
                                    viewModel.sendPresetCommand(btn.command)
                                } else {
                                    // Pads 7 to 12: Manual Beats / Custom Commands (auto \n and ~30-40ms throttled)
                                    viewModel.sendAudioBeatFrame(btn.command)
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
                            // Command text preview (e.g. C:P1, A, etc.) is hidden in normal display mode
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

private fun hueToHex(hue: Float): String {
    val hsv = floatArrayOf(hue, 1.0f, 1.0f)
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
