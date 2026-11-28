package com.novastore.admin.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.novastore.admin.data.Order
import com.novastore.admin.data.Product
import com.novastore.admin.data.SupabaseApi
import kotlinx.coroutines.launch

class DashboardActivity : ComponentActivity() {

    private var productsState = mutableStateListOf<Product>()
    private var ordersState = mutableStateListOf<Order>()
    private var isLoadingState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadAllData()

        setContent {
            DashboardApp(
                products = productsState,
                orders = ordersState,
                isLoading = isLoadingState.value,
                onRefresh = { loadAllData() },
                onAdjustStock = { prod, delta -> adjustStock(prod, delta) },
                onUpdatePrice = { prod, price, orig -> updatePrice(prod, price, orig) },
                onStatusChange = { order, status -> updateOrderStatus(order, status) },
                onFlagNoWhatsApp = { order -> flagNoWhatsApp(order) }
            )
        }
    }

    private fun loadAllData() {
        isLoadingState.value = true
        lifecycleScope.launch {
            val prodRes = SupabaseApi.getProducts()
            prodRes.onSuccess { list ->
                productsState.clear()
                productsState.addAll(list)
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur produits: ${err.message}", Toast.LENGTH_SHORT).show()
            }

            val ordRes = SupabaseApi.getOrders()
            ordRes.onSuccess { list ->
                ordersState.clear()
                ordersState.addAll(list)
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur commandes: ${err.message}", Toast.LENGTH_SHORT).show()
            }

            isLoadingState.value = false
        }
    }

    private fun adjustStock(product: Product, delta: Int) {
        val newQty = (product.stockQuantity + delta).coerceAtLeast(0)
        lifecycleScope.launch {
            val res = SupabaseApi.updateProduct(
                productId = product.id,
                newPriceDA = product.priceDA,
                newOrigPriceDA = product.originalPriceDA,
                newStock = newQty
            )
            res.onSuccess {
                val idx = productsState.indexOfFirst { it.id == product.id }
                if (idx != -1) {
                    productsState[idx] = product.copy(stockQuantity = newQty)
                }
                Toast.makeText(
                    this@DashboardActivity,
                    "⚡ Stock actualisé sur Supabase & Blink Live sur le site !",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur mise à jour: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updatePrice(product: Product, newPriceDA: Int, newOrigPriceDA: Int) {
        lifecycleScope.launch {
            val res = SupabaseApi.updateProduct(
                productId = product.id,
                newPriceDA = newPriceDA,
                newOrigPriceDA = newOrigPriceDA,
                newStock = product.stockQuantity
            )
            res.onSuccess {
                val idx = productsState.indexOfFirst { it.id == product.id }
                if (idx != -1) {
                    productsState[idx] = product.copy(priceDA = newPriceDA, originalPriceDA = newOrigPriceDA)
                }
                Toast.makeText(
                    this@DashboardActivity,
                    "⚡ Prix actualisé : ${newPriceDA} DA • Blink diffusé au site !",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur prix: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateOrderStatus(order: Order, newStatus: String) {
        lifecycleScope.launch {
            val res = SupabaseApi.updateOrderStatus(order.id, newStatus)
            res.onSuccess {
                val idx = ordersState.indexOfFirst { it.id == order.id }
                if (idx != -1) {
                    ordersState[idx] = order.copy(status = newStatus)
                }
                Toast.makeText(this@DashboardActivity, "Commande ${order.id.take(6)} : $newStatus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun flagNoWhatsApp(order: Order) {
        lifecycleScope.launch {
            val res = SupabaseApi.flagOrderNoWhatsApp(order.id)
            res.onSuccess {
                val idx = ordersState.indexOfFirst { it.id == order.id }
                if (idx != -1) {
                    ordersState[idx] = order.copy(whatsappStatus = "no_whatsapp", callRequired = true)
                }
                Toast.makeText(
                    this@DashboardActivity,
                    "⚠️ ALERTE : Client sans WhatsApp -> Mode Appel Requis activé !",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardApp(
    products: List<Product>,
    orders: List<Order>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onAdjustStock: (Product, Int) -> Unit,
    onUpdatePrice: (Product, Int, Int) -> Unit,
    onStatusChange: (Order, String) -> Unit,
    onFlagNoWhatsApp: (Order) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "E-COMMERCE WEB-GESTION",
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF10B981),
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "LIVE SYNC",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                        }
                        Text(
                            text = "Dashboard Admin Algérie • 69 Wilayas",
                            fontSize = 11.sp,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0E0E12)
                ),
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualiser",
                            tint = Color(0xFF38BDF8)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0E0E12),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Stocks & Prix") },
                    label = { Text("Stocks & Prix", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF38BDF8),
                        indicatorColor = Color(0xFF38BDF8),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                val callCount = orders.count { it.callRequired }
                                if (callCount > 0) {
                                    Badge(containerColor = Color(0xFFEF4444)) {
                                        Text("$callCount")
                                    }
                                } else if (orders.isNotEmpty()) {
                                    Badge(containerColor = Color(0xFF38BDF8)) {
                                        Text("${orders.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.List, contentDescription = "Commandes")
                        }
                    },
                    label = { Text("Commandes (69W)", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF38BDF8),
                        indicatorColor = Color(0xFF38BDF8),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )
            }
        },
        containerColor = Color(0xFF09090B)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> InventoryScreen(
                    products = products,
                    isLoading = isLoading,
                    onAdjustStock = onAdjustStock,
                    onUpdatePrice = onUpdatePrice
                )
                1 -> OrdersScreen(
                    orders = orders,
                    isLoading = isLoading,
                    onStatusChange = onStatusChange,
                    onFlagNoWhatsApp = onFlagNoWhatsApp
                )
            }
        }
    }
}
