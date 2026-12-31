package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.Business
import com.example.data.BusinessCategory
import com.example.data.BusinessService
import com.example.data.QueueStatus
import com.example.data.QueueToken
import com.example.data.QueueType
import com.example.data.StaffMember
import com.example.data.TokenStatus
import com.example.data.UiState
import com.example.ui.components.ApprovalBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.MiniStat
import com.example.ui.components.QueueAnalyticsBarChart
import com.example.ui.components.QueueStatusBadge
import com.example.ui.components.TokenStatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.WaitAmber
import com.example.util.VoiceAnnouncer

@Composable
fun BusinessOwnerDashboardScreen(
    tabIndex: Int, // 0 = Live Queue, 1 = Manage Services/Staff, 2 = Analytics & Settings
    strings: AppStrings,
    ownedBusinessesState: UiState<List<Business>>,
    activeBusinessId: String?,
    ownerTokensState: UiState<List<QueueToken>>,
    servicesState: UiState<List<BusinessService>>,
    staffState: UiState<List<StaffMember>>,
    isAdminAccount: Boolean,
    voiceAnnouncer: VoiceAnnouncer,
    onSelectBusiness: (String) -> Unit,
    onRegisterBusiness: (
        name: String,
        category: BusinessCategory,
        city: String,
        area: String,
        address: String,
        phone: String,
        openHours: String,
        description: String,
        branchName: String,
        dailyLimit: Long,
        avgMinutes: Long,
        counters: Long,
    ) -> Unit,
    onSeedDemo: () -> Unit,
    onCallNext: (Business, List<QueueToken>, (QueueToken) -> Unit) -> Unit,
    onUpdateToken: (String, QueueToken, TokenStatus) -> Unit,
    onAddWalkIn: (Business, String, QueueType) -> Unit,
    onUpdateQueueStatus: (String, QueueStatus) -> Unit,
    onUpdateSettings: (String, String, Long, Long, Long, String) -> Unit,
    onAddService: (String, String, Long, Double) -> Unit,
    onDeleteService: (String, String) -> Unit,
    onAddStaff: (String, String, String, Long) -> Unit,
) {
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showWalkInDialog by remember { mutableStateOf(false) }

    when (ownedBusinessesState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(Icons.Rounded.Storefront, "Error", ownedBusinessesState.message)
            }
        }
        is UiState.Success -> {
            val businesses = ownedBusinessesState.data
            if (businesses.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Storefront,
                        title = if (strings.isHindi) "अपना पहला व्यवसाय जोड़ें" else "Launch Your Digital Queue",
                        subtitle = if (strings.isHindi) "अपनी दुकान, क्लिनिक, सैलून या बैंक को पंजीकृत करें और लाइव टोकन प्रबंधित करें।" else "Register your clinic, salon, pharmacy, or branch to manage live tokens and counters.",
                        actionLabel = strings.registerBusiness,
                        onAction = { showRegisterDialog = true },
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSeedDemo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("seed_demo_owner_button"),
                    ) {
                        Text(strings.seedDemoData)
                    }
                }
            } else {
                val activeBiz = businesses.firstOrNull { it.id == activeBusinessId } ?: businesses.first()
                if (activeBusinessId != activeBiz.id) {
                    onSelectBusiness(activeBiz.id)
                }
                val bizTokens = (ownerTokensState as? UiState.Success)?.data
                    ?.filter { it.businessId == activeBiz.id }.orEmpty()

                Column(modifier = Modifier.fillMaxSize()) {
                    // Branch / Business Switcher
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(businesses, key = { it.id }) { biz ->
                            FilterChip(
                                selected = biz.id == activeBiz.id,
                                onClick = { onSelectBusiness(biz.id) },
                                label = { Text(biz.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                        item {
                            OutlinedButton(
                                onClick = { showRegisterDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (strings.isHindi) "नया जोड़ें" else "New Branch")
                            }
                        }
                    }

                    when (tabIndex) {
                        0 -> OwnerQueueTab(
                            business = activeBiz,
                            tokens = bizTokens,
                            strings = strings,
                            voiceAnnouncer = voiceAnnouncer,
                            onCallNext = {
                                onCallNext(activeBiz, bizTokens) { called ->
                                    voiceAnnouncer.announceToken(called.tokenCode, called.counterNumber, strings.isHindi)
                                }
                            },
                            onUpdateToken = { tok, status -> onUpdateToken(activeBiz.id, tok, status) },
                            onUpdateQueueStatus = { status -> onUpdateQueueStatus(activeBiz.id, status) },
                            onOpenWalkIn = { showWalkInDialog = true },
                        )
                        1 -> OwnerManageTab(
                            business = activeBiz,
                            services = (servicesState as? UiState.Success)?.data.orEmpty(),
                            staff = (staffState as? UiState.Success)?.data.orEmpty(),
                            strings = strings,
                            onAddService = { n, d, p -> onAddService(activeBiz.id, n, d, p) },
                            onDeleteService = { svcId -> onDeleteService(activeBiz.id, svcId) },
                            onAddStaff = { n, r, c -> onAddStaff(activeBiz.id, n, r, c) },
                        )
                        else -> OwnerAnalyticsTab(
                            business = activeBiz,
                            tokens = bizTokens,
                            strings = strings,
                            isAdminAccount = isAdminAccount,
                            onSeedDemo = onSeedDemo,
                            onSaveSettings = { ann, limit, avg, counters, hours ->
                                onUpdateSettings(activeBiz.id, ann, limit, avg, counters, hours)
                            },
                        )
                    }
                }

                if (showWalkInDialog) {
                    var guestName by remember { mutableStateOf("") }
                    var qType by remember { mutableStateOf(QueueType.WALK_IN) }
                    AlertDialog(
                        onDismissRequest = { showWalkInDialog = false },
                        title = { Text(strings.addWalkIn) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = guestName,
                                    onValueChange = { guestName = it.take(60) },
                                    label = { Text(if (strings.isHindi) "ग्राहक का नाम" else "Guest Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = qType == QueueType.WALK_IN,
                                        onClick = { qType = QueueType.WALK_IN },
                                        label = { Text(QueueType.WALK_IN.labelEn) },
                                    )
                                    FilterChip(
                                        selected = qType == QueueType.EMERGENCY,
                                        onClick = { qType = QueueType.EMERGENCY },
                                        label = { Text(QueueType.EMERGENCY.labelEn) },
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                onAddWalkIn(activeBiz, guestName, qType)
                                showWalkInDialog = false
                            }) { Text(if (strings.isHindi) "टोकन जारी करें" else "Issue Token") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showWalkInDialog = false }) { Text(strings.cancelBooking) }
                        },
                    )
                }
            }
        }
    }

    if (showRegisterDialog) {
        RegisterBusinessDialog(
            strings = strings,
            onDismiss = { showRegisterDialog = false },
            onRegister = { name, cat, city, area, addr, phone, hours, desc, branch, limit, avg, counters ->
                onRegisterBusiness(name, cat, city, area, addr, phone, hours, desc, branch, limit, avg, counters)
                showRegisterDialog = false
            },
        )
    }
}

@Composable
private fun OwnerQueueTab(
    business: Business,
    tokens: List<QueueToken>,
    strings: AppStrings,
    voiceAnnouncer: VoiceAnnouncer,
    onCallNext: () -> Unit,
    onUpdateToken: (QueueToken, TokenStatus) -> Unit,
    onUpdateQueueStatus: (QueueStatus) -> Unit,
    onOpenWalkIn: () -> Unit,
) {
    val serving = tokens.firstOrNull { it.statusEnum == TokenStatus.SERVING }
    val waiting = tokens.filter { it.statusEnum == TokenStatus.WAITING }
        .sortedWith(compareByDescending<QueueToken> { it.queueTypeEnum.priorityWeight }.thenBy { it.tokenNumber })
    val skipped = tokens.filter { it.statusEnum == TokenStatus.SKIPPED }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Queue Health Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(business.name, style = MaterialTheme.typography.titleLarge)
                            Text("${business.branchName} • ${business.area}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            QueueStatusBadge(business.queueStatusEnum, strings.isHindi)
                            ApprovalBadge(business.approvalStatusEnum, strings.isHindi)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MiniStat(
                            strings.currentServing,
                            serving?.tokenCode ?: if (business.currentTokenNumber > 0) business.formatTokenCode(business.currentTokenNumber) else "--",
                            LiveGreen,
                        )
                        MiniStat(strings.waitingAhead, "${waiting.size}", BrandBlue)
                        MiniStat(strings.counters, "${business.countersCount}", MaterialTheme.colorScheme.tertiary)
                        MiniStat(if (strings.isHindi) "सीमा" else "Limit", "${business.lastIssuedTokenNumber}/${business.dailyTokenLimit}", WaitAmber)
                    }

                    // Primary Call Next CTA
                    Button(
                        onClick = onCallNext,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("owner_call_next_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.callNext, style = MaterialTheme.typography.titleMedium)
                    }

                    // Queue Control Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val next = if (business.queueStatusEnum == QueueStatus.OPEN) QueueStatus.PAUSED else QueueStatus.OPEN
                                onUpdateQueueStatus(next)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                if (business.queueStatusEnum == QueueStatus.OPEN) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (business.queueStatusEnum == QueueStatus.OPEN) strings.pauseQueue else strings.resumeQueue, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenWalkIn,
                            modifier = Modifier.weight(1f).testTag("owner_walkin_button"),
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addWalkIn, maxLines = 1)
                        }
                    }

                    TextButton(
                        onClick = { onUpdateQueueStatus(QueueStatus.CLOSED_EMERGENCY) },
                        colors = ButtonDefaults.textButtonColors(contentColor = AlertRed),
                    ) {
                        Icon(Icons.Rounded.Emergency, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isHindi) "आपातकालीन कतार बंद करें" else "Set Emergency Closed")
                    }
                }
            }
        }

        // Currently Serving Card
        if (serving != null) {
            item {
                Text(strings.currentServing, style = MaterialTheme.typography.titleMedium)
            }
            item {
                OwnerTokenActionCard(
                    token = serving,
                    strings = strings,
                    onAnnounce = { voiceAnnouncer.announceToken(serving.tokenCode, serving.counterNumber, strings.isHindi) },
                    onComplete = { onUpdateToken(serving, TokenStatus.COMPLETED) },
                    onSkip = { onUpdateToken(serving, TokenStatus.SKIPPED) },
                    onRecall = null,
                )
            }
        }

        // Waiting List
        item {
            Text("${strings.waitingAhead} (${waiting.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (waiting.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = if (strings.isHindi) "कोई ग्राहक प्रतीक्षा में नहीं" else "Queue is All Clear",
                    subtitle = if (strings.isHindi) "वॉक-इन ग्राहक जोड़ें या नए बुकिंग की प्रतीक्षा करें।" else "Add a walk-in guest or wait for live customer bookings.",
                )
            }
        } else {
            items(waiting, key = { it.id }) { tok ->
                OwnerTokenActionCard(
                    token = tok,
                    strings = strings,
                    onAnnounce = { voiceAnnouncer.announceToken(tok.tokenCode, tok.counterNumber, strings.isHindi) },
                    onComplete = { onUpdateToken(tok, TokenStatus.COMPLETED) },
                    onSkip = { onUpdateToken(tok, TokenStatus.SKIPPED) },
                    onRecall = { onUpdateToken(tok, TokenStatus.SERVING) },
                )
            }
        }

        // Skipped Recall Section
        if (skipped.isNotEmpty()) {
            item {
                Text(if (strings.isHindi) "छूटे हुए टोकन (${skipped.size})" else "Skipped Tokens (${skipped.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(skipped, key = { it.id }) { tok ->
                OwnerTokenActionCard(
                    token = tok,
                    strings = strings,
                    onAnnounce = { voiceAnnouncer.announceToken(tok.tokenCode, tok.counterNumber, strings.isHindi) },
                    onComplete = { onUpdateToken(tok, TokenStatus.COMPLETED) },
                    onSkip = null,
                    onRecall = { onUpdateToken(tok, TokenStatus.SERVING) },
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun OwnerTokenActionCard(
    token: QueueToken,
    strings: AppStrings,
    onAnnounce: () -> Unit,
    onComplete: () -> Unit,
    onSkip: (() -> Unit)?,
    onRecall: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        token.tokenCode,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(token.customerLabel, style = MaterialTheme.typography.titleSmall)
                    Text("${token.serviceName} • ${if (strings.isHindi) token.queueTypeEnum.labelHi else token.queueTypeEnum.labelEn} • C${token.counterNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TokenStatusBadge(token.statusEnum, strings.isHindi)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAnnounce) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = strings.announceVoice, tint = MaterialTheme.colorScheme.primary)
                }
                if (onRecall != null) {
                    TextButton(onClick = onRecall) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (token.statusEnum == TokenStatus.SKIPPED) strings.recall else strings.callNext)
                    }
                }
                if (onSkip != null) {
                    TextButton(onClick = onSkip) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.skip)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onComplete, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(strings.complete)
                }
            }
        }
    }
}

@Composable
private fun OwnerManageTab(
    business: Business,
    services: List<BusinessService>,
    staff: List<StaffMember>,
    strings: AppStrings,
    onAddService: (String, Long, Double) -> Unit,
    onDeleteService: (String) -> Unit,
    onAddStaff: (String, String, Long) -> Unit,
) {
    var svcName by remember { mutableStateOf("") }
    var svcDuration by remember { mutableStateOf("15") }
    var svcPrice by remember { mutableStateOf("200") }

    var staffName by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf("Counter Operator") }
    var staffCounter by remember { mutableStateOf("1") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(strings.servicesAndCharges, style = MaterialTheme.typography.titleMedium)
        }
        items(services, key = { it.id }) { svc ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(svc.name, style = MaterialTheme.typography.titleSmall)
                        Text("${svc.durationMinutes} ${strings.minutesShort} • ₹${svc.priceInr.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteService(svc.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete service", tint = AlertRed)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (strings.isHindi) "नई सेवा जोड़ें" else "Add New Service", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = svcName, onValueChange = { svcName = it }, label = { Text("Service Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = svcDuration,
                            onValueChange = { svcDuration = it.filter(Char::isDigit).take(3) },
                            label = { Text("Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = svcPrice,
                            onValueChange = { svcPrice = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            onAddService(svcName, svcDuration.toLongOrNull() ?: 15L, svcPrice.toDoubleOrNull() ?: 0.0)
                            svcName = ""
                        },
                        enabled = svcName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isHindi) "सेवा जोड़ें" else "Add Service")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)); Text(if (strings.isHindi) "स्टाफ और काउंटर" else "Staff & Counters (${staff.size})", style = MaterialTheme.typography.titleMedium) }
        items(staff, key = { it.id }) { member ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, style = MaterialTheme.typography.titleSmall)
                        Text("${member.roleTitle} • Counter ${member.counterNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (strings.isHindi) "नया स्टाफ जोड़ें" else "Add Counter Staff", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("Staff Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = staffRole, onValueChange = { staffRole = it }, label = { Text("Role") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = staffCounter,
                            onValueChange = { staffCounter = it.filter(Char::isDigit).take(2) },
                            label = { Text("Counter #") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(100.dp),
                        )
                    }
                    Button(
                        onClick = {
                            onAddStaff(staffName, staffRole, staffCounter.toLongOrNull() ?: 1L)
                            staffName = ""
                        },
                        enabled = staffName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isHindi) "स्टाफ जोड़ें" else "Add Staff")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun OwnerAnalyticsTab(
    business: Business,
    tokens: List<QueueToken>,
    strings: AppStrings,
    isAdminAccount: Boolean,
    onSeedDemo: () -> Unit,
    onSaveSettings: (String, Long, Long, Long, String) -> Unit,
) {
    val completed = tokens.count { it.statusEnum == TokenStatus.COMPLETED }
    val waiting = tokens.count { it.statusEnum == TokenStatus.WAITING }
    val serving = tokens.count { it.statusEnum == TokenStatus.SERVING }
    val skipped = tokens.count { it.statusEnum == TokenStatus.SKIPPED }
    val cancelled = tokens.count { it.statusEnum == TokenStatus.CANCELLED }
    val revenue = tokens.filter { it.statusEnum == TokenStatus.COMPLETED }.sumOf { it.priceInr }

    var announcement by remember(business.id, business.announcement) { mutableStateOf(business.announcement) }
    var dailyLimit by remember(business.id, business.dailyTokenLimit) { mutableStateOf(business.dailyTokenLimit.toString()) }
    var avgMins by remember(business.id, business.avgServiceMinutes) { mutableStateOf(business.avgServiceMinutes.toString()) }
    var counters by remember(business.id, business.countersCount) { mutableStateOf(business.countersCount.toString()) }
    var openHours by remember(business.id, business.openHours) { mutableStateOf(business.openHours) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = if (strings.isHindi) "कुल टोकन" else "Total Tokens",
                    value = "${tokens.size}",
                    icon = Icons.Rounded.Analytics,
                    accent = BrandBlue,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = if (strings.isHindi) "अनुमानित आय" else "Revenue (Completed)",
                    value = "₹${revenue.toInt()}",
                    icon = Icons.Rounded.CheckCircle,
                    accent = LiveGreen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            QueueAnalyticsBarChart(completed, waiting, serving, skipped, cancelled, strings.isHindi)
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(if (strings.isHindi) "कतार नियम व आपातकालीन सूचना" else "Queue Settings & Announcement", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it.take(240) },
                        label = { Text(if (strings.isHindi) "सार्वजनिक घोषणा / अवकाश संदेश" else "Emergency / Holiday Announcement") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = openHours,
                        onValueChange = { openHours = it.take(60) },
                        label = { Text(if (strings.isHindi) "खुलने व बंद होने का समय" else "Opening & Closing Hours") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyLimit,
                            onValueChange = { dailyLimit = it.filter(Char::isDigit).take(3) },
                            label = { Text("Daily Limit") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = avgMins,
                            onValueChange = { avgMins = it.filter(Char::isDigit).take(3) },
                            label = { Text("Avg Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = counters,
                            onValueChange = { counters = it.filter(Char::isDigit).take(2) },
                            label = { Text("Counters") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            onSaveSettings(
                                announcement,
                                dailyLimit.toLongOrNull() ?: 80L,
                                avgMins.toLongOrNull() ?: 10L,
                                counters.toLongOrNull() ?: 2L,
                                openHours,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (strings.isHindi) "सेटिंग्स सहेजें" else "Save Settings")
                    }
                }
            }
        }
        if (isAdminAccount) {
            item {
                OutlinedButton(onClick = onSeedDemo, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.seedDemoData)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun RegisterBusinessDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onRegister: (
        name: String,
        category: BusinessCategory,
        city: String,
        area: String,
        address: String,
        phone: String,
        openHours: String,
        description: String,
        branchName: String,
        dailyLimit: Long,
        avgMinutes: Long,
        counters: Long,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BusinessCategory.HOSPITAL) }
    var city by remember { mutableStateOf("Bengaluru") }
    var area by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+91 ") }
    var hours by remember { mutableStateOf("9:00 AM - 8:00 PM") }
    var branch by remember { mutableStateOf("Main Branch") }
    var desc by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("80") }
    var avg by remember { mutableStateOf("10") }
    var counters by remember { mutableStateOf("2") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.registerBusiness) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(100) }, label = { Text("Business Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BusinessCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (strings.isHindi) cat.labelHi else cat.labelEn) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it.take(60) }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = area, onValueChange = { area = it.take(80) }, label = { Text("Area *") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it.take(200) }, label = { Text("Full Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it.take(20) }, label = { Text("Reception Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branch, onValueChange = { branch = it.take(80) }, label = { Text("Branch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hours, onValueChange = { hours = it.take(60) }, label = { Text("Opening Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(400) }, label = { Text("Short Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = limit, onValueChange = { limit = it.filter(Char::isDigit).take(3) }, label = { Text("Limit") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = avg, onValueChange = { avg = it.filter(Char::isDigit).take(3) }, label = { Text("Min/Tok") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = counters, onValueChange = { counters = it.filter(Char::isDigit).take(2) }, label = { Text("Cntrs") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRegister(
                        name, category, city, area, address, phone, hours, desc, branch,
                        limit.toLongOrNull() ?: 80L,
                        avg.toLongOrNull() ?: 10L,
                        counters.toLongOrNull() ?: 2L,
                    )
                },
                enabled = name.trim().length >= 2 && area.trim().length >= 2 && address.trim().length >= 4,
            ) {
                Text(if (strings.isHindi) "पंजीकृत करें" else "Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBooking) }
        },
    )
}
