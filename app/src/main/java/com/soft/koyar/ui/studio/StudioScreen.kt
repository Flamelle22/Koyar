package com.soft.koyar.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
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
import com.soft.koyar.data.model.LaunchpadButton
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.components.NeonCard
import com.soft.koyar.ui.theme.DarkGray
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Studio Screen (Portrait) in Dark Smoked Frosted Glass style.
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
    var editableLaunchpad by remember { mutableStateOf<List<LaunchpadButton>>(emptyList()) }
    var isEditMode by remember { mutableStateOf(false) }

    var colorHue by remember { mutableFloatStateOf(0f) }
    var brightnessVal by remember { mutableFloatStateOf(255f) }

    LaunchedEffect(launchpadState) {
        if (editableLaunchpad.isEmpty() && launchpadState.isNotEmpty()) {
            editableLaunchpad = launchpadState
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
                    text = "STUDIO LAUNCHPAD (3x7)",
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
                        text = "EDIT MODE: Configure 21 Launchpad Buttons",
                        color = themeColors.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    NeonButton(
                        text = "SAVE",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            viewModel.saveLaunchpadButtons(editableLaunchpad)
                            isEditMode = false
                        },
                        isFilled = true
                    )
                }
            }
        }

        val displayButtons = if (editableLaunchpad.size == 21) editableLaunchpad else launchpadState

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
                            label = { Text("Label $index", fontSize = 9.sp) },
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
                            label = { Text("Command $index", fontSize = 9.sp) },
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(displayButtons) { btn ->
                        val padShape = RoundedCornerShape(12.dp)
                        val padBorder = Color(0x66FFFFFF)

                        val padModifier = Modifier
                            .height(46.dp)
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xEE161622), Color(0xBB0A0A10))
                                ),
                                shape = padShape
                            )
                            .border(1.dp, padBorder, padShape)
                            .clickable {
                                viewModel.sendCustomCommand(btn.command)
                            }
                            .padding(4.dp)

                        Box(
                            modifier = padModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = btn.label.ifBlank { "PAD ${btn.id}" },
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = btn.command,
                                    color = Color(0xCCFFFFFF),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                            }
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
