package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CommunicationLogEntity
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun MoreHubScreen(
    settings: BusinessSettingsEntity,
    onOpenPayments: () -> Unit,
    onOpenReturns: () -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCommunications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(s.navMore, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(2.dp))
            Text(settings.businessName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
        }
        item { MoreRow(s.payments, "Cash, UPI, Bank receipts & dues", Icons.Outlined.Payments, Color(0xFF15803D), Color(0xFFDCFCE7), onOpenPayments) }
        item { MoreRow(s.returns, "Product, damaged & box/jar returns", Icons.Outlined.AssignmentReturn, Color(0xFFB45309), Color(0xFFFDEBC8), onOpenReturns) }
        item { MoreRow(s.purchases, "Supplier stock-in entries", Icons.Outlined.AddShoppingCart, Color(0xFF0369A1), Color(0xFFE0F2FE), onOpenPurchases) }
        item { MoreRow(s.expenses, "Daily expenses & monthly breakdown", Icons.Outlined.Receipt, Color(0xFF6D28D9), Color(0xFFEDE9FE), onOpenExpenses) }
        item { MoreRow(s.reports, "Sales, GST, P&L, PDF & CSV exports", Icons.Outlined.Analytics, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, onOpenReports) }
        item { MoreRow(s.communications, "WhatsApp & SMS history", Icons.Outlined.Chat, Color(0xFF0F766E), Color(0xFFCCFBF1), onOpenCommunications) }
        item { MoreRow(s.settingsBackup, "Business profile, Bengali/EN, PIN & JSON backup", Icons.Outlined.Settings, Color(0xFF334155), Color(0xFFE2E8F0), onOpenSettings) }
    }
}

@Composable
private fun MoreRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CommunicationLogScreen(
    logs: List<CommunicationLogEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current

    Scaffold(
        topBar = { SubScreenTopBar(title = s.communications, onBack = onBack) }
    ) { padding ->
        if (logs.isEmpty()) {
            EmptyLedgerState(
                title = s.noDataYet,
                subtitle = "Invoices and payment reminders shared via WhatsApp or SMS will appear here.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(log.customerName.ifBlank { "Walk-in" }, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    label = log.channel,
                                    containerColor = if (log.channel == "WHATSAPP") PaidGreenContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (log.channel == "WHATSAPP") PaidGreen else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                "${log.customerPhone.ifBlank { "No phone" }} • ${log.messageType} • ${Formatters.formatDateTime(log.sentAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(log.messageBody, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
