package com.example.vibronav.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.vibronav.R
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vibronav.ble.BleManager
import com.example.vibronav.core.TurnLogStore
import com.example.vibronav.ui.theme.CardGrey
import com.example.vibronav.ui.theme.CardGreyLight
import com.example.vibronav.ui.theme.CharcoalBlack
import com.example.vibronav.ui.theme.ConnectedGreen
import com.example.vibronav.ui.theme.DividerGrey
import com.example.vibronav.ui.theme.ElectricBlue
import com.example.vibronav.ui.theme.TealAccent
import com.example.vibronav.ui.theme.TextPrimary
import com.example.vibronav.ui.theme.TextSecondary
import com.example.vibronav.ui.theme.VibroGold
import com.example.vibronav.ui.theme.VibroNavTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Simple model for one wrist wearable. Wire these to BleManager later. */
data class WearableState(
    val connected: Boolean,
    val batteryPercent: Int,
)

/* ============================ App shell ============================ */

/**
 * Top-level app: a bottom bar with three tabs (Home, Log, Settings) and the
 * matching screen above it. Replaces the old single-screen dashboard.
 */
@Composable
fun VibroNavApp() {
    var tab by remember { mutableStateOf(0) }

    Scaffold(
        containerColor = CharcoalBlack,
        bottomBar = { VibroNavBottomBar(selected = tab, onSelect = { tab = it }) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (tab) {
                0 -> HomeScreen()
                1 -> LogScreen()
                else -> SettingsScreen()
            }
        }
    }
}

/* ============================== Home ============================== */

@Composable
private fun HomeScreen() {
    // TODO: replace these placeholders with live values from BleManager.
    // Both are disconnected right now, so the card renders faded/grey.
    // Live connection state from the BLE layer. Reading these observable flags
    // here makes the card recompose the moment a band connects or drops.
    val ble = BleManager.getInstance(LocalContext.current)
    val left = WearableState(connected = ble.leftConnected, batteryPercent = 0)
    val right = WearableState(connected = ble.rightConnected, batteryPercent = 0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        AppHeader()
        Spacer(Modifier.weight(0.8f))
        DeviceCard(left = left, right = right)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AppHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = VibroGold)) { append("Vibro") }
                withStyle(SpanStyle(color = ElectricBlue)) { append("Nav") }
            },
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Drive with Feeling",
            color = TealAccent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
        )
    }
}

/* ────────────────────────── Device card ────────────────────────── */

@Composable
private fun DeviceCard(left: WearableState, right: WearableState) {
    val connectedCount = listOf(left, right).count { it.connected }
    val anyConnected = connectedCount > 0

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardGrey,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$connectedCount OF 2 CONNECTED",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(22.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                WearableInfo(label = "L", state = left, modifier = Modifier.weight(1f))
                WearableInfo(label = "R", state = right, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))
            WatchConnectionRow(left = left, right = right)
            Spacer(Modifier.height(24.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(DividerGrey),
            )

            Spacer(Modifier.height(16.dp))
            StatusFooter(anyConnected = anyConnected)
        }
    }
}

@Composable
private fun WearableInfo(
    label: String,
    state: WearableState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Big L / R letter
        Text(
            text = label,
            color = if (state.connected) TextPrimary else TextSecondary,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (state.connected) Icons.Filled.CheckCircle else Icons.Filled.BluetoothDisabled,
                contentDescription = null,
                tint = if (state.connected) ConnectedGreen else TextSecondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (state.connected) "Connected" else "Not connected",
                color = if (state.connected) ConnectedGreen else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        // Battery only makes sense when there's actually a band reporting it.
        // The firmware doesn't send a battery level yet, so batteryPercent is 0
        // and this stays hidden — connected simply shows "Connected", no fake %.
        if (state.connected && state.batteryPercent > 0) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BatteryIndicator(percent = state.batteryPercent)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${state.batteryPercent}%",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/* ──────────────── Watches + connection signal ──────────────── */

@Composable
private fun WatchConnectionRow(left: WearableState, right: WearableState) {
    val active = left.connected || right.connected
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WatchGraphic(connected = left.connected)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .alpha(if (active) 1f else 0.55f),
            contentAlignment = Alignment.Center,
        ) {
            WavySignal(active = active)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CardGreyLight)
                    .border(
                        1.dp,
                        if (active) ElectricBlue.copy(alpha = 0.45f) else DividerGrey,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Bluetooth,
                    contentDescription = "Bluetooth link",
                    tint = if (active) ElectricBlue else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        WatchGraphic(connected = right.connected)
    }
}

/** A square smartwatch: bands top & bottom, body, dark screen with the buzz glyph. */
@Composable
private fun WatchGraphic(connected: Boolean) {
    val accent = if (connected) ElectricBlue else DividerGrey
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.alpha(if (connected) 1f else 0.55f),
    ) {
        WatchBand()
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CardGreyLight)
                .border(1.5.dp, accent, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CharcoalBlack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vibronav_signal),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alpha = if (connected) 1f else 0.5f,
                    // Full color when connected; desaturated (grey) when not.
                    colorFilter = if (connected) {
                        null
                    } else {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    },
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        WatchBand()
    }
}

@Composable
private fun WatchBand() {
    Box(
        Modifier
            .width(26.dp)
            .height(9.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(CardGreyLight),
    )
}

/** A blue (or grey) wave drawn between the two watches. */
@Composable
private fun WavySignal(active: Boolean) {
    val color = if (active) ElectricBlue else DividerGrey
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
    ) {
        val midY = size.height / 2f
        val amplitude = 9.dp.toPx()
        val segments = 4
        val segWidth = size.width / segments
        val path = Path().apply {
            moveTo(0f, midY)
            for (i in 0 until segments) {
                val startX = i * segWidth
                cubicTo(
                    startX + segWidth * 0.25f, midY - amplitude,
                    startX + segWidth * 0.75f, midY + amplitude,
                    startX + segWidth, midY,
                )
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/** Small custom battery glyph so we don't depend on a specific icon name. */
@Composable
private fun BatteryIndicator(percent: Int, modifier: Modifier = Modifier) {
    val fillColor = when {
        percent <= 15 -> Color(0xFFE5484D)
        percent <= 40 -> VibroGold
        else -> ConnectedGreen
    }
    Canvas(modifier = modifier.size(width = 24.dp, height = 13.dp)) {
        val stroke = 1.5.dp.toPx()
        val capWidth = size.width * 0.09f
        val bodyWidth = size.width - capWidth - 1.dp.toPx()

        drawRoundRect(
            color = TextSecondary,
            topLeft = Offset(0f, 0f),
            size = Size(bodyWidth, size.height),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = TextSecondary,
            topLeft = Offset(bodyWidth + 1.dp.toPx(), size.height * 0.28f),
            size = Size(capWidth, size.height * 0.44f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
        )
        val inset = stroke + 1.dp.toPx()
        val maxFill = bodyWidth - inset * 2
        val fillWidth = (maxFill * (percent.coerceIn(0, 100) / 100f)).coerceAtLeast(0f)
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(inset, inset),
            size = Size(fillWidth, size.height - inset * 2),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
        )
    }
}

@Composable
private fun StatusFooter(anyConnected: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Map Source: Google Maps",
            color = ElectricBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (anyConnected) "Haptic Status: Ready" else "Haptic Status: Standby",
            color = if (anyConnected) VibroGold else TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/* ============================== Log ============================== */

private val timeFormat = SimpleDateFormat("h:mm:ss a", Locale.getDefault())
private fun formatTime(ms: Long): String = timeFormat.format(Date(ms))

@Composable
private fun LogScreen() {
    val entries = TurnLogStore.entries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Turn Log", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text("Every detected turn and buzz", color = TextSecondary, fontSize = 13.sp)
            }
            if (entries.isNotEmpty()) {
                TextButton(onClick = { TurnLogStore.clear() }) {
                    Text("Clear", color = ElectricBlue, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        if (entries.isEmpty()) {
            EmptyLog()
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries) { entry -> LogRow(entry) }
            }
        }
    }
}

@Composable
private fun EmptyLog() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            tint = DividerGrey,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text("No turns logged yet", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Start navigating in Google Maps —\ndetected turns will appear here.",
            color = TextSecondary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun LogRow(entry: TurnLogStore.Entry) {
    val isLeft = entry.direction.equals("LEFT", ignoreCase = true)
    val dirColor = if (isLeft) VibroGold else ElectricBlue

    Surface(shape = RoundedCornerShape(14.dp), color = CardGrey, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CardGreyLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isLeft) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = dirColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLeft) "Turn left" else "Turn right",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.detail,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(formatTime(entry.timeMillis), color = TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (entry.buzzed) "Buzzed" else "No device",
                    color = if (entry.buzzed) ConnectedGreen else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/* ============================ Settings ============================ */

@Composable
private fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(28.dp))
        Text("Settings", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(18.dp))

        SettingRow(
            icon = Icons.Filled.Notifications,
            title = "Notification access",
            subtitle = "Required so VibroNav can read Maps turns",
        )
        Spacer(Modifier.height(10.dp))
        SettingRow(
            icon = Icons.Filled.Bluetooth,
            title = "Manage bands",
            subtitle = "Pair the left and right wearables",
        )
        Spacer(Modifier.height(10.dp))
        SettingRow(
            icon = Icons.Filled.Tune,
            title = "Buzz duration",
            subtitle = "250 ms",
        )
        Spacer(Modifier.height(10.dp))
        SettingRow(
            icon = Icons.Filled.Palette,
            title = "Title colors",
            subtitle = "Vibro gold · Nav electric blue",
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGrey,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { /* TODO: hook up each setting */ },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CardGreyLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/* ========================= Bottom navigation ========================= */

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
private fun VibroNavBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        NavItem("Home", Icons.Filled.Home),
        NavItem("Log", Icons.Filled.History),
        NavItem("Settings", Icons.Filled.Settings),
    )

    NavigationBar(containerColor = CardGrey) {
        items.forEachIndexed { index, item ->
            NavigationBarItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VibroGold,
                    selectedTextColor = VibroGold,
                    indicatorColor = CardGreyLight,
                    unselectedIconColor = ElectricBlue,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}

/* ============================== Preview ============================== */

@Preview(showSystemUi = true, showBackground = true, backgroundColor = 0xFF0D0E11)
@Composable
private fun VibroNavAppPreview() {
    VibroNavTheme {
        VibroNavApp()
    }
}