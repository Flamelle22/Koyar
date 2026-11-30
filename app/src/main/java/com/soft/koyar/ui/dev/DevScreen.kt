package com.soft.koyar.ui.dev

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soft.koyar.data.bluetooth.BluetoothManager
import com.soft.koyar.ui.components.NeonButton
import com.soft.koyar.ui.components.NeonCard
import com.soft.koyar.ui.theme.LocalKoyarColors
import com.soft.koyar.ui.viewmodel.MainViewModel

/**
 * Dev Screen (`DevScreen.kt`) in Dark Smoked Frosted Glass style.
 */
@Composable
fun DevScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeColors = LocalKoyarColors.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Enforce Portrait mode for Dev screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { }
    }

    val savedMacAddress by viewModel.macAddress.collectAsState()
    val savedAutoConnect by viewModel.autoConnect.collectAsState()
    val logs by viewModel.logs.collectAsState()

    val isScanning by viewModel.isScanning.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()

    var inputMac by remember { mutableStateOf("") }
    var autoConnectEnabled by remember { mutableStateOf(false) }

    var showDevicePicker by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) }
    var customCommandText by remember { mutableStateOf("") }

    val bondedDevices = remember(showDevicePicker, activeTab) {
        if (showDevicePicker) viewModel.getBondedDevices() else emptyList()
    }

    val logListState = rememberLazyListState()

    LaunchedEffect(savedMacAddress, savedAutoConnect) {
        if (inputMac.isEmpty() && savedMacAddress.isNotEmpty()) {
            inputMac = savedMacAddress
        }
        autoConnectEnabled = savedAutoConnect
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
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
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = null,
                tint = themeColors.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = "DEV & SERIAL TERMINAL",
                color = themeColors.textPrimary,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        NeonCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "ESP32 MAC ADDRESS CONFIGURATION",
                    color = themeColors.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputMac,
                        onValueChange = { inputMac = it.take(17) },
                        modifier = Modifier.weight(1f),
                        label = { Text("MAC Address", fontSize = 11.sp) },
                        placeholder = { Text("00:11:22:33:44:55", fontSize = 12.sp) },
                        textStyle = TextStyle(
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xCC0E0E14),
                            unfocusedContainerColor = Color(0xCC0E0E14),
                            focusedBorderColor = Color(0x99FFFFFF),
                            unfocusedBorderColor = Color(0x66FFFFFF),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )

                    NeonButton(
                        text = "UPDATE",
                        onClick = {
                            keyboardController?.hide()
                            val formattedMac = BluetoothManager.normalizeMacAddress(inputMac)
                            inputMac = formattedMac
                            viewModel.saveSettings(formattedMac, autoConnectEnabled)
                            viewModel.connect(formattedMac)
                        },
                        isFilled = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonButton(
                        text = if (showDevicePicker) "HIDE SCANNER" else "SCAN BLE DEVICES",
                        icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                        onClick = {
                            showDevicePicker = !showDevicePicker
                            if (showDevicePicker) {
                                activeTab = 0
                                viewModel.startBleScan()
                            } else {
                                viewModel.stopBleScan()
                            }
                        },
                        isFilled = false
                    )
                }

                if (showDevicePicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xEE161622), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeonButton(
                                    text = if (isScanning) "SCANNING..." else "SCAN BLE",
                                    icon = Icons.Rounded.Refresh,
                                    onClick = {
                                        activeTab = 0
                                        viewModel.startBleScan()
                                    },
                                    isFilled = activeTab == 0
                                )

                                NeonButton(
                                    text = "PAIRED DEVICES",
                                    icon = Icons.Rounded.Devices,
                                    onClick = {
                                        activeTab = 1
                                        viewModel.stopBleScan()
                                    },
                                    isFilled = activeTab == 1
                                )
                            }

                            if (isScanning && activeTab == 0) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = themeColors.primary,
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        val currentList = if (activeTab == 0) discoveredDevices else bondedDevices

                        if (currentList.isEmpty()) {
                            Text(
                                text = if (activeTab == 0) {
                                    if (isScanning) "> Scanning for BLE devices..." else "> No BLE devices found. Click SCAN BLE."
                                } else {
                                    "> No paired Bluetooth devices found on phone."
                                },
                                color = themeColors.textSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 160.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                currentList.forEach { dev ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xEE121216), RoundedCornerShape(10.dp))
                                            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(10.dp))
                                            .clickable {
                                                val formatted = BluetoothManager.normalizeMacAddress(dev.address)
                                                inputMac = formatted
                                                viewModel.saveSettings(formatted, autoConnectEnabled)
                                                viewModel.stopBleScan()
                                                viewModel.connect(formatted)
                                                showDevicePicker = false
                                            }
                                            .padding(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(text = dev.name, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                                Text(text = dev.address, color = themeColors.textSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            }
                                            Text(text = "CONNECT >", color = themeColors.primary, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AUTO CONNECT ON STARTUP",
                        color = themeColors.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Switch(
                        checked = autoConnectEnabled,
                        onCheckedChange = { checked ->
                            autoConnectEnabled = checked
                            viewModel.saveSettings(inputMac, checked)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = themeColors.onPrimary,
                            checkedTrackColor = themeColors.primary
                        )
                    )
                }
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
                        text = "TX/RX Serial History Logs",
                        color = themeColors.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = { viewModel.clearLogs() },
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear Logs",
                            tint = themeColors.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Color(0xEE0E0E14), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
                        .padding(8.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text(
                            text = "> Ready for incoming/outgoing serial packet logs...",
                            color = themeColors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        LazyColumn(
                            state = logListState,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(logs) { log ->
                                val prefix = if (log.isIncoming) "RX" else "TX"
                                Text(
                                    text = "[${log.formattedTime}] $prefix: ${log.text}",
                                    color = if (log.isIncoming) themeColors.primary else Color.White,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customCommandText,
                        onValueChange = { customCommandText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Raw BLE command...", fontSize = 11.sp) },
                        textStyle = TextStyle(
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (customCommandText.isNotBlank()) {
                                viewModel.sendCustomCommand(customCommandText)
                                customCommandText = ""
                                keyboardController?.hide()
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xCC0E0E14),
                            unfocusedContainerColor = Color(0xCC0E0E14),
                            focusedBorderColor = Color(0x99FFFFFF),
                            unfocusedBorderColor = Color(0x66FFFFFF),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )

                    NeonButton(
                        text = "SEND",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        onClick = {
                            if (customCommandText.isNotBlank()) {
                                viewModel.sendCustomCommand(customCommandText)
                                customCommandText = ""
                                keyboardController?.hide()
                            }
                        },
                        isFilled = true
                    )
                }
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
