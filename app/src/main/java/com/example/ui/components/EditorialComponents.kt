package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.PastelBlue
import com.example.ui.theme.PastelOlive
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.WarmCreamBg
import com.example.ui.theme.WarmHairline
import com.example.util.WeekDayChip
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class EditorialNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun EditorialBottomDock(
    tabs: List<EditorialNavTab>,
    currentRoute: String?,
    onTabClick: (String) -> Unit,
    onCenterAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 4 tabs: [0, 1] left, [+] center, [2, 3] right
    val leftTabs = tabs.take(2)
    val rightTabs = tabs.drop(2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Dark floating capsule bar
        Surface(
            color = CharcoalInk,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftTabs.forEach { tab ->
                        DockIconItem(
                            tab = tab,
                            selected = currentRoute == tab.route,
                            onClick = { onTabClick(tab.route) }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(68.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightTabs.forEach { tab ->
                        DockIconItem(
                            tab = tab,
                            selected = currentRoute == tab.route,
                            onClick = { onTabClick(tab.route) }
                        )
                    }
                }
            }
        }

        // Raised Blush Pink '+' button with cream cutout halo
        Box(
            modifier = Modifier
                .offset(y = (-22).dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .padding(5.dp)
                .clip(CircleShape)
                .background(PastelPink)
                .clickable(onClick = onCenterAddClick)
                .testTag("center_quick_add_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Acceso rápido",
                tint = CharcoalInk,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun DockIconItem(
    tab: EditorialNavTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tab.testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) PastelPink else Color(0xFFD6D0C4),
                modifier = Modifier.size(23.dp)
            )
            Box(
                modifier = Modifier
                    .width(if (selected) 16.dp else 0.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(if (selected) PastelPink else Color.Transparent)
            )
        }
    }
}

@Composable
fun EditorialCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) iconTint else iconTint.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun WeekDayStrip(
    days: List<WeekDayChip>,
    selectedDateKey: String,
    loggedDates: Set<String>,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val isSelected = day.dateKey == selectedDateKey
            val hasLog = day.dateKey in loggedDates
            val pillBg = if (isSelected) CharcoalInk else Color.Transparent
            val primaryText = when {
                isSelected -> WarmCreamBg
                day.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                else -> MaterialTheme.colorScheme.onSurface
            }
            val secondaryText = when {
                isSelected -> WarmCreamBg.copy(alpha = 0.78f)
                day.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(pillBg)
                    .clickable(enabled = !day.isFuture) { onSelectDate(day.dateKey) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = day.weekdayShort,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText
                )
                Text(
                    text = day.dayNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = primaryText
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected && hasLog -> PastelPink
                                hasLog -> PastelOlive
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

@Composable
fun PastelHighlightsGrid(
    medValue: String,
    medSub: String,
    symptomValue: String,
    symptomSub: String,
    severityValue: String,
    severitySub: String,
    triggerValue: String,
    triggerSub: String,
    onMedicationClick: () -> Unit,
    onSymptomsClick: () -> Unit,
    onSeverityClick: () -> Unit,
    onTriggersClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Butter Yellow Cross Shape (Medication)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onMedicationClick)
                    .testTag("highlight_medication_shape"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val armThick = minOf(w, h) * 0.44f
                    val rad = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    // Vertical bar of cross
                    drawRoundRect(
                        color = PastelYellow,
                        topLeft = Offset((w - armThick) / 2f, 4.dp.toPx()),
                        size = Size(armThick, h - 8.dp.toPx()),
                        cornerRadius = rad
                    )
                    // Horizontal bar of cross
                    drawRoundRect(
                        color = PastelYellow,
                        topLeft = Offset(10.dp.toPx(), (h - armThick) / 2f),
                        size = Size(w - 20.dp.toPx(), armThick),
                        cornerRadius = rad
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = medValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = medSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = CharcoalInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Olive Sage Organic Clover Shape (Symptoms)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onSymptomsClick)
                    .testTag("highlight_symptoms_shape"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = minOf(size.width, size.height) * 0.28f
                    val d = r * 0.68f
                    drawCircle(color = PastelOlive, radius = r, center = Offset(cx - d, cy - d))
                    drawCircle(color = PastelOlive, radius = r, center = Offset(cx + d, cy - d))
                    drawCircle(color = PastelOlive, radius = r, center = Offset(cx - d, cy + d))
                    drawCircle(color = PastelOlive, radius = r, center = Offset(cx + d, cy + d))
                    drawCircle(color = PastelOlive, radius = r * 0.9f, center = Offset(cx, cy))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = symptomValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = symptomSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = CharcoalInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Blush Pink Heart/Organic Badge (Severity Level)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onSeverityClick)
                    .testTag("highlight_severity_shape"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val path = Path().apply {
                        moveTo(cx, h * 0.88f)
                        cubicTo(
                            w * 0.08f, h * 0.64f,
                            w * 0.12f, h * 0.14f,
                            cx, h * 0.30f
                        )
                        cubicTo(
                            w * 0.88f, h * 0.14f,
                            w * 0.92f, h * 0.64f,
                            cx, h * 0.88f
                        )
                        close()
                    }
                    drawPath(path = path, color = PastelPink)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp)
                ) {
                    Text(
                        text = severityValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = severitySub,
                        style = MaterialTheme.typography.labelSmall,
                        color = CharcoalInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Periwinkle Starburst Shape (Triggers / Monthly Streak)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(126.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onTriggersClick)
                    .testTag("highlight_triggers_shape"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = minOf(size.width, size.height) * 0.46f
                    val innerR = outerR * 0.72f
                    val points = 16
                    val path = Path()
                    for (i in 0 until points) {
                        val r = if (i % 2 == 0) outerR else innerR
                        val angle = (i * 2.0 * PI / points) - PI / 2.0
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path = path, color = PastelBlue)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = triggerValue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = triggerSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = CharcoalInk.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun QuickAddDarkDialog(
    onDismiss: () -> Unit,
    onLogToday: () -> Unit,
    onLogYesterday: () -> Unit,
    onViewMonthlySummary: () -> Unit,
    onOpenSettingsReminder: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = CharcoalInk,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Acción rápida",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmCreamBg,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    QuickAddRow(
                        icon = Icons.Filled.Spa,
                        circleColor = PastelOlive,
                        label = "Registrar alergia de hoy",
                        onClick = onLogToday
                    )
                    HorizontalDivider(color = Color(0xFF2D2B27))
                    QuickAddRow(
                        icon = Icons.Filled.Medication,
                        circleColor = PastelYellow,
                        label = "Anotar registro de ayer",
                        onClick = onLogYesterday
                    )
                    HorizontalDivider(color = Color(0xFF2D2B27))
                    QuickAddRow(
                        icon = Icons.Filled.BarChart,
                        circleColor = PastelPink,
                        label = "Ver resumen y exportar PDF",
                        onClick = onViewMonthlySummary
                    )
                    HorizontalDivider(color = Color(0xFF2D2B27))
                    QuickAddRow(
                        icon = Icons.Filled.EditCalendar,
                        circleColor = PastelBlue,
                        label = "Configurar aviso diario",
                        onClick = onOpenSettingsReminder
                    )
                }
            }

            // Signature pink circular close button overlapping bottom edge
            Box(
                modifier = Modifier
                    .offset(y = (-20).dp)
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(PastelPink)
                    .border(2.dp, CharcoalInk, CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("quick_add_close_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar menú rápido",
                    tint = CharcoalInk,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAddRow(
    icon: ImageVector,
    circleColor: Color,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CharcoalInk,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = WarmCreamBg
        )
    }
}
