package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppRole
import com.example.data.AppStrings
import com.example.data.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    strings: AppStrings,
    userEmail: String?,
    profile: UserProfile?,
    selectedRole: AppRole,
    isAdminAccount: Boolean,
    darkMode: Boolean,
    elderlyMode: Boolean,
    onSelectRole: (AppRole) -> Unit,
    onSaveProfile: (name: String, phone: String, role: String) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleElderlyMode: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.profileTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (isAdminAccount) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Admin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (!userEmail.isNullOrBlank()) {
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Role Switcher
            Text(if (strings.isHindi) "डैशबोर्ड भूमिका बदलें" else "Switch Dashboard Role", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = selectedRole == AppRole.CUSTOMER,
                    onClick = { onSelectRole(AppRole.CUSTOMER) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.roleCustomer) },
                    modifier = Modifier.testTag("role_customer_chip"),
                )
                FilterChip(
                    selected = selectedRole == AppRole.BUSINESS_OWNER,
                    onClick = { onSelectRole(AppRole.BUSINESS_OWNER) },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.roleOwner) },
                    modifier = Modifier.testTag("role_owner_chip"),
                )
                FilterChip(
                    selected = selectedRole == AppRole.SUPER_ADMIN,
                    onClick = { onSelectRole(AppRole.SUPER_ADMIN) },
                    leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.roleAdmin) },
                    modifier = Modifier.testTag("role_admin_chip"),
                )
            }

            HorizontalDivider()

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(if (strings.isHindi) "पूरा नाम" else "Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(20) },
                label = { Text(if (strings.isHindi) "मोबाइल नंबर (वैकल्पिक)" else "Mobile Number (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Button(
                onClick = {
                    val roleStr = if (selectedRole == AppRole.BUSINESS_OWNER) "owner" else "customer"
                    onSaveProfile(name, phone, roleStr)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (strings.isHindi) "प्रोफ़ाइल सहेजें" else "Save Profile")
            }

            HorizontalDivider()

            // Preferences
            PreferenceToggleRow(
                icon = Icons.Rounded.Translate,
                title = strings.language,
                subtitle = if (strings.isHindi) "वर्तमान: हिन्दी" else "Current: English",
                checked = strings.isHindi,
                onToggle = { onToggleLanguage() },
            )
            PreferenceToggleRow(
                icon = Icons.Rounded.DarkMode,
                title = strings.darkMode,
                subtitle = if (darkMode) "ON" else "OFF",
                checked = darkMode,
                onToggle = { onToggleDarkMode() },
            )
            PreferenceToggleRow(
                icon = Icons.Rounded.AccessibilityNew,
                title = strings.elderlyMode,
                subtitle = if (strings.isHindi) "बड़े और स्पष्ट अक्षर" else "Larger text for comfortable reading",
                checked = elderlyMode,
                onToggle = { onToggleElderlyMode() },
            )

            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
