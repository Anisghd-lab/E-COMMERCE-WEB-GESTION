package com.novastore.admin.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.novastore.admin.data.Product

@Composable
fun InventoryScreen(
    products: List<Product>,
    isLoading: Boolean,
    isUploadingPhoto: Boolean,
    onAdjustStock: (Product, Int) -> Unit,
    onUpdatePrice: (Product, Int, Int) -> Unit,
    onUploadProductPhoto: (Product, Uri) -> Unit,
    onCreateProduct: (title: String, badge: String, category: String, desc: String, priceDA: Int, origDA: Int, stock: Int, photoUri: Uri?) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var photoTargetProduct by remember { mutableStateOf<Product?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newProductPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val existingPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTargetProduct
        if (uri != null && target != null) {
            onUploadProductPhoto(target, uri)
        }
        photoTargetProduct = null
    }

    val newProductPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) newProductPhotoUri = uri
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
    ) {
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF38BDF8))
            }
        } else if (products.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun produit trouvé dans Supabase.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        onAdjustStock = { delta -> onAdjustStock(product, delta) },
                        onEditClick = { editingProduct = product },
                        onPickPhotoClick = {
                            photoTargetProduct = product
                            existingPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        }

        if (isUploadingPhoto) {
            Surface(
                color = Color(0xCC09090B),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color(0xFF38BDF8))
                    Spacer(Modifier.height(12.dp))
                    Text("☁️ Envoi vers Cloudflare R2 (10 Go)...", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        FloatingActionButton(
            onClick = {
                newProductPhotoUri = null
                showCreateDialog = true
            },
            containerColor = Color(0xFF38BDF8),
            contentColor = Color.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Nouveau Produit")
        }

        editingProduct?.let { prod ->
            EditPriceDialog(
                product = prod,
                onDismiss = { editingProduct = null },
                onConfirm = { newPrice, newOrig ->
                    onUpdatePrice(prod, newPrice, newOrig)
                    editingProduct = null
                }
            )
        }

        if (showCreateDialog) {
            CreateProductDialog(
                selectedPhotoUri = newProductPhotoUri,
                onPickPhoto = {
                    newProductPhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDismiss = { showCreateDialog = false },
                onConfirm = { title, badge, category, desc, price, orig, stock ->
                    showCreateDialog = false
                    onCreateProduct(title, badge, category, desc, price, orig, stock, newProductPhotoUri)
                }
            )
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    onAdjustStock: (Int) -> Unit,
    onEditClick: () -> Unit,
    onPickPhotoClick: () -> Unit
) {
    val imgUrl = product.imageUrl ?: product.photoUrl

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141419)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF27272A), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color(0x2638BDF8), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = product.badge,
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = if (product.stockQuantity > 0) Color(0x2610B981) else Color(0x26EF4444),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (product.stockQuantity > 0) "STOCK : ${product.stockQuantity}" else "ÉPUISÉ",
                        color = if (product.stockQuantity > 0) Color(0xFF34D399) else Color(0xFFF87171),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!imgUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imgUrl,
                        contentDescription = product.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E1E26))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${String.format("%,d", product.priceDA).replace(',', ' ')} DA",
                        color = Color(0xFFFACC15),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (product.originalPriceDA > product.priceDA) {
                        Text(
                            text = "${String.format("%,d", product.originalPriceDA).replace(',', ' ')} DA",
                            color = Color(0xFF71717A),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickPhotoClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("📷 Photo R2", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("✏️ Modifier Prix", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(
                color = Color(0xFF27272A),
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stock Live (Blink Web) :",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAdjustStock(-1) },
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFF27272A), RoundedCornerShape(8.dp))
                    ) {
                        Text("-", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "${product.stockQuantity}",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )

                    IconButton(
                        onClick = { onAdjustStock(1) },
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFF38BDF8), RoundedCornerShape(8.dp))
                    ) {
                        Text("+", color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditPriceDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var priceText by remember { mutableStateOf(product.priceDA.toString()) }
    var origPriceText by remember { mutableStateOf(product.originalPriceDA.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF18181C),
        title = {
            Text("Modifier Prix : ${product.title}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Nouveau Prix (DA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.DarkGray
                    )
                )

                OutlinedTextField(
                    value = origPriceText,
                    onValueChange = { origPriceText = it },
                    label = { Text("Prix Barré / Origine (DA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.DarkGray
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toIntOrNull() ?: product.priceDA
                    val op = origPriceText.toIntOrNull() ?: product.originalPriceDA
                    onConfirm(p, op)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
            ) {
                Text("Appliquer & Blink Web", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = Color.Gray)
            }
        }
    )
}

@Composable
fun CreateProductDialog(
    selectedPhotoUri: Uri?,
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (title: String, badge: String, category: String, desc: String, price: Int, orig: Int, stock: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("NOUVEAU DROP") }
    var category by remember { mutableStateOf("hightech") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("9500") }
    var orig by remember { mutableStateOf("12000") }
    var stock by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF18181C),
        title = { Text("➕ Nouveau Produit (R2 + Supabase)", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (selectedPhotoUri != null) "✅ Photo sélectionnée (Cloudflare R2)" else "📷 Choisir Photo Produit (R2 10 Go)",
                        color = Color(0xFF38BDF8)
                    )
                }
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("Nom du produit") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = category, onValueChange = { category = it },
                    label = { Text("Catégorie (hightech, fashion, wearables, living)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = badge, onValueChange = { badge = it },
                    label = { Text("Badge") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price, onValueChange = { price = it },
                        label = { Text("Prix (DA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = stock, onValueChange = { stock = it },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
                OutlinedTextField(
                    value = desc, onValueChange = { desc = it },
                    label = { Text("Description courte") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onConfirm(
                        title.trim(),
                        badge.trim(),
                        category.trim().lowercase().ifBlank { "hightech" },
                        desc.trim(),
                        price.toIntOrNull() ?: 5000,
                        orig.toIntOrNull() ?: (price.toIntOrNull() ?: 5000),
                        stock.toIntOrNull() ?: 10
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
            ) {
                Text("Publier Live", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = Color.Gray) }
        }
    )
}
