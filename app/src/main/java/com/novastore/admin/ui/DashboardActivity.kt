package com.novastore.admin.ui

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Palette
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
import com.novastore.admin.config.ClientConfig
import com.novastore.admin.data.Order
import com.novastore.admin.data.Product
import com.novastore.admin.data.R2StorageApi
import com.novastore.admin.data.StoreSettings
import com.novastore.admin.data.SupabaseApi
import kotlinx.coroutines.launch

class DashboardActivity : ComponentActivity() {

    private var productsState = mutableStateListOf<Product>()
    private var ordersState = mutableStateListOf<Order>()
    private var storeSettingsState = mutableStateOf<StoreSettings?>(null)
    private var isLoadingState = mutableStateOf(false)
    private var isUploadingPhotoState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadAllData()

        setContent {
            DashboardApp(
                products = productsState,
                orders = ordersState,
                storeSettings = storeSettingsState.value,
                isLoading = isLoadingState.value,
                isUploadingPhoto = isUploadingPhotoState.value,
                onRefresh = { loadAllData() },
                onAdjustStock = { prod, delta -> adjustStock(prod, delta) },
                onUpdatePrice = { prod, price, orig -> updatePrice(prod, price, orig) },
                onUploadProductPhoto = { prod, uri -> uploadProductPhoto(prod, uri) },
                onCreateProduct = { title, badge, cat, desc, price, orig, stock, uri ->
                    createProduct(title, badge, cat, desc, price, orig, stock, uri)
                },
                onUpdateStoreSettings = { name, color, phone -> updateStoreBranding(name, color, phone) },
                onStatusChange = { order, status -> updateOrderStatus(order, status) },
                onFlagNoWhatsApp = { order -> flagNoWhatsApp(order) }
            )
        }
    }

    private fun loadAllData() {
        isLoadingState.value = true
        lifecycleScope.launch {
            SupabaseApi.getStoreSettings().onSuccess { settings ->
                storeSettingsState.value = settings
            }

            SupabaseApi.getProducts().onSuccess { list ->
                productsState.clear()
                productsState.addAll(list)
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur produits: ${err.message}", Toast.LENGTH_SHORT).show()
            }

            SupabaseApi.getOrders().onSuccess { list ->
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
                if (idx != -1) productsState[idx] = product.copy(stockQuantity = newQty)
                Toast.makeText(this@DashboardActivity, "⚡ Stock actualisé & Blink Live sur le site !", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur stock: ${err.message}", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this@DashboardActivity, "⚡ Prix actualisé : $newPriceDA DA • Blink Live !", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur prix: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun uploadProductPhoto(product: Product, uri: Uri) {
        isUploadingPhotoState.value = true
        lifecycleScope.launch {
            val upRes = R2StorageApi.uploadImageFromUri(this@DashboardActivity, uri, "products")
            upRes.onSuccess { cdnUrl ->
                val dbRes = SupabaseApi.updateProduct(
                    productId = product.id,
                    newPriceDA = product.priceDA,
                    newOrigPriceDA = product.originalPriceDA,
                    newStock = product.stockQuantity,
                    imageUrl = cdnUrl
                )
                dbRes.onSuccess {
                    val idx = productsState.indexOfFirst { it.id == product.id }
                    if (idx != -1) {
                        productsState[idx] = product.copy(imageUrl = cdnUrl, photoUrl = cdnUrl)
                    }
                    Toast.makeText(this@DashboardActivity, "☁️ Photo envoyée sur R2 & mise à jour live !", Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur upload R2: ${err.message}", Toast.LENGTH_LONG).show()
            }
            isUploadingPhotoState.value = false
        }
    }

    private fun createProduct(
        title: String,
        badge: String,
        categorySlug: String,
        description: String,
        priceDA: Int,
        origPriceDA: Int,
        stock: Int,
        photoUri: Uri?
    ) {
        isUploadingPhotoState.value = true
        lifecycleScope.launch {
            var cdnUrl: String? = null
            if (photoUri != null) {
                R2StorageApi.uploadImageFromUri(this@DashboardActivity, photoUri, "products")
                    .onSuccess { cdnUrl = it }
            }

            SupabaseApi.createProduct(
                title = title,
                badge = badge,
                categorySlug = categorySlug,
                description = description,
                priceDA = priceDA,
                origPriceDA = origPriceDA,
                stock = stock,
                imageUrl = cdnUrl
            ).onSuccess { created ->
                productsState.add(0, created)
                Toast.makeText(this@DashboardActivity, "⚡ Nouveau produit publié & Blink Live !", Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                Toast.makeText(this@DashboardActivity, "Erreur création: ${err.message}", Toast.LENGTH_LONG).show()
            }
            isUploadingPhotoState.value = false
        }
    }

    private fun updateStoreBranding(name: String, primaryColor: String, whatsappPhone: String) {
        val current = storeSettingsState.value ?: return
        lifecycleScope.launch {
            SupabaseApi.updateStoreSettings(current.id, name, primaryColor, whatsappPhone)
                .onSuccess {
                    storeSettingsState.value = current.copy(
                        storeName = name,
                        primaryColor = primaryColor,
                        whatsappPhone = whatsappPhone
                    )
                    Toast.makeText(this@DashboardActivity, "🎨 Boutique $name mise à jour en direct !", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun updateOrderStatus(order: Order, newStatus: String) {
        lifecycleScope.launch {
            SupabaseApi.updateOrderStatus(order.id, newStatus).onSuccess {
                val idx = ordersState.indexOfFirst { it.id == order.id }
                if (idx != -1) ordersState[idx] = order.copy(status = newStatus)
                Toast.makeText(this@DashboardActivity, "Commande ${order.id.take(6)} : $newStatus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun flagNoWhatsApp(order: Order) {
        lifecycleScope.launch {
            SupabaseApi.flagOrderNoWhatsApp(order.id).onSuccess {
                val idx = ordersState.indexOfFirst { it.id == order.id }
                if (idx != -1) ordersState[idx] = order.copy(whatsappStatus = "no_whatsapp", callRequired = true)
                Toast.makeText(this@DashboardActivity, "⚠️ ALERTE : Appel direct requis activé !", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardApp(
    products: List<Product>,
    orders: List<Order>,
    storeSettings: StoreSettings?,
    isLoading: Boolean,
    isUploadingPhoto: Boolean,
    onRefresh: () -> Unit,
    onAdjustStock: (Product, Int) -> Unit,
    onUpdatePrice: (Product, Int, Int) -> Unit,
    onUploadProductPhoto: (Product, Uri) -> Unit,
    onCreateProduct: (String, String, String, String, Int, Int, Int, Uri?) -> Unit,
    onUpdateStoreSettings: (String, String, String) -> Unit,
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
                            Surface(shape = CircleShape, color = Color(0xFF10B981), modifier = Modifier.size(8.dp)) {}
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "R2 + SUPABASE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399)
                            )
                        }
                        Text(
                            text = "${storeSettings?.storeName ?: ClientConfig.DEFAULT_STORE_NAME} • Stockage 10 Go R2",
                            fontSize = 11.sp,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0E0E12)),
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Actualiser", tint = Color(0xFF38BDF8))
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0E0E12), tonalElevation = 8.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Produits") },
                    label = { Text("Produits & R2", fontWeight = FontWeight.Bold) },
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
                                    Badge(containerColor = Color(0xFFEF4444)) { Text("$callCount") }
                                } else if (orders.isNotEmpty()) {
                                    Badge(containerColor = Color(0xFF38BDF8)) { Text("${orders.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Commandes")
                        }
                    },
                    label = { Text("Commandes", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF38BDF8),
                        indicatorColor = Color(0xFF38BDF8),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Palette, contentDescription = "Boutique") },
                    label = { Text("Boutique", fontWeight = FontWeight.Bold) },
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> InventoryScreen(
                    products = products,
                    isLoading = isLoading,
                    isUploadingPhoto = isUploadingPhoto,
                    onAdjustStock = onAdjustStock,
                    onUpdatePrice = onUpdatePrice,
                    onUploadProductPhoto = onUploadProductPhoto,
                    onCreateProduct = onCreateProduct
                )
                1 -> OrdersScreen(
                    orders = orders,
                    isLoading = isLoading,
                    onStatusChange = onStatusChange,
                    onFlagNoWhatsApp = onFlagNoWhatsApp
                )
                2 -> StoreBrandingScreen(
                    settings = storeSettings,
                    onSave = onUpdateStoreSettings
                )
            }
        }
    }
}

@Composable
fun StoreBrandingScreen(
    settings: StoreSettings?,
    onSave: (String, String, String) -> Unit
) {
    var name by remember(settings) { mutableStateOf(settings?.storeName ?: ClientConfig.DEFAULT_STORE_NAME) }
    var colorHex by remember(settings) { mutableStateOf(settings?.primaryColor ?: "#38bdf8") }
    var phone by remember(settings) { mutableStateOf(settings?.whatsappPhone ?: "213550000000") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("🎨 Personnalisation Boutique Live", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text("Toute modification ici change instantanément le nom et la couleur sur le site web.", color = Color.Gray, fontSize = 12.sp)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nom de la Boutique") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        OutlinedTextField(
            value = colorHex,
            onValueChange = { colorHex = it },
            label = { Text("Couleur Accent Principale (Hex)") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Numéro WhatsApp Support") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Button(
            onClick = { onSave(name.trim(), colorHex.trim(), phone.trim()) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("💾 Appliquer sur le Site en Direct", color = Color.Black, fontWeight = FontWeight.Black)
        }
    }
}
