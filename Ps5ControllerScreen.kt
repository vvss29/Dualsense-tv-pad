package com.example.ps5tvgamepad

import android.bluetooth.BluetoothDevice
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun Ps5ControllerScreen(hidManager: GamepadHidManager) {
    val connectionState by hidManager.connectionState.collectAsState()
    val deviceName by hidManager.connectedDeviceName.collectAsState()
    var showDevicePicker by remember { mutableStateOf(false) }
    var pairedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }

    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF0E1117), Color(0xFF171C26), Color(0xFF0B0E14))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // TOP BAR: L2 / L1 / BACK  ---  TV Status Pill  ---  VOL- / VOL+ / MUTE / R1 / R2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TriggerButton("L2", 62.dp, 42.dp) { hidManager.setButton(GamepadHidManager.BTN_L2, it) }
                    TriggerButton("L1", 62.dp, 42.dp) { hidManager.setButton(GamepadHidManager.BTN_L1, it) }
                    TvUtilityButton(
                        label = "← BACK",
                        width = 76.dp,
                        height = 42.dp,
                        borderColor = Color(0xFFF59E0B),
                        textColor = Color(0xFFFBBF24)
                    ) { hidManager.setMediaButton(GamepadHidManager.TV_BACK, it) }
                }

                // Connection Status Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF1F2633),
                    modifier = Modifier
                        .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(50))
                        .clickable {
                            pairedDevices = hidManager.getPairedDevices()
                            showDevicePicker = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (connectionState == "Connected") Color(0xFF22C55E) else Color(0xFFF59E0B))
                        )
                        Text(
                            text = deviceName?.let { "$it • $connectionState" } ?: "Connect TV ($connectionState)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvUtilityButton("VOL -", 56.dp, 42.dp) { hidManager.setMediaButton(GamepadHidManager.TV_VOL_DOWN, it) }
                    TvUtilityButton("VOL +", 56.dp, 42.dp) { hidManager.setMediaButton(GamepadHidManager.TV_VOL_UP, it) }
                    TvUtilityButton("MUTE", 54.dp, 42.dp) { hidManager.setMediaButton(GamepadHidManager.TV_MUTE, it) }
                    TriggerButton("R1", 62.dp, 42.dp) { hidManager.setButton(GamepadHidManager.BTN_R1, it) }
                    TriggerButton("R2", 62.dp, 42.dp) { hidManager.setButton(GamepadHidManager.BTN_R2, it) }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // MAIN CONTROLLER BODY
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT ZONE: D-Pad with Center OK + Left Analog Stick
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DpadCluster(
                        onHatChange = { hat -> hidManager.setDpad(hat) },
                        onOkChange = { pressed -> hidManager.setButton(GamepadHidManager.BTN_CROSS_A, pressed) }
                    )
                    AnalogStick(label = "L3", size = 112.dp) { x, y ->
                        hidManager.setLeftStick(x, y)
                    }
                }

                // CENTER ZONE: Create / PS / Options + Right Analog Stick
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallPillButton("CREATE") { hidManager.setButton(GamepadHidManager.BTN_CREATE, it) }
                        PsHomeButton { hidManager.setButton(GamepadHidManager.BTN_PS_HOME, it) }
                        SmallPillButton("OPTIONS") { hidManager.setButton(GamepadHidManager.BTN_OPTIONS, it) }
                    }

                    AnalogStick(label = "R3", size = 112.dp) { x, y ->
                        hidManager.setRightStick(x, y)
                    }
                }

                // RIGHT ZONE: PlayStation Face Buttons
                PlayStationFaceCluster(
                    onTriangle = { hidManager.setButton(GamepadHidManager.BTN_TRIANGLE_Y, it) },
                    onCircle   = { hidManager.setButton(GamepadHidManager.BTN_CIRCLE_B, it) },
                    onCross    = { hidManager.setButton(GamepadHidManager.BTN_CROSS_A, it) },
                    onSquare   = { hidManager.setButton(GamepadHidManager.BTN_SQUARE_X, it) }
                )
            }
        }

        if (showDevicePicker) {
            AlertDialog(
                onDismissRequest = { showDevicePicker = false },
                title = { Text("Select Paired TV") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pairedDevices.isEmpty()) {
                            Text("No paired Bluetooth devices found. Pair your phone with your TV in Android Bluetooth settings first.")
                        } else {
                            pairedDevices.forEach { device ->
                                TextButton(
                                    onClick = {
                                        hidManager.connectToHost(device)
                                        showDevicePicker = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(device.name ?: device.address)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDevicePicker = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun TriggerButton(label: String, width: Dp, height: Dp, onStateChange: (Boolean) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) Color(0xFF3B82F6) else Color(0xFF1E2532))
            .border(1.5.dp, if (pressed) Color(0xFF93C5FD) else Color(0xFF334155), RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            if (isDown) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun TvUtilityButton(
    label: String,
    width: Dp,
    height: Dp,
    borderColor: Color = Color(0xFF475569),
    textColor: Color = Color(0xFFE2E8F0),
    onStateChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) borderColor.copy(alpha = 0.35f) else Color(0xFF1A202C))
            .border(1.5.dp, if (pressed) Color.White else borderColor, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            if (isDown) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
private fun PlayStationFaceCluster(
    onTriangle: (Boolean) -> Unit,
    onCircle: (Boolean) -> Unit,
    onCross: (Boolean) -> Unit,
    onSquare: (Boolean) -> Unit
) {
    Box(modifier = Modifier.size(164.dp)) {
        PsActionButton("△", Color(0xFF2DD4BF), Modifier.align(Alignment.TopCenter), onTriangle)
        PsActionButton("○", Color(0xFFF87171), Modifier.align(Alignment.CenterEnd), onCircle)
        PsActionButton("✕", Color(0xFF60A5FA), Modifier.align(Alignment.BottomCenter), onCross)
        PsActionButton("□", Color(0xFFF472B6), Modifier.align(Alignment.CenterStart), onSquare)
    }
}

@Composable
private fun PsActionButton(
    symbol: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onStateChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (pressed) accentColor.copy(alpha = 0.35f) else Color(0xFF1A202C))
            .border(2.dp, if (pressed) accentColor else accentColor.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            if (isDown) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text(symbol, color = accentColor, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DpadCluster(onHatChange: (Int) -> Unit, onOkChange: (Boolean) -> Unit) {
    Box(modifier = Modifier.size(152.dp)) {
        DpadKey("▲", Modifier.align(Alignment.TopCenter)) { onHatChange(if (it) 0 else 8) }
        DpadKey("▶", Modifier.align(Alignment.CenterEnd)) { onHatChange(if (it) 2 else 8) }
        DpadKey("▼", Modifier.align(Alignment.BottomCenter)) { onHatChange(if (it) 4 else 8) }
        DpadKey("◀", Modifier.align(Alignment.CenterStart)) { onHatChange(if (it) 6 else 8) }
        DpadCenterOkKey(Modifier.align(Alignment.Center), onOkChange)
    }
}

@Composable
private fun DpadCenterOkKey(modifier: Modifier = Modifier, onStateChange: (Boolean) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (pressed) Color(0xFFF59E0B) else Color(0xFF1A202C))
            .border(1.8.dp, if (pressed) Color.White else Color(0xFFF59E0B), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            if (isDown) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text("OK", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun DpadKey(arrow: String, modifier: Modifier = Modifier, onStateChange: (Boolean) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) Color(0xFF3B82F6) else Color(0xFF1E2532))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            if (isDown) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text(arrow, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
private fun AnalogStick(label: String, size: Dp, onMove: (Float, Float) -> Unit) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF131822))
            .border(2.dp, Color(0xFF2D3748), CircleShape)
            .pointerInput(Unit) {
                val maxRadius = (this.size.width / 2f) * 0.65f
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val candidate = knobOffset + dragAmount
                    val dist = hypot(candidate.x, candidate.y)
                    knobOffset = if (dist <= maxRadius) {
                        candidate
                    } else {
                        val angle = atan2(candidate.y, candidate.x)
                        Offset(cos(angle) * maxRadius, sin(angle) * maxRadius)
                    }
                    onMove(knobOffset.x / maxRadius, knobOffset.y / maxRadius)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFF3B82F6).copy(alpha = 0.25f),
                radius = this.size.minDimension * 0.26f,
                center = center + knobOffset
            )
            drawCircle(
                color = Color(0xFF60A5FA),
                radius = this.size.minDimension * 0.22f,
                center = center + knobOffset
            )
        }
        if (knobOffset == Offset.Zero) {
            Text(label, color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SmallPillButton(label: String, onStateChange: (Boolean) -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (pressed) Color(0xFF3B82F6) else Color(0xFF1E2532))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text(label, color = Color(0xFFCBD5E1), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PsHomeButton(onStateChange: (Boolean) -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (pressed) Color(0xFF2563EB) else Color(0xFF1E2532))
            .border(1.5.dp, Color(0xFF60A5FA), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val isDown = event.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            onStateChange(isDown)
                        }
                    }
                }
            }
    ) {
        Text("PS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}
