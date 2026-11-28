package com.novastore.admin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novastore.admin.data.Product

@Composable
fun InventoryScreen(
    products: List<Product>,
    isLoading: Boolean,
    onAdjustStock: (Product, Int) -> Unit,
    onUpdatePrice: (Product, Int, Int) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        onAdjustStock = { delta -> onAdjustStock(product, delta) },
                        onEditClick = { editingProduct = product }
                    )
                }
            }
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
    }
}

@Composable
fun ProductCard(
    product: Product,
    onAdjustStock: (Int) -> Unit,
    onEditClick: () -> Unit
) {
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
                Surface(
                    color = Color(0x2638BDF8),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = product.badge ?: "UNIVERS STORE",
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

            Spacer(Modifier.height(8.dp))

            Text(
                text = product.title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${String.format("%,d", product.priceDA).replace(',', ' ')} DA",
                        color = Color(0xFFFACC15),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (product.originalPriceDA > product.priceDA) {
                        Text(
                            text = "${String.format("%,d", product.originalPriceDA).replace(',', ' ')} DA",
                            color = Color(0xFF71717A),
                            fontSize = 12.sp
                        )
                    }
                }

                Button(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("✏️ Modifier Prix", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Divider(
                color = Color(0xFF27272A),
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ajustement Stock Live (Blink Web) :",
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
                Text("Appliquer & Synchro Supabase", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = Color.Gray)
            }
        }
    )
}
