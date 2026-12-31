package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.ApprovalStatus
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.Business
import com.example.data.ComplaintReport
import com.example.data.PlatformSettings
import com.example.data.QueueToken
import com.example.data.ReportStatus
import com.example.data.TokenStatus
import com.example.data.UiState
import com.example.ui.components.ApprovalBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.QueueAnalyticsBarChart
import com.example.ui.components.TokenStatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.WaitAmber

@Composable
fun SuperAdminDashboardScreen(
    tabIndex: Int, // 0 = Overview, 1 = Approvals, 2 = Complaints, 3 = Platform Settings
    strings: AppStrings,
    isAdminAccount: Boolean,
    businessesState: UiState<List<Business>>,
    tokensState: UiState<List<QueueToken>>,
    reportsState: UiState<List<ComplaintReport>>,
    platformSettings: PlatformSettings,
    onModerateBusiness: (String, ApprovalStatus) -> Unit,
    onResolveReport: (String, ReportStatus, String) -> Unit,
    onSavePlatformSettings: (String, Boolean, Boolean, String) -> Unit,
    onSeedDemo: () -> Unit,
) {
    val businesses = (businessesState as? UiState.Success)?.data.orEmpty()
    val tokens = (tokensState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()

    if (!isAdminAccount) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyStateCard(
                icon = Icons.Rounded.Lock,
                title = if (strings.isHindi) "सुपर एडमिन पहुँच सीमित है" else "Super Admin Access Required",
                subtitle = if (strings.isHindi) {
                    "व्यवसाय स्वीकृति, शिकायत समाधान और प्लेटफ़ॉर्म सेटिंग्स के लिए सत्यापित एडमिन खाते ($BOOTSTRAPPED_ADMIN_EMAIL) से साइन इन करें।"
                } else {
                    "Sign in with the verified platform admin account ($BOOTSTRAPPED_ADMIN_EMAIL) to approve businesses, resolve complaints, and manage global settings."
                },
            )
        }
        return
    }

    when (tabIndex) {
        0 -> {
            val pending = businesses.count { it.approvalStatusEnum == ApprovalStatus.PENDING }
            val openReports = reports.count { it.statusEnum != ReportStatus.RESOLVED }
            val completed = tokens.count { it.statusEnum == TokenStatus.COMPLETED }
            val waiting = tokens.count { it.statusEnum == TokenStatus.WAITING }
            val serving = tokens.count { it.statusEnum == TokenStatus.SERVING }
            val skipped = tokens.count { it.statusEnum == TokenStatus.SKIPPED }
            val cancelled = tokens.count { it.statusEnum == TokenStatus.CANCELLED }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (strings.isHindi) "सुपर एडमिन नियंत्रण कक्ष" else "Super Admin Command Center", style = MaterialTheme.typography.titleMedium)
                                Text(BOOTSTRAPPED_ADMIN_EMAIL, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(if (strings.isHindi) "पंजीकृत केंद्र" else "Businesses", "${businesses.size}", Icons.Rounded.Storefront, BrandBlue, Modifier.weight(1f))
                        MetricTile(if (strings.isHindi) "लंबित स्वीकृति" else "Pending", "$pending", Icons.Rounded.PendingActions, WaitAmber, Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(if (strings.isHindi) "कुल टोकन" else "Total Tokens", "${tokens.size}", Icons.Rounded.ConfirmationNumber, LiveGreen, Modifier.weight(1f))
                        MetricTile(if (strings.isHindi) "खुली शिकायतें" else "Open Reports", "$openReports", Icons.Rounded.Flag, AlertRed, Modifier.weight(1f))
                    }
                }
                item {
                    QueueAnalyticsBarChart(completed, waiting, serving, skipped, cancelled, strings.isHindi)
                }
                item {
                    OutlinedButton(onClick = onSeedDemo, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.seedDemoData)
                    }
                }
                item {
                    Text(if (strings.isHindi) "हालिया टोकन गतिविधि" else "Recent Token Activity", style = MaterialTheme.typography.titleMedium)
                }
                if (tokens.isEmpty()) {
                    item { Text("No bookings recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(tokens.take(8), key = { it.id }) { tok ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tok.tokenCode, style = MaterialTheme.typography.titleSmall, color = BrandBlue)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tok.businessName, style = MaterialTheme.typography.titleSmall)
                                    Text("${tok.customerLabel} • ${tok.serviceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TokenStatusBadge(tok.statusEnum, strings.isHindi)
                            }
                        }
                    }
                }
            }
        }
        1 -> {
            val sorted = businesses.sortedBy { if (it.approvalStatusEnum == ApprovalStatus.PENDING) 0 else 1 }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sorted.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Storefront,
                            title = if (strings.isHindi) "कोई केंद्र पंजीकृत नहीं" else "No Registered Businesses",
                            subtitle = if (strings.isHindi) "डेमो केंद्र लोड करके शुरुआत करें।" else "Load Indian demo businesses to test approvals and live queues.",
                            actionLabel = strings.seedDemoData,
                            onAction = onSeedDemo,
                        )
                    }
                } else {
                    items(sorted, key = { it.id }) { biz ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(biz.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${if (strings.isHindi) biz.categoryEnum.labelHi else biz.categoryEnum.labelEn} • ${biz.area}, ${biz.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    ApprovalBadge(biz.approvalStatusEnum, strings.isHindi)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (biz.approvalStatusEnum != ApprovalStatus.APPROVED) {
                                        Button(onClick = { onModerateBusiness(biz.id, ApprovalStatus.APPROVED) }) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.approve)
                                        }
                                    }
                                    if (biz.approvalStatusEnum == ApprovalStatus.PENDING) {
                                        OutlinedButton(onClick = { onModerateBusiness(biz.id, ApprovalStatus.REJECTED) }) {
                                            Text(strings.reject)
                                        }
                                    }
                                    if (biz.approvalStatusEnum == ApprovalStatus.APPROVED) {
                                        TextButton(
                                            onClick = { onModerateBusiness(biz.id, ApprovalStatus.SUSPENDED) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = AlertRed),
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.suspend)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        2 -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (reports.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Flag,
                            title = if (strings.isHindi) "कोई शिकायत लंबित नहीं" else "Zero Open Complaints",
                            subtitle = if (strings.isHindi) "ग्राहकों द्वारा दर्ज शिकायतें यहां दिखाई देंगी।" else "Customer-submitted reports against businesses will appear here.",
                        )
                    }
                } else {
                    items(reports, key = { it.id }) { report ->
                        var note by remember(report.id, report.adminNote) { mutableStateOf(report.adminNote) }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(report.businessName, style = MaterialTheme.typography.titleSmall)
                                        Text("By ${report.reporterName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (report.statusEnum == ReportStatus.RESOLVED) LiveGreen.copy(alpha = 0.14f) else WaitAmber.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = if (strings.isHindi) report.statusEnum.labelHi else report.statusEnum.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (report.statusEnum == ReportStatus.RESOLVED) LiveGreen else WaitAmber,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(report.reason, style = MaterialTheme.typography.bodyMedium)
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it.take(300) },
                                    label = { Text("Admin Resolution Note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onResolveReport(report.id, ReportStatus.REVIEWING, note) }) {
                                        Text(strings.markReviewing)
                                    }
                                    Button(onClick = { onResolveReport(report.id, ReportStatus.RESOLVED, note) }) {
                                        Text(strings.resolve)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        else -> {
            var banner by remember(platformSettings.announcementBanner) { mutableStateOf(platformSettings.announcementBanner) }
            var maintenance by remember(platformSettings.maintenanceMode) { mutableStateOf(platformSettings.maintenanceMode) }
            var subscriptions by remember(platformSettings.subscriptionsEnabled) { mutableStateOf(platformSettings.subscriptionsEnabled) }
            var phone by remember(platformSettings.supportPhone) { mutableStateOf(platformSettings.supportPhone) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (strings.isHindi) "ग्लोबल प्लेटफ़ॉर्म सेटिंग्स" else "Global Platform Controls", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = banner,
                            onValueChange = { banner = it.take(300) },
                            label = { Text("Global Announcement Banner") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.take(20) },
                            label = { Text("Support Helpline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Maintenance Mode", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Paid Subscriptions Enabled", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = subscriptions, onCheckedChange = { subscriptions = it })
                        }
                        Button(
                            onClick = { onSavePlatformSettings(banner, maintenance, subscriptions, phone) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (strings.isHindi) "प्लेटफ़ॉर्म सेटिंग्स सहेजें" else "Save Platform Settings")
                        }
                    }
                }
            }
        }
    }
}
