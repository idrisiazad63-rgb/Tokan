package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccessibleForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppStrings
import com.example.data.Business
import com.example.data.BusinessCategory
import com.example.data.BusinessService
import com.example.data.NotificationItem
import com.example.data.PaymentStatus
import com.example.data.PlatformSettings
import com.example.data.QueueStatus
import com.example.data.QueueToken
import com.example.data.QueueType
import com.example.data.Review
import com.example.data.TokenStatus
import com.example.data.UiState
import com.example.ui.components.BusinessCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MiniStat
import com.example.ui.components.QrCheckInDialog
import com.example.ui.components.QueueStatusBadge
import com.example.ui.components.TokenStatusBadge
import com.example.ui.components.WaitEstimateDisclaimer
import com.example.ui.components.categoryIcon
import com.example.ui.components.imageDrawableForKey
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.StarGold
import com.example.ui.theme.WaitAmber
import com.example.util.PdfReceiptHelper
import com.example.util.ShareHelper
import com.example.util.VoiceAnnouncer

@Composable
fun CustomerExploreScreen(
    strings: AppStrings,
    businessesState: UiState<List<Business>>,
    tokensState: UiState<List<QueueToken>>,
    platformSettings: PlatformSettings,
    favoriteIds: List<String>,
    selectedCategory: BusinessCategory?,
    searchQuery: String,
    favoritesOnly: Boolean,
    isAdminAccount: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (BusinessCategory?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenBusiness: (Business) -> Unit,
    onOpenMyTokens: () -> Unit,
    onSeedDemo: () -> Unit,
) {
    val activeToken = (tokensState as? UiState.Success)?.data
        ?.firstOrNull { it.statusEnum == TokenStatus.SERVING || it.statusEnum == TokenStatus.WAITING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Platform announcement banner
        if (platformSettings.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            platformSettings.announcementBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // Hero Banner Card
        item {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_smarttoken) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_smarttoken,
                    contentDescription = "SmartToken 360 digital waiting lounge",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE6041E49), Color(0x800B57D0), Color(0x22000000))
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(modifier = Modifier.align(Alignment.CenterStart)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LivePulseDot(color = Color(0xFF34D399))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (strings.isHindi) "लाइव डिजिटल कतार" else "LIVE DIGITAL QUEUES",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBAE6FD),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (strings.isHindi) "लाइन में न लगें,\nसीधे अपनी बारी पर पहुंचें।" else "Skip the line.\nArrive right on time.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Active Token Quick Strip
        if (activeToken != null) {
            item {
                Card(
                    onClick = onOpenMyTokens,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_token_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = activeToken.tokenCode,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeToken.businessName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${if (strings.isHindi) activeToken.statusEnum.labelHi else activeToken.statusEnum.labelEn} • Counter ${activeToken.counterNumber} • ~${activeToken.estimatedWaitMinutes} ${strings.minutesShort}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDBEAFE),
                            )
                        }
                        Icon(Icons.Rounded.QrCode2, contentDescription = strings.qrCheckIn, tint = Color.White)
                    }
                }
            }
        }

        // Search field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_business_input"),
            )
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null && !favoritesOnly,
                        onClick = {
                            onSelectCategory(null)
                            if (favoritesOnly) onToggleFavoritesOnly()
                        },
                        label = { Text(strings.allCategories) },
                    )
                }
                item {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = onToggleFavoritesOnly,
                        leadingIcon = {
                            Icon(
                                if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(strings.favoritesOnly) },
                    )
                }
                items(BusinessCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        leadingIcon = {
                            Icon(categoryIcon(cat), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(if (strings.isHindi) cat.labelHi else cat.labelEn) },
                    )
                }
            }
        }

        item {
            WaitEstimateDisclaimer(strings.waitDisclaimer)
        }

        // Business list
        when (businessesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Storefront,
                        title = "Could not load centers",
                        subtitle = businessesState.message,
                    )
                }
            }
            is UiState.Success -> {
                val filtered = businessesState.data.filter { biz ->
                    val matchesCategory = selectedCategory == null || biz.categoryEnum == selectedCategory
                    val matchesFav = !favoritesOnly || favoriteIds.contains(biz.id)
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        biz.name.lowercase().contains(q) ||
                        biz.city.lowercase().contains(q) ||
                        biz.area.lowercase().contains(q) ||
                        biz.categoryEnum.labelEn.lowercase().contains(q)
                    matchesCategory && matchesFav && matchesQuery
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Storefront,
                            title = strings.noBusinessesTitle,
                            subtitle = strings.noBusinessesHint,
                            actionLabel = if (isAdminAccount && businessesState.data.isEmpty()) strings.seedDemoData else null,
                            onAction = if (isAdminAccount && businessesState.data.isEmpty()) onSeedDemo else null,
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { biz ->
                        BusinessCard(
                            business = biz,
                            isFavorite = favoriteIds.contains(biz.id),
                            strings = strings,
                            onClick = { onOpenBusiness(biz) },
                            onToggleFavorite = { onToggleFavorite(biz.id) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun BusinessDetailScreen(
    business: Business,
    isFavorite: Boolean,
    servicesState: UiState<List<BusinessService>>,
    reviewsState: UiState<List<Review>>,
    strings: AppStrings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onBookToken: (
        service: BusinessService?,
        slotLabel: String,
        queueType: QueueType,
        paymentStatus: PaymentStatus,
        notes: String,
    ) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onSubmitReport: (reason: String) -> Unit,
) {
    BackHandler { onBack() }

    val slots = remember {
        listOf(
            "Today • Next Available",
            "Today • 11:00 AM",
            "Today • 12:30 PM",
            "Today • 3:00 PM",
            "Today • 5:30 PM",
            "Tomorrow • 10:00 AM",
        )
    }

    val services = (servicesState as? UiState.Success)?.data.orEmpty()
    var selectedServiceId by remember(services) { mutableStateOf(services.firstOrNull()?.id) }
    var selectedSlot by remember { mutableStateOf(slots.first()) }
    var selectedQueueType by remember { mutableStateOf(QueueType.NORMAL) }
    var selectedPayment by remember { mutableStateOf(PaymentStatus.PAY_AT_COUNTER) }
    var notes by remember { mutableStateOf("") }

    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val imgRes = imageDrawableForKey(business.imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(imgRes) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // Photo Hero Header with back & favorite buttons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            AsyncImage(
                model = imgRes,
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
                            listOf(Color(0x66000000), Color.Transparent, Color(0xCC041E49))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("detail_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Row {
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = strings.reportBusiness, tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFF5252) else Color.White,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                QueueStatusBadge(business.queueStatusEnum, strings.isHindi)
                Spacer(Modifier.height(6.dp))
                Text(business.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("${business.branchName} • ${business.area}, ${business.city}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBEAFE))
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (business.announcement.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(business.announcement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            // Live Queue Status Board
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MiniStat(
                        strings.currentServing,
                        if (business.currentTokenNumber > 0) business.formatTokenCode(business.currentTokenNumber) else "--",
                        LiveGreen,
                    )
                    MiniStat(strings.waitingAhead, "${business.waitingAheadCount}", BrandBlue)
                    MiniStat(strings.estWait, "~${business.estimatedNewWaitMinutes} ${strings.minutesShort}", WaitAmber)
                    MiniStat(strings.counters, "${business.countersCount}", MaterialTheme.colorScheme.tertiary)
                }
            }

            WaitEstimateDisclaimer(strings.waitDisclaimer)

            // Info row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(business.description.ifBlank { "Book digital tokens online to avoid standing in line." }, style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(business.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${business.openHours} • ${business.businessPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Services & Charges
            Text(strings.servicesAndCharges, style = MaterialTheme.typography.titleMedium)
            if (services.isEmpty()) {
                Text(
                    if (strings.isHindi) "सामान्य सेवा काउंटर उपलब्ध है।" else "General service desk available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    services.filter { it.active }.forEach { svc ->
                        val selected = selectedServiceId == svc.id || (selectedServiceId == null && svc == services.first())
                        Surface(
                            onClick = { selectedServiceId = svc.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = { selectedServiceId = svc.id })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(svc.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${svc.durationMinutes} ${strings.minutesShort}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (svc.priceInr > 0) "₹${svc.priceInr.toInt()}" else "Free",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Time Slot Selection
            Text(if (strings.isHindi) "उपलब्ध समय स्लॉट" else "Select Time Slot", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(slots) { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(slot) },
                    )
                }
            }

            // Priority Queue Option
            Text(strings.priorityQueueLabel, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedQueueType == QueueType.NORMAL,
                    onClick = { selectedQueueType = QueueType.NORMAL },
                    label = { Text(if (strings.isHindi) QueueType.NORMAL.labelHi else QueueType.NORMAL.labelEn) },
                )
                FilterChip(
                    selected = selectedQueueType == QueueType.SENIOR_ACCESSIBILITY,
                    onClick = { selectedQueueType = QueueType.SENIOR_ACCESSIBILITY },
                    leadingIcon = { Icon(Icons.Rounded.AccessibleForward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (strings.isHindi) QueueType.SENIOR_ACCESSIBILITY.labelHi else QueueType.SENIOR_ACCESSIBILITY.labelEn) },
                )
            }

            // Payment Option (honest pay-at-counter or clearly labeled demo mode)
            Text(if (strings.isHindi) "भुगतान विकल्प" else "Payment Option", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedPayment == PaymentStatus.PAY_AT_COUNTER,
                    onClick = { selectedPayment = PaymentStatus.PAY_AT_COUNTER },
                    label = { Text(strings.payAtCounter) },
                )
                FilterChip(
                    selected = selectedPayment == PaymentStatus.DEMO_PAID,
                    onClick = { selectedPayment = PaymentStatus.DEMO_PAID },
                    label = { Text(strings.demoOnlinePay) },
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(200) },
                label = { Text(if (strings.isHindi) "वैकल्पिक नोट (जैसे: व्हीलचेयर सहायता)" else "Optional note (e.g., wheelchair assistance)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            // Book Token CTA
            val canBook = business.queueStatusEnum == QueueStatus.OPEN && !isBusy
            Button(
                onClick = {
                    val chosen = services.firstOrNull { it.id == selectedServiceId } ?: services.firstOrNull()
                    onBookToken(chosen, selectedSlot, selectedQueueType, selectedPayment, notes)
                },
                enabled = canBook,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("confirm_book_token_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (business.queueStatusEnum == QueueStatus.OPEN) strings.bookToken else business.queueStatusEnum.labelEn,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Reviews Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${strings.reviews} (${String.format("%.1f", business.ratingAvg)} ★)",
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = { showReviewDialog = true }) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.writeReview)
                }
            }

            when (reviewsState) {
                is UiState.Success -> {
                    if (reviewsState.data.isEmpty()) {
                        Text(
                            if (strings.isHindi) "पहली समीक्षा लिखें।" else "Be the first to share your experience.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        reviewsState.data.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(rev.authorName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(strings.writeReview) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) StarGold else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(400) },
                        label = { Text(if (strings.isHindi) "आपका अनुभव" else "Your experience") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(rating, comment)
                    showReviewDialog = false
                }) {
                    Text(if (strings.isHindi) "सबमिट करें" else "Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text(strings.cancelBooking) }
            },
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.reportBusiness) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(500) },
                    label = { Text(if (strings.isHindi) "समस्या का विवरण लिखें" else "Describe the queue or service issue") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport(reason)
                        showReportDialog = false
                    },
                    enabled = reason.trim().length >= 5,
                ) {
                    Text(if (strings.isHindi) "भेजें" else "Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancelBooking) }
            },
        )
    }
}

@Composable
fun CustomerTokensScreen(
    strings: AppStrings,
    tokensState: UiState<List<QueueToken>>,
    businessesState: UiState<List<Business>>,
    voiceAnnouncer: VoiceAnnouncer,
    onCancelToken: (String) -> Unit,
    onRescheduleToken: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var qrToken by remember { mutableStateOf<QueueToken?>(null) }
    var rescheduleToken by remember { mutableStateOf<QueueToken?>(null) }

    val businessesMap = (businessesState as? UiState.Success)?.data?.associateBy { it.id }.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { WaitEstimateDisclaimer(strings.waitDisclaimer) }

        when (tokensState) {
            is UiState.Loading -> {
                item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }
            is UiState.Error -> {
                item { EmptyStateCard(Icons.Rounded.ConfirmationNumber, "Error", tokensState.message) }
            }
            is UiState.Success -> {
                val active = tokensState.data.filter { it.isActive }
                val history = tokensState.data.filterNot { it.isActive }

                if (tokensState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ConfirmationNumber,
                            title = strings.noActiveTokensTitle,
                            subtitle = strings.noActiveTokensHint,
                        )
                    }
                } else {
                    if (active.isNotEmpty()) {
                        item {
                            Text(strings.digitalWaitingRoom, style = MaterialTheme.typography.titleMedium)
                        }
                        items(active, key = { it.id }) { token ->
                            val liveBiz = businessesMap[token.businessId]
                            DigitalWaitingRoomCard(
                                token = token,
                                currentServing = liveBiz?.currentTokenNumber?.let { if (it > 0) liveBiz.formatTokenCode(it) else "--" } ?: "--",
                                strings = strings,
                                onQrClick = { qrToken = token },
                                onShareClick = { ShareHelper.shareTokenWithFamily(context, token, strings.isHindi) },
                                onPdfClick = { PdfReceiptHelper.printOrSavePdf(context, token) },
                                onAnnounceClick = { voiceAnnouncer.announceToken(token.tokenCode, token.counterNumber, strings.isHindi) },
                                onCancelClick = { onCancelToken(token.id) },
                                onRescheduleClick = { rescheduleToken = token },
                            )
                        }
                    }

                    if (history.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(strings.history, style = MaterialTheme.typography.titleMedium)
                        }
                        items(history, key = { it.id }) { token ->
                            HistoryTokenCard(
                                token = token,
                                strings = strings,
                                onPdfClick = { PdfReceiptHelper.printOrSavePdf(context, token) },
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    qrToken?.let { token ->
        QrCheckInDialog(token = token, strings = strings, onDismiss = { qrToken = null })
    }

    rescheduleToken?.let { token ->
        val slotOptions = listOf("Today • 1:00 PM", "Today • 4:00 PM", "Today • 6:30 PM", "Tomorrow • 10:00 AM")
        var picked by remember { mutableStateOf(slotOptions.first()) }
        AlertDialog(
            onDismissRequest = { rescheduleToken = null },
            title = { Text(strings.reschedule) },
            text = {
                Column {
                    slotOptions.forEach { slot ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { picked = slot }
                                .padding(vertical = 4.dp),
                        ) {
                            RadioButton(selected = picked == slot, onClick = { picked = slot })
                            Text(slot, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRescheduleToken(token.id, picked)
                    rescheduleToken = null
                }) { Text(if (strings.isHindi) "अपडेट करें" else "Update Slot") }
            },
            dismissButton = {
                TextButton(onClick = { rescheduleToken = null }) { Text(strings.cancelBooking) }
            },
        )
    }
}

@Composable
private fun DigitalWaitingRoomCard(
    token: QueueToken,
    currentServing: String,
    strings: AppStrings,
    onQrClick: () -> Unit,
    onShareClick: () -> Unit,
    onPdfClick: () -> Unit,
    onAnnounceClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRescheduleClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(token.businessName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${token.serviceName} • ${token.slotLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TokenStatusBadge(token.statusEnum, strings.isHindi)
            }

            // Big Ticket Highlight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(if (strings.isHindi) "आपका टोकन" else "YOUR TOKEN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(token.tokenCode, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Counter ${token.counterNumber} • ${if (strings.isHindi) token.queueTypeEnum.labelHi else token.queueTypeEnum.labelEn}", style = MaterialTheme.typography.bodySmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.currentServing, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(currentServing, style = MaterialTheme.typography.titleLarge, color = LiveGreen, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("${strings.estWait}: ~${token.estimatedWaitMinutes} ${strings.minutesShort}", style = MaterialTheme.typography.labelSmall, color = WaitAmber, fontWeight = FontWeight.Bold)
                }
            }

            // Action chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(onClick = onQrClick, modifier = Modifier.weight(1f).testTag("token_qr_button")) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("QR", maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onPdfClick, modifier = Modifier.weight(1f).testTag("token_pdf_button")) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onShareClick, modifier = Modifier.weight(1f).testTag("token_share_button")) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (strings.isHindi) "भेजें" else "Share", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onAnnounceClick) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.announceVoice)
                }
                if (token.statusEnum == TokenStatus.WAITING) {
                    Row {
                        TextButton(onClick = onRescheduleClick) { Text(strings.reschedule) }
                        TextButton(onClick = onCancelClick) {
                            Text(strings.cancelBooking, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTokenCard(
    token: QueueToken,
    strings: AppStrings,
    onPdfClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    token.tokenCode,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(token.businessName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${token.serviceName} • ${token.slotLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TokenStatusBadge(token.statusEnum, strings.isHindi)
            IconButton(onClick = onPdfClick) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = strings.downloadPdf, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun CustomerAlertsScreen(
    strings: AppStrings,
    notificationsState: UiState<List<NotificationItem>>,
    onMarkRead: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (notificationsState) {
            is UiState.Loading -> {
                item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }
            is UiState.Error -> {
                item { EmptyStateCard(Icons.Rounded.NotificationsNone, "Error", notificationsState.message) }
            }
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.NotificationsNone,
                            title = strings.tabAlerts,
                            subtitle = strings.emptyAlerts,
                        )
                    }
                } else {
                    items(notificationsState.data, key = { it.id }) { alert ->
                        Surface(
                            onClick = { if (!alert.read) onMarkRead(alert.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (alert.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (alert.read) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (alert.read) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (alert.read) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alert.title, style = MaterialTheme.typography.titleSmall)
                                    Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
