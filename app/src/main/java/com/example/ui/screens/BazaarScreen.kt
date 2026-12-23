package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BazaarSummaryItem
import com.example.data.BudgetEngine
import com.example.data.OdishaStaples
import com.example.ui.viewmodel.OdiBiteUiState
import java.util.Locale

@Composable
fun BazaarScreen(
    state: OdiBiteUiState,
    onSelectWeekFilter: (Int?) -> Unit,
    onTogglePurchased: (String, Boolean) -> Unit,
    onUpdateCustomPrice: (String, Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingItem by remember { mutableStateOf<BazaarSummaryItem?>(null) }

    val grouped = remember(state.bazaarItems) {
        state.bazaarItems.groupBy { it.staple.category }
    }
    val progress = if (state.bazaarItems.isNotEmpty()) {
        state.bazaarPurchasedCount.toFloat() / state.bazaarItems.size.toFloat()
    } else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Odisha Bazaar List",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap the pencil icon to match your local Unit-1 / haat prices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual flatlay header card with totals
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_bazaar_basket_1797734781806),
                        contentDescription = stringResource(R.string.desc_bazaar_basket),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    )
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Estimated Total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = BudgetEngine.formatInr(state.bazaarTotalCostInr),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${state.bazaarPurchasedCount}/${state.bazaarItems.size} bought",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Spent: ${BudgetEngine.formatInr(state.bazaarPurchasedCostInr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }

        // Scope filter: Month or Week 1..4
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options: List<Pair<Int?, String>> = listOf(
                    null to "Full Month",
                    1 to "Week 1",
                    2 to "Week 2",
                    3 to "Week 3",
                    4 to "Week 4"
                )
                items(options) { (week, label) ->
                    FilterChip(
                        selected = state.bazaarWeekFilter == week,
                        onClick = { onSelectWeekFilter(week) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("bazaar_filter_${week ?: "month"}")
                    )
                }
            }
        }

        grouped.forEach { (category, itemsList) ->
            item(key = "cat_${category.name}") {
                val catTotal = itemsList.sumOf { it.estimatedCostInr }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = BudgetEngine.formatInr(catTotal),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            items(itemsList, key = { it.staple.key }) { item ->
                BazaarRow(
                    item = item,
                    onToggle = { onTogglePurchased(item.staple.key, !item.purchased) },
                    onEditPrice = { editingItem = item }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    editingItem?.let { item ->
        EditLocalPriceDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { newPrice ->
                onUpdateCustomPrice(item.staple.key, newPrice)
                editingItem = null
            }
        )
    }
}

@Composable
private fun BazaarRow(
    item: BazaarSummaryItem,
    onToggle: () -> Unit,
    onEditPrice: () -> Unit
) {
    val qtyText = OdishaStaples.formatQuantity(item.totalQuantity, item.staple.unit)
    val unitRateText = "₹${String.format(Locale.US, "%.1f", item.effectiveUnitPrice).removeSuffix(".0")}/${item.staple.unit}"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.purchased) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .testTag("bazaar_item_${item.staple.key}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.purchased,
                onCheckedChange = { onToggle() }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.staple.name,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (item.purchased) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$qtyText • $unitRateText${if (item.hasCustomPrice) " (custom)" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.hasCustomPrice) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = BudgetEngine.formatInr(item.estimatedCostInr),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onEditPrice,
                modifier = Modifier.testTag("edit_price_${item.staple.key}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit local price for ${item.staple.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EditLocalPriceDialog(
    item: BazaarSummaryItem,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var priceInput by remember(item.staple.key) {
        mutableStateOf(
            String.format(Locale.US, "%.1f", item.effectiveUnitPrice).removeSuffix(".0")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Local Rate: ${item.staple.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Odisha baseline: ₹${item.staple.defaultUnitPriceInr.toInt()}/${item.staple.unit}. Updating this recalculates all matching meals and monthly cost.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { raw ->
                        priceInput = raw.filter { it.isDigit() || it == '.' }.take(7)
                    },
                    label = { Text("Price per ${item.staple.unit} (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            Row {
                if (item.hasCustomPrice) {
                    TextButton(onClick = { onSave(null) }) { Text("Reset") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = priceInput.toDoubleOrNull()
                    if (parsed != null && parsed in 1.0..2000.0) {
                        onSave(parsed)
                    }
                }
            ) {
                Text("Update")
            }
        }
    )
}
