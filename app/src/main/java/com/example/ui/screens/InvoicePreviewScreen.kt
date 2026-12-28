package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.InvoiceWithItems
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.util.Formatters
import com.example.util.PdfAndShareHelper

@Composable
fun InvoicePreviewScreen(
    settings: BusinessSettingsEntity,
    invoiceWithItems: InvoiceWithItems,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onLogComm: (channel: String, type: String, body: String) -> Unit,
    onSendSmsGateway: (phone: String, body: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalStrings.current
    val inv = invoiceWithItems.invoice
    val items = invoiceWithItems.items
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = inv.invoiceNumber,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Action bar for Print A4 / PDF / WhatsApp / SMS
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pdf = PdfAndShareHelper.generateInvoicePdf(context, settings, invoiceWithItems)
                            PdfAndShareHelper.printPdfFile(context, pdf, "Invoice_${inv.invoiceNumber}")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("print_a4_button")
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.printA4)
                    }
                    OutlinedButton(
                        onClick = {
                            val pdf = PdfAndShareHelper.generateInvoicePdf(context, settings, invoiceWithItems)
                            val msg = PdfAndShareHelper.buildInvoiceMessage(settings, invoiceWithItems)
                            PdfAndShareHelper.shareFile(context, pdf, "application/pdf", "Invoice ${inv.invoiceNumber}", msg, preferWhatsApp = false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("save_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.downloadPdf)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val pdf = PdfAndShareHelper.generateInvoicePdf(context, settings, invoiceWithItems)
                            val msg = PdfAndShareHelper.buildInvoiceMessage(settings, invoiceWithItems)
                            PdfAndShareHelper.shareFile(context, pdf, "application/pdf", "Invoice ${inv.invoiceNumber}", msg, preferWhatsApp = true)
                            onLogComm("WHATSAPP", "INVOICE", msg)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                        modifier = Modifier.weight(1f).testTag("share_whatsapp_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.shareWhatsApp)
                    }
                    OutlinedButton(
                        onClick = {
                            val msg = PdfAndShareHelper.buildInvoiceMessage(settings, invoiceWithItems)
                            if (settings.smsGatewayUrl.isNotBlank() && inv.customerPhone.isNotBlank()) {
                                onSendSmsGateway(inv.customerPhone, msg)
                            } else {
                                PdfAndShareHelper.openSmsComposer(context, inv.customerPhone, msg)
                                onLogComm("SMS", "INVOICE", msg)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("send_sms_button")
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.sendSms)
                    }
                }
            }

            // Crisp Pure-White A4 Black-and-White Printable Sheet Preview
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(6.dp))
                        .border(BorderStroke(1.2.dp, Color.Black), RoundedCornerShape(6.dp))
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF0F0F0))
                                .border(BorderStroke(0.6.dp, Color.Black))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (settings.gstin.isNotBlank()) "TAX INVOICE / CASH MEMO" else "INVOICE / CASH MEMO",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = settings.businessName,
                            color = Color.Black,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (settings.address.isNotBlank()) {
                            Text(settings.address, color = Color.Black, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        val contact = listOfNotNull(
                            settings.phone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                            settings.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
                        ).joinToString(" | ")
                        if (contact.isNotBlank()) {
                            Text(contact, color = Color.Black, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        HorizontalDivider(color = Color.Black, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text("BILL TO", color = Color.DarkGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(inv.customerName, color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (inv.customerPhone.isNotBlank()) Text("Mob: ${inv.customerPhone}", color = Color.Black, fontSize = 10.sp)
                                if (inv.customerAddress.isNotBlank()) Text(inv.customerAddress, color = Color.Black, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                                Text("No: ${inv.invoiceNumber}", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono)
                                Text("Date: ${Formatters.formatDateNumeric(inv.invoiceDate)}", color = Color.Black, fontSize = 10.sp)
                                Text("Mode: ${inv.paymentMode}", color = Color.Black, fontSize = 10.sp)
                            }
                        }

                        HorizontalDivider(color = Color.Black, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 8.dp))

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF0F0F0))
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text("Item / HSN", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.9f))
                            Text("Qty", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.7f))
                            Text("Rate", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                            Text("GST", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                            Text("Total", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                        }
                        items.forEachIndexed { idx, it ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 5.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.9f)) {
                                    Text("${idx + 1}. ${it.productName}", color = Color.Black, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                                    if (it.hsnCode.isNotBlank() || it.discountPercent > 0) {
                                        Text(
                                            listOfNotNull(
                                                it.hsnCode.takeIf { h -> h.isNotBlank() }?.let { h -> "HSN:$h" },
                                                it.discountPercent.takeIf { d -> d > 0 }?.let { d -> "Disc:${Formatters.formatQty(d)}%" }
                                            ).joinToString(" "),
                                            color = Color.DarkGray, fontSize = 8.5.sp
                                        )
                                    }
                                }
                                Text("${Formatters.formatQty(it.qty)} ${it.unit}", color = Color.Black, fontSize = 9.5.sp, textAlign = TextAlign.End, modifier = Modifier.weight(0.7f))
                                Text(String.format("%.2f", it.rate), color = Color.Black, fontSize = 9.5.sp, fontFamily = JetBrainsMono, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                                Text("${Formatters.formatQty(it.gstRate)}%", color = Color.Black, fontSize = 9.5.sp, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                Text(String.format("%.2f", it.lineTotal), color = Color.Black, fontSize = 9.5.sp, fontFamily = JetBrainsMono, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                            }
                            HorizontalDivider(color = Color.LightGray, thickness = 0.5.dp)
                        }

                        Spacer(Modifier.height(8.dp))
                        // Totals
                        PrintTotalLine("Subtotal", Formatters.formatCurrency(inv.subtotal))
                        if (inv.totalDiscount > 0) PrintTotalLine("Discount", "-${Formatters.formatCurrency(inv.totalDiscount)}")
                        PrintTotalLine("Taxable Value", Formatters.formatCurrency(inv.totalTaxable))
                        if (inv.supplyType == "INTER_STATE") {
                            PrintTotalLine("IGST", Formatters.formatCurrency(inv.igstAmount))
                        } else {
                            PrintTotalLine("CGST", Formatters.formatCurrency(inv.cgstAmount))
                            PrintTotalLine("SGST", Formatters.formatCurrency(inv.sgstAmount))
                        }
                        if (inv.roundOff != 0.0) PrintTotalLine("Round Off", String.format("%+.2f", inv.roundOff))
                        HorizontalDivider(color = Color.Black, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 4.dp))
                        PrintTotalLine("GRAND TOTAL", Formatters.formatCurrency(inv.grandTotal), bold = true)
                        PrintTotalLine("Previous Due", Formatters.formatCurrency(inv.previousDue))
                        PrintTotalLine("Amount Received", Formatters.formatCurrency(inv.amountReceived))
                        PrintTotalLine("Remaining Balance", Formatters.formatCurrency(inv.remainingBalance), bold = true)

                        Spacer(Modifier.height(8.dp))
                        Text("Amount in Words:", color = Color.DarkGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(Formatters.amountInWords(inv.grandTotal), color = Color.Black, fontSize = 10.sp)

                        Spacer(Modifier.height(28.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                HorizontalDivider(color = Color.Black, modifier = Modifier.width(120.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(s.customerSignature, color = Color.Black, fontSize = 9.5.sp)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                HorizontalDivider(color = Color.Black, modifier = Modifier.width(120.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(s.authorizedSignature, color = Color.Black, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    text = "A4 Black-and-White print layout ready for HP Smart Tank 515 & any Wi-Fi/USB Mopria printer. No web headers or footers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Invoice?") },
            text = { Text("This will delete ${inv.invoiceNumber}, restore product stock, and reverse customer ledger balances.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(s.delete, color = DueCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun PrintTotalLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Black, fontSize = if (bold) 11.5.sp else 10.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = Color.Black, fontSize = if (bold) 11.5.sp else 10.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = JetBrainsMono)
    }
}
