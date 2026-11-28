package com.novastore.admin.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novastore.admin.agent.WhatsAppAgent
import com.novastore.admin.data.Order

@Composable
fun OrdersScreen(
    orders: List<Order>,
    isLoading: Boolean,
    onStatusChange: (Order, String) -> Unit,
    onFlagNoWhatsApp: (Order) -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("all") }

    val filteredOrders = remember(orders, selectedFilter) {
        when (selectedFilter) {
            "pending" -> orders.filter { it.status == "pending" }
            "confirmed" -> orders.filter { it.status == "confirmed" }
            "call_required" -> orders.filter { it.callRequired }
            else -> orders
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
    ) {
        // Filter Chips Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "all" to "📦 Toutes (${orders.size})",
                "pending" to "⏳ En attente (${orders.count { it.status == "pending" }})",
                "confirmed" to "✅ Confirmées (${orders.count { it.status == "confirmed" }})",
                "call_required" to "⚠️ Appel Requis (${orders.count { it.callRequired }})"
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF38BDF8),
                        selectedLabelColor = Color.Black,
                        containerColor = Color(0xFF18181C),
                        labelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == key,
                        borderColor = Color(0xFF27272A)
                    )
                )
            }
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF38BDF8))
            }
        } else if (filteredOrders.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucune commande dans cette catégorie.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    OrderCard(
                        context = context,
                        order = order,
                        onStatusChange = { newStatus -> onStatusChange(order, newStatus) },
                        onFlagNoWhatsApp = { onFlagNoWhatsApp(order) }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderCard(
    context: Context,
    order: Order,
    onStatusChange: (String) -> Unit,
    onFlagNoWhatsApp: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (order.callRequired) Color(0xFFEF4444) else Color(0xFF27272A),
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Customer Name & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "👤 ${order.customerName}",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = when (order.status) {
                        "confirmed" -> Color(0x2610B981)
                        "delivered" -> Color(0x2638BDF8)
                        else -> Color(0x26FACC15)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        color = when (order.status) {
                            "confirmed" -> Color(0xFF34D399)
                            "delivered" -> Color(0xFF38BDF8)
                            else -> Color(0xFFFACC15)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Wilaya & Address Line (69 Wilayas Express)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "📍 ${order.wilaya}",
                    color = Color(0xFF38BDF8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!order.commune.isNullOrBlank()) {
                    Text(
                        text = " • ${order.commune}",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }
            }
            Text(
                text = order.address,
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            // Phone Line
            Text(
                text = "📞 Téléphone : ${order.customerPhone}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp)
            )

            // Total DA Line
            Text(
                text = "💵 Total : ${String.format("%,d", order.totalPriceDA).replace(',', ' ')} DA (C.O.D)",
                color = Color(0xFFFACC15),
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Fallback Banner if WhatsApp is not available or failed
            if (order.callRequired) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color(0x33EF4444),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "⚠️ CLIENT SANS WHATSAPP — APPEL DIRECT REQUIS !",
                            color = Color(0xFFF87171),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { WhatsAppAgent.callCustomer(context, order.customerPhone) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📞 Appeler le client (${order.customerPhone})", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Divider(color = Color(0xFF27272A), modifier = Modifier.padding(vertical = 12.dp))

            // Action Buttons Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // WhatsApp Button
                Button(
                    onClick = {
                        WhatsAppAgent.launchWhatsAppConfirmation(
                            context = context,
                            order = order,
                            onNoWhatsApp = onFlagNoWhatsApp
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("📲 WhatsApp", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // If no WhatsApp has not been flagged yet, allow manual trigger
                if (!order.callRequired) {
                    OutlinedButton(
                        onClick = onFlagNoWhatsApp,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFEF4444)))
                    ) {
                        Text("❌ Pas WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Status Confirm Button
                if (order.status == "pending") {
                    Button(
                        onClick = { onStatusChange("confirmed") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("✅ Valider", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else if (order.status == "confirmed") {
                    Button(
                        onClick = { onStatusChange("shipped") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🚚 Expédier", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
