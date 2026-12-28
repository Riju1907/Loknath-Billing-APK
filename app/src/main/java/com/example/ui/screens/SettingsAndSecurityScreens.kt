package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.DueCrimson
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: BusinessSettingsEntity,
    onBack: () -> Unit,
    onSaveSettings: (BusinessSettingsEntity) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onEnablePin: (String, (Boolean) -> Unit) -> Unit,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = LocalStrings.current

    var businessName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
    var tagline by remember(settings.tagline) { mutableStateOf(settings.tagline) }
    var address by remember(settings.address) { mutableStateOf(settings.address) }
    var phone by remember(settings.phone) { mutableStateOf(settings.phone) }
    var email by remember(settings.email) { mutableStateOf(settings.email) }
    var gstin by remember(settings.gstin) { mutableStateOf(settings.gstin) }
    var stateName by remember(settings.stateName) { mutableStateOf(settings.stateName) }
    var stateCode by remember(settings.stateCode) { mutableStateOf(settings.stateCode) }
    var upiId by remember(settings.upiId) { mutableStateOf(settings.upiId) }
    var bankDetails by remember(settings.bankDetails) { mutableStateOf(settings.bankDetails) }
    var invoicePrefix by remember(settings.invoicePrefix) { mutableStateOf(settings.invoicePrefix) }
    var terms by remember(settings.termsAndConditions) { mutableStateOf(settings.termsAndConditions) }
    var smsUrl by remember(settings.smsGatewayUrl) { mutableStateOf(settings.smsGatewayUrl) }
    var smsKey by remember(settings.smsApiKey) { mutableStateOf(settings.smsApiKey) }

    var showPinDialog by remember { mutableStateOf(false) }

    // SAF JSON Backup Export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    onNotify("Backup exported successfully!")
                } catch (e: Exception) {
                    onNotify("Export failed: ${e.message}")
                }
            }
        }
    }

    // SAF JSON Backup Restore
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!text.isNullOrBlank()) {
                        onRestoreBackupJson(text)
                    } else {
                        onNotify("Selected file is empty")
                    }
                } catch (e: Exception) {
                    onNotify("Could not read file: ${e.message}")
                }
            }
        }
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.settingsBackup, onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Storage Transparency Notice
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AlertAmberContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("On-Device Persistent Storage", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(s.storageNotice, style = MaterialTheme.typography.bodySmall)
                            if (settings.lastBackupAt > 0L) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Last backup: ${Formatters.formatDateTime(settings.lastBackupAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Backup & Restore Actions
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Backup & Restore (JSON)", style = MaterialTheme.typography.titleMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { exportLauncher.launch("Loknath_Backup_${System.currentTimeMillis()}.json") },
                                modifier = Modifier.weight(1f).testTag("export_backup_button")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(s.backupNow)
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).testTag("restore_backup_button")
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(s.restoreBackup)
                            }
                        }
                    }
                }
            }

            // Appearance, Language & Security PIN
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Preferences & Security", style = MaterialTheme.typography.titleMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Language / ভাষা", fontWeight = FontWeight.Medium)
                                Text(if (s.isBengali) "বাংলা (Bengali)" else "English", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = onToggleLanguage) {
                                Text(if (s.isBengali) "Switch to English" else "বাংলায় দেখুন")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Dark Theme", fontWeight = FontWeight.Medium)
                            Switch(checked = settings.darkMode, onCheckedChange = { onToggleDarkMode() })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("4-Digit App PIN Lock", fontWeight = FontWeight.Medium)
                                Text(if (settings.pinEnabled) "Protected (SHA-256 salted)" else "Disabled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (settings.pinEnabled) {
                                    TextButton(onClick = onLockNow) { Text("Lock") }
                                    TextButton(onClick = onDisablePin) { Text("Off", color = DueCrimson) }
                                } else {
                                    OutlinedButton(onClick = { showPinDialog = true }) { Text("Set PIN") }
                                }
                            }
                        }
                    }
                }
            }

            // Business Details
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Business Profile (Shown on Invoices)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN") }, singleLine = true, modifier = Modifier.weight(1.3f))
                            OutlinedTextField(value = invoicePrefix, onValueChange = { invoicePrefix = it }, label = { Text("Inv Prefix") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1.3f))
                            OutlinedTextField(value = stateCode, onValueChange = { stateCode = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        }
                        OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (for reminders & bills)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = bankDetails, onValueChange = { bankDetails = it }, label = { Text("Bank Account Details") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Invoice Terms & Conditions") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // SMS Gateway Config
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SMS Gateway (Optional)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Leave blank to send SMS via your phone's Messages app. For API gateways, use {apiKey}, {phone}, and {message} placeholders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(value = smsUrl, onValueChange = { smsUrl = it }, label = { Text("Gateway GET URL Template") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = smsKey, onValueChange = { smsKey = it }, label = { Text("API Key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                businessName = businessName.trim().ifBlank { "JAY BABA LOKNATH FOOD PRODUCTS" },
                                tagline = tagline.trim(),
                                address = address.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                gstin = gstin.trim(),
                                stateName = stateName.trim(),
                                stateCode = stateCode.trim(),
                                upiId = upiId.trim(),
                                bankDetails = bankDetails.trim(),
                                invoicePrefix = invoicePrefix.trim().ifBlank { "JBL" },
                                termsAndConditions = terms.trim(),
                                smsGatewayUrl = smsUrl.trim(),
                                smsApiKey = smsKey.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_settings_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.save, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin, onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pin = it },
                        label = { Text("New PIN") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm, onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) confirm = it },
                        label = { Text("Confirm PIN") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        pin.length != 4 -> err = "Enter 4 digits"
                        pin != confirm -> err = "PINs do not match"
                        else -> onEnablePin(pin) { ok -> if (ok) showPinDialog = false }
                    }
                }) { Text("Enable") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PinLockScreen(
    businessName: String,
    onSubmitPin: (String, (Boolean) -> Unit) -> Unit
) {
    val s = LocalStrings.current
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
                Text(businessName, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(s.lockScreenTitle, style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                            pin = it
                            wrong = false
                        }
                    },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = wrong,
                    modifier = Modifier.fillMaxWidth().testTag("pin_lock_input")
                )
                if (wrong) {
                    Text(s.wrongPin, color = DueCrimson, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        onSubmitPin(pin) { ok ->
                            if (!ok) {
                                wrong = true
                                pin = ""
                            }
                        }
                    },
                    enabled = pin.length == 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pin_unlock_button")
                ) {
                    Text(s.enterPin, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
