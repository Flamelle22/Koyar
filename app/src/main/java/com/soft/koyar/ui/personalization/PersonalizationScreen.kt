package com.soft.koyar.ui.personalization

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.data.model.Preset
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.components.NeonCard
import com.soft.koyar.ui.theme.DarkGray
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Personnalisation Screen (Portrait) in Dark Smoked Frosted Glass style (High Contrast selector eliminated).
 */
@Composable
fun PersonalizationScreen(
    viewModel: MainViewModel,
    onNavigateToDev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeColors = LocalKoyarColors.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Enforce Portrait mode for Personnalisation screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { }
    }

    val contact1State by viewModel.emergencyContact1.collectAsState()
    val contact2State by viewModel.emergencyContact2.collectAsState()
    val contact3State by viewModel.emergencyContact3.collectAsState()

    val autoCallTimerState by viewModel.autoCallTimerSeconds.collectAsState()
    val autoCallPausedState by viewModel.autoCallPaused.collectAsState()
    val impactSensitivityState by viewModel.impactSensitivity.collectAsState()

    val commandMappings by viewModel.commandMappings.collectAsState()
    val presetsState by viewModel.presets.collectAsState()

    var inputC1 by remember { mutableStateOf("") }
    var inputC2 by remember { mutableStateOf("") }
    var inputC3 by remember { mutableStateOf("") }

    var selectedTimerSec by remember { mutableIntStateOf(5) }
    var impactSensitivityVal by remember { mutableFloatStateOf(50f) }

    var editableMappings by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var editablePresets by remember { mutableStateOf<List<Preset>>(emptyList()) }

    LaunchedEffect(contact1State, contact2State, contact3State, autoCallTimerState, impactSensitivityState, commandMappings, presetsState) {
        if (inputC1.isEmpty()) inputC1 = contact1State
        if (inputC2.isEmpty()) inputC2 = contact2State
        if (inputC3.isEmpty()) inputC3 = contact3State
        selectedTimerSec = autoCallTimerState
        impactSensitivityVal = impactSensitivityState
        editableMappings = commandMappings
        if (editablePresets.isEmpty() || editablePresets.size != presetsState.size) {
            editablePresets = presetsState
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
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
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = themeColors.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "PERSONNALISATION",
                    color = themeColors.textPrimary,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            NeonButton(
                text = "DEV >",
                icon = Icons.Rounded.BugReport,
                onClick = onNavigateToDev,
                isFilled = false
            )
        }

        // SECTION: HOME PRESETS CONFIGURATION (4 BUTTONS)
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "HOME PRESETS (4 BUTTONS)",
                            color = themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeonButton(
                        text = "SAVE PRESETS",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            viewModel.savePresets(editablePresets)
                            keyboardController?.hide()
                        },
                        isFilled = true
                    )
                }

                val fieldShape = RoundedCornerShape(14.dp)

                editablePresets.forEachIndexed { index, preset ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PRESET ${index + 1}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = preset.name,
                                onValueChange = { newLabel ->
                                    editablePresets = editablePresets.toMutableList().apply {
                                        this[index] = preset.copy(name = newLabel)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = { Text("Label (e.g. NÉON)", fontSize = 9.sp) },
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
                                value = preset.command,
                                onValueChange = { newCmd ->
                                    editablePresets = editablePresets.toMutableList().apply {
                                        this[index] = preset.copy(command = newCmd)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = { Text("Command (e.g. C:P1)", fontSize = 9.sp) },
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
            }
        }

        // SECTION 2: EMERGENCY NUMBERS CONFIGURATION (3 Contacts)
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "EMERGENCY NUMBERS (3 CONTACTS)",
                            color = themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeonButton(
                        text = "SAVE NUMBERS",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            viewModel.saveEmergencyContacts(inputC1, inputC2, inputC3)
                            keyboardController?.hide()
                        },
                        isFilled = true
                    )
                }

                val fieldShape = RoundedCornerShape(14.dp)

                OutlinedTextField(
                    value = inputC1,
                    onValueChange = { inputC1 = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Contact 1 (Direct Call / Auto-dial)", fontSize = 10.sp) },
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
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
                    value = inputC2,
                    onValueChange = { inputC2 = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Contact 2 (Direct Call)", fontSize = 10.sp) },
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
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
                    value = inputC3,
                    onValueChange = { inputC3 = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Contact 3 (Hold 2s Call)", fontSize = 10.sp) },
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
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

        // SECTION 3: SIDE-BY-SIDE AUTO-EMERGENCY TIMER & IMPACT SENSITIVITY
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "CRASH / EMERGENCY AUTOMATION",
                    color = themeColors.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Auto-Call Timer",
                            color = themeColors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        val timerOptions = listOf(5, 10, 15, -1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            timerOptions.forEach { t ->
                                val isSelected = if (t == -1) autoCallPausedState else selectedTimerSec == t && !autoCallPausedState
                                val labelText = if (t == -1) "PAUSE" else "${t}s"
                                val btnShape = RoundedCornerShape(12.dp)
                                val btnBorderColor = if (isSelected) Color(0xFFFFFFFF) else Color(0x66FFFFFF)

                                val btnBgModifier = if (isSelected) {
                                    Modifier.background(Color(0xEE2A2A3C), btnShape)
                                } else {
                                    Modifier.background(
                                        brush = Brush.verticalGradient(
                                            listOf(Color(0xEE161622), Color(0xBB0A0A10))
                                        ),
                                        btnShape
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .then(btnBgModifier)
                                        .border(1.dp, btnBorderColor, btnShape)
                                        .clickable {
                                            if (t == -1) {
                                                viewModel.setAutoCallPaused(true)
                                            } else {
                                                viewModel.setAutoCallPaused(false)
                                                viewModel.setAutoCallTimerSeconds(t)
                                                selectedTimerSec = t
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labelText,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.2f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Impact Sensitivity",
                                color = themeColors.textSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "${impactSensitivityVal.toInt()}%",
                                color = themeColors.primary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Slider(
                            value = impactSensitivityVal,
                            onValueChange = { newVal ->
                                impactSensitivityVal = newVal
                                viewModel.setImpactSensitivity(newVal)
                            },
                            valueRange = 0f..100f,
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

        // SECTION 4: BUTTON COMMAND CONFIGURATION BY CATEGORY
        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "COMMAND REBINDS BY CATEGORY",
                            color = themeColors.textPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NeonButton(
                        text = "SAVE REBINDS",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            viewModel.saveCommandMappings(editableMappings)
                            keyboardController?.hide()
                        },
                        isFilled = true
                    )
                }

                CategoryCommandSection(
                    categoryTitle = "SECURITY & LOCKING",
                    keys = listOf(
                        "LOCK" to "Lock Cmd",
                        "UNLOCK" to "Unlock Cmd",
                        "TOGLOCK" to "Toggle Lock Cmd",
                        "ARM_ON" to "Arm On Cmd",
                        "ARM_OFF" to "Arm Off Cmd"
                    ),
                    mappings = editableMappings,
                    onMappingChange = { key, valStr ->
                        editableMappings = editableMappings + (key to valStr)
                    }
                )

                CategoryCommandSection(
                    categoryTitle = "LIGHTING & HEADLIGHTS",
                    keys = listOf(
                        "LIGHT_OFF" to "Off Cmd",
                        "LIGHT_LOW" to "Code Low Cmd",
                        "LIGHT_HIGH" to "Phares High Cmd",
                        "LIGHT_INHIBIT" to "Inhibit Cmd"
                    ),
                    mappings = editableMappings,
                    onMappingChange = { key, valStr ->
                        editableMappings = editableMappings + (key to valStr)
                    }
                )

                CategoryCommandSection(
                    categoryTitle = "TURN SIGNALS & STOP",
                    keys = listOf(
                        "SIGNAL_LEFT" to "Left Cmd",
                        "SIGNAL_RIGHT" to "Right Cmd",
                        "SIGNAL_STOP" to "Stop Cmd"
                    ),
                    mappings = editableMappings,
                    onMappingChange = { key, valStr ->
                        editableMappings = editableMappings + (key to valStr)
                    }
                )
            }
        }
    }
}

@Composable
private fun CategoryCommandSection(
    categoryTitle: String,
    keys: List<Pair<String, String>>,
    mappings: Map<String, String>,
    onMappingChange: (String, String) -> Unit
) {
    val fieldShape = RoundedCornerShape(14.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = categoryTitle,
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2
        ) {
            keys.forEach { (actionKey, label) ->
                OutlinedTextField(
                    value = mappings[actionKey] ?: "",
                    onValueChange = { newVal ->
                        onMappingChange(actionKey, newVal)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(label, fontSize = 9.sp) },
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
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
