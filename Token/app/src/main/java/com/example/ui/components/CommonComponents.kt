package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppStrings
import com.example.data.ApprovalStatus
import com.example.data.Business
import com.example.data.BusinessCategory
import com.example.data.QueueStatus
import com.example.data.QueueToken
import com.example.data.TokenStatus
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AlertRedOnContainer
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.LiveGreenContainer
import com.example.ui.theme.LiveGreenOnContainer
import com.example.ui.theme.PriorityIndigo
import com.example.ui.theme.PriorityIndigoContainer
import com.example.ui.theme.PriorityIndigoOnContainer
import com.example.ui.theme.StarGold
import com.example.ui.theme.WaitAmber
import com.example.ui.theme.WaitAmberContainer
import com.example.ui.theme.WaitAmberOnContainer
import com.example.util.QrCodeGenerator

fun categoryIcon(category: BusinessCategory): ImageVector = when (category) {
    BusinessCategory.HOSPITAL -> Icons.Rounded.LocalHospital
    BusinessCategory.DOCTOR -> Icons.Rounded.MedicalServices
    BusinessCategory.PHARMACY -> Icons.Rounded.LocalPharmacy
    BusinessCategory.BANK -> Icons.Rounded.AccountBalance
    BusinessCategory.SALON -> Icons.Rounded.ContentCut
    BusinessCategory.RESTAURANT -> Icons.Rounded.Restaurant
    BusinessCategory.GOVERNMENT -> Icons.Rounded.Business
    BusinessCategory.LAB -> Icons.Rounded.Biotech
    BusinessCategory.VEHICLE -> Icons.Rounded.DirectionsCar
    BusinessCategory.MOBILE_REPAIR -> Icons.Rounded.PhoneAndroid
    BusinessCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    BusinessCategory.OTHER -> Icons.Rounded.Build
}

fun imageDrawableForKey(key: String): Int = when (key) {
    "hospital" -> R.drawable.img_cat_hospital
    "bank" -> R.drawable.img_cat_bank
    "salon" -> R.drawable.img_cat_salon
    else -> R.drawable.img_hero_smarttoken
}

@Composable
fun LivePulseDot(color: Color = LiveGreen, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha",
    )
    Box(
        modifier = modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
fun QueueStatusBadge(status: QueueStatus, isHindi: Boolean) {
    val (bg, fg, label) = when (status) {
        QueueStatus.OPEN -> Triple(LiveGreenContainer, LiveGreenOnContainer, if (isHindi) status.labelHi else status.labelEn)
        QueueStatus.PAUSED -> Triple(WaitAmberContainer, WaitAmberOnContainer, if (isHindi) status.labelHi else status.labelEn)
        QueueStatus.CLOSED_EMERGENCY, QueueStatus.HOLIDAY -> Triple(AlertRedContainer, AlertRedOnContainer, if (isHindi) status.labelHi else status.labelEn)
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (status == QueueStatus.OPEN) {
                LivePulseDot(color = LiveGreen)
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TokenStatusBadge(status: TokenStatus, isHindi: Boolean) {
    val (bg, fg) = when (status) {
        TokenStatus.SERVING -> LiveGreenContainer to LiveGreenOnContainer
        TokenStatus.WAITING -> PriorityIndigoContainer to PriorityIndigoOnContainer
        TokenStatus.SKIPPED -> WaitAmberContainer to WaitAmberOnContainer
        TokenStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        TokenStatus.CANCELLED -> AlertRedContainer to AlertRedOnContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = if (isHindi) status.labelHi else status.labelEn,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun ApprovalBadge(status: ApprovalStatus, isHindi: Boolean) {
    val (bg, fg) = when (status) {
        ApprovalStatus.APPROVED -> LiveGreenContainer to LiveGreenOnContainer
        ApprovalStatus.PENDING -> WaitAmberContainer to WaitAmberOnContainer
        ApprovalStatus.REJECTED, ApprovalStatus.SUSPENDED -> AlertRedContainer to AlertRedOnContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = if (isHindi) status.labelHi else status.labelEn,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun BusinessCard(
    business: Business,
    isFavorite: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val resId = imageDrawableForKey(business.imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                AsyncImage(
                    model = resId,
                    contentDescription = business.name,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x33000000), Color.Transparent, Color(0xAA041E49))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QueueStatusBadge(business.queueStatusEnum, strings.isHindi)
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite ${business.name}",
                            tint = if (isFavorite) Color(0xFFFF5252) else Color.White,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = categoryIcon(business.categoryEnum),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.isHindi) business.categoryEnum.labelHi else business.categoryEnum.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format("%.1f", business.ratingAvg),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = business.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (business.approvalStatusEnum == ApprovalStatus.APPROVED) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = strings.verifiedBadge,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${business.area}, ${business.city} • ${business.openHours}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(12.dp))

                // Live Queue Snapshot Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniStat(
                        label = strings.currentServing,
                        value = if (business.currentTokenNumber > 0) business.formatTokenCode(business.currentTokenNumber) else "--",
                        accent = LiveGreen,
                    )
                    MiniStat(
                        label = strings.waitingAhead,
                        value = "${business.waitingAheadCount}",
                        accent = MaterialTheme.colorScheme.primary,
                    )
                    MiniStat(
                        label = strings.estWait,
                        value = "~${business.estimatedNewWaitMinutes} ${strings.minutesShort}",
                        accent = WaitAmber,
                    )
                }
            }
        }
    }
}

@Composable
fun MiniStat(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun WaitEstimateDisclaimer(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun QrCheckInDialog(
    token: QueueToken,
    strings: AppStrings,
    onDismiss: () -> Unit,
) {
    val qrBitmap = remember(token.id, token.tokenCode) {
        QrCodeGenerator.generateBitmap(
            payload = "SMARTTOKEN360|${token.id}|${token.tokenCode}|${token.businessId}|C${token.counterNumber}",
            sizePx = 560,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(strings.qrCheckIn, style = MaterialTheme.typography.titleLarge)
                Text(token.businessName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(220.dp),
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR Check-in code for token ${token.tokenCode}",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = token.tokenCode,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${token.serviceName} • Counter ${token.counterNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = token.slotLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (strings.isHindi) "बंद करें" else "Close")
            }
        },
    )
}

@Composable
fun QueueAnalyticsBarChart(
    completed: Int,
    waiting: Int,
    serving: Int,
    skipped: Int,
    cancelled: Int,
    isHindi: Boolean,
) {
    val entries = listOf(
        Triple(if (isHindi) "पूर्ण" else "Done", completed, LiveGreen),
        Triple(if (isHindi) "प्रतीक्षा" else "Wait", waiting, PriorityIndigo),
        Triple(if (isHindi) "चल रहा" else "Live", serving, BrandBlue),
        Triple(if (isHindi) "छूटा" else "Skip", skipped, WaitAmber),
        Triple(if (isHindi) "रद्द" else "Cancel", cancelled, AlertRed),
    )
    val maxVal = (entries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isHindi) "कतार स्थिति वितरण" else "Queue Distribution Snapshot",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val barCount = entries.size
                val slotW = size.width / barCount
                val barW = slotW * 0.52f
                entries.forEachIndexed { idx, (_, value, color) ->
                    val ratio = value.toFloat() / maxVal.toFloat()
                    val h = (size.height - 16f) * ratio.coerceAtLeast(0.06f)
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = size.height - h
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                entries.forEach { (label, value, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("$value", style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
