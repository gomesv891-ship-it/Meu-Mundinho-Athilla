package com.example.ui.screens.shopping

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.ShoppingCategory
import com.example.data.local.ShoppingItemEntity
import com.example.data.repository.RestockSelectionItem
import androidx.compose.runtime.mutableStateMapOf
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.PearlCardTone
import com.example.ui.components.ProductVisualThumbnail
import com.example.ui.components.TabHistoryClockIcon
import com.example.ui.components.TabInventoryCubeIcon
import com.example.ui.components.TabRestockBellIcon
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightDeep
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftDangerContainer
import com.example.ui.theme.SoftSuccess
import com.example.ui.theme.SoftSuccessContainer
import com.example.ui.theme.SoftWarning
import com.example.ui.theme.SoftWarningContainer
import com.example.util.DateUtils
import java.util.Calendar

enum class HistoryPeriodFilter(val label: String) {
    THIS_MONTH("Este mês"),
    LAST_MONTH("Mês anterior"),
    LAST_90_DAYS("3 meses"),
    THIS_YEAR("Este ano"),
    ALL("Todo período")
}

@Composable
fun EstoqueEmCasaTabContent(
    inventory: List<HomeInventoryEntity>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    onAddClick: () -> Unit,
    onEdit: (HomeInventoryEntity) -> Unit,
    onDelete: (HomeInventoryEntity) -> Unit,
    onAdjustQuantity: (HomeInventoryEntity, Double) -> Unit,
    onSendToShoppingList: (HomeInventoryEntity) -> Unit
) {
    val filtered = remember(inventory, selectedCategory) {
        if (selectedCategory == null) inventory
        else inventory.filter { it.category == selectedCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Blue glass header container matching Compras identity
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, Color(0x66A8C7FF)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xD82A5CC6), Color(0xE0163E96)))
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            TabInventoryCubeIcon(size = 20.dp)
                        }
                        Column {
                            Text(
                                text = "Estoque em Casa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            val lowCount = inventory.count { it.isLowStock }
                            Text(
                                text = if (inventory.isEmpty()) "Nenhum produto cadastrado"
                                else "${inventory.size} ${if (inventory.size == 1) "produto" else "produtos"} • $lowCount em estoque baixo",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDCE8FF)
                            )
                        }
                    }

                    GoldBorderedAddButton(
                        text = "Adicionar",
                        testTag = "inventory_add_button",
                        onClick = onAddClick
                    )
                }

                // Category filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldBright,
                            selectedLabelColor = InkNavyDark,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            labelColor = Color.White
                        ),
                        border = null,
                        modifier = Modifier.testTag("inventory_filter_all")
                    )
                    ShoppingCategory.all.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            label = { Text(ShoppingCategory.label(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldBright,
                                selectedLabelColor = InkNavyDark,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                labelColor = Color.White
                            ),
                            border = null,
                            modifier = Modifier.testTag("inventory_filter_${cat.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TabInventoryCubeIcon(size = 38.dp)
                    Text(
                        text = if (selectedCategory == null) "Seu estoque em casa está vazio"
                        else "Nenhum produto em ${ShoppingCategory.label(selectedCategory!!)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavyDark
                    )
                    Text(
                        text = "Cadastre o que já existe em casa para acompanhar consumo, validade e alertas de reposição.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cadastrar produto")
                    }
                }
            }
        } else {
            val now = System.currentTimeMillis()
            val fifteenDaysMillis = 15L * 24L * 60L * 60L * 1000L

            filtered.forEach { item ->
                val isOut = item.quantity <= 0.0
                val isLow = item.isLowStock
                val expMillis = item.expirationDateMillis
                val isExpired = expMillis != null && expMillis < now
                val isExpiringSoon = expMillis != null && !isExpired && (expMillis - now) <= fifteenDaysMillis

                AthillaPearlCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_card_${item.id}"),
                    cornerRadius = 20.dp,
                    elevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductVisualThumbnail(
                                name = item.name,
                                category = item.category,
                                photoUri = item.photoUri,
                                size = 42.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InkNavyDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ShoppingCategory.label(item.category)} • Mínimo: ${ShoppingCategory.formatQuantity(item.minQuantity, item.unit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                                if (expMillis != null) {
                                    Text(
                                        text = when {
                                            isExpired -> "Validade vencida em ${DateUtils.formatDayMonthYear(expMillis)}"
                                            isExpiringSoon -> "Vence em breve: ${DateUtils.formatDayMonthYear(expMillis)}"
                                            else -> "Validade: ${DateUtils.formatDayMonthYear(expMillis)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isExpired || isExpiringSoon) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isExpired -> SoftDanger
                                            isExpiringSoon -> SoftWarning
                                            else -> InkNavyMuted
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEdit(item) },
                                modifier = Modifier.testTag("inventory_edit_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar ${item.name}", tint = NightRoyal)
                            }
                            IconButton(
                                onClick = { onDelete(item) },
                                modifier = Modifier.testTag("inventory_delete_${item.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir ${item.name}", tint = SoftDanger)
                            }
                        }

                        HorizontalDivider(color = CardDividerBlue.copy(alpha = 0.35f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isOut -> SoftDangerContainer
                                        isLow -> SoftWarningContainer
                                        else -> Color(0xFFC8F1BA)
                                    }
                                ) {
                                    Text(
                                        text = ShoppingCategory.formatQuantity(item.quantity, item.unit),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            isOut -> SoftDanger
                                            isLow -> SoftWarning
                                            else -> Color(0xFF1D5E2A)
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                if (isLow) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isOut) SoftDangerContainer else SoftWarningContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = if (isOut) SoftDanger else SoftWarning,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isOut) "Esgotado" else "Estoque baixo",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isOut) SoftDanger else SoftWarning
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick consumption / restock steppers (full 48.dp touch targets)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSendToShoppingList(item) },
                                    modifier = Modifier.testTag("inventory_to_list_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.AddShoppingCart,
                                        contentDescription = "Enviar ${item.name} para Lista de Compras",
                                        tint = NightRoyal
                                    )
                                }
                                IconButton(
                                    onClick = { onAdjustQuantity(item, -1.0) },
                                    enabled = item.quantity > 0.0,
                                    modifier = Modifier.testTag("inventory_dec_${item.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(CardTopIce)
                                            .border(1.dp, CardDividerBlue, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = "Registrar consumo de ${item.name}",
                                            tint = InkNavyDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onAdjustQuantity(item, 1.0) },
                                    modifier = Modifier.testTag("inventory_inc_${item.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(NightRoyal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "Adicionar reposição de ${item.name}",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoricoTabContent(
    history: List<PurchaseHistoryEntity>,
    onAddClick: () -> Unit,
    onEdit: (PurchaseHistoryEntity) -> Unit,
    onDelete: (PurchaseHistoryEntity) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(HistoryPeriodFilter.ALL) }

    val filteredHistory = remember(history, selectedPeriod) {
        val now = Calendar.getInstance()
        history.filter { entry ->
            val cal = Calendar.getInstance().apply { timeInMillis = entry.purchaseDateMillis }
            when (selectedPeriod) {
                HistoryPeriodFilter.THIS_MONTH ->
                    cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                        cal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
                HistoryPeriodFilter.LAST_MONTH -> {
                    val last = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                    cal.get(Calendar.YEAR) == last.get(Calendar.YEAR) &&
                        cal.get(Calendar.MONTH) == last.get(Calendar.MONTH)
                }
                HistoryPeriodFilter.LAST_90_DAYS -> {
                    val cutoff = now.timeInMillis - 90L * 24L * 60L * 60L * 1000L
                    entry.purchaseDateMillis >= cutoff
                }
                HistoryPeriodFilter.THIS_YEAR ->
                    cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                HistoryPeriodFilter.ALL -> true
            }
        }
    }

    val totalSpentCents = remember(filteredHistory) {
        filteredHistory.sumOf { it.amountPaidCents }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Summary total spent card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xE02556C0), Color(0xEB10307A)))
                )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Total gasto (${selectedPeriod.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE8FF)
                        )
                        Text(
                            text = DateUtils.formatCurrencyBrl(totalSpentCents),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldLight,
                            modifier = Modifier.testTag("history_period_total")
                        )
                        Text(
                            text = "${filteredHistory.size} ${if (filteredHistory.size == 1) "compra registrada" else "compras registradas"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE8FF)
                        )
                    }

                    GoldBorderedAddButton(
                        text = "Registrar",
                        testTag = "history_add_button",
                        onClick = onAddClick
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HistoryPeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldBright,
                                selectedLabelColor = InkNavyDark,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                labelColor = Color.White
                            ),
                            border = null,
                            modifier = Modifier.testTag("history_period_${period.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TabHistoryClockIcon(size = 36.dp)
                    Text(
                        text = "Nenhuma compra neste período",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavyDark
                    )
                    Text(
                        text = "Quando você marcar um produto como comprado ou registrar manualmente, o histórico e os gastos aparecerão aqui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                }
            }
        } else {
            filteredHistory.forEach { entry ->
                AthillaPearlCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_card_${entry.id}"),
                    cornerRadius = 18.dp,
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductVisualThumbnail(
                            name = entry.productName,
                            category = entry.category,
                            photoUri = null,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.productName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkNavyDark
                            )
                            Text(
                                text = "${ShoppingCategory.formatQuantity(entry.quantity, entry.unit)} • ${ShoppingCategory.label(entry.category)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                            Text(
                                text = "Comprado em ${DateUtils.formatDayMonthYear(entry.purchaseDateMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkNavyMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DateUtils.formatCurrencyBrl(entry.amountPaidCents),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NightRoyal
                            )
                            Row {
                                IconButton(
                                    onClick = { onEdit(entry) },
                                    modifier = Modifier.testTag("history_edit_${entry.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar compra", tint = NightRoyal, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = { onDelete(entry) },
                                    modifier = Modifier.testTag("history_delete_${entry.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir compra", tint = SoftDanger, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class RestockCandidate(
    val key: String,
    val name: String,
    val category: String,
    val unit: String,
    val defaultQuantity: Double,
    val notes: String,
    val photoUri: String?,
    val isLowStock: Boolean,
    val inventoryItem: HomeInventoryEntity? = null,
    val subtitle: String
)

@Composable
fun ReposicaoTabContent(
    inventory: List<HomeInventoryEntity>,
    shoppingItems: List<ShoppingItemEntity>,
    purchaseHistory: List<PurchaseHistoryEntity>,
    settings: AppSettings,
    onUpdateRestockSettings: (Boolean, Int, Int) -> Unit,
    onSendTestReminder: () -> Result<Unit>,
    onEditMinQuantity: (HomeInventoryEntity) -> Unit,
    onAddRestockSelections: (List<RestockSelectionItem>) -> Unit,
    onQuickAddShoppingItem: () -> Unit
) {
    var showTimeDialog by remember { mutableStateOf(false) }
    var reminderFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }
    val desiredQtyMap = remember { mutableStateMapOf<String, Double>() }

    val lowStockItems = remember(inventory) { inventory.filter { it.isLowStock } }
    val pendingByKey = remember(shoppingItems) {
        shoppingItems
            .filter { !it.isPurchased }
            .associateBy { "${it.name.trim().lowercase()}|${it.unit.trim().lowercase()}" }
    }

    val candidates = remember(inventory, purchaseHistory) {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<RestockCandidate>()

        fun makeKey(name: String, unit: String): String =
            "${name.trim().lowercase()}|${unit.trim().lowercase()}"

        // 1. Low-stock items first
        inventory.filter { it.isLowStock }.forEach { item ->
            val key = makeKey(item.name, item.unit)
            if (seen.add(key)) {
                val needed = (item.minQuantity - item.quantity).coerceAtLeast(1.0)
                result.add(
                    RestockCandidate(
                        key = key,
                        name = item.name,
                        category = item.category,
                        unit = item.unit,
                        defaultQuantity = needed,
                        notes = item.notes,
                        photoUri = item.photoUri,
                        isLowStock = true,
                        inventoryItem = item,
                        subtitle = "Atual: ${ShoppingCategory.formatQuantity(item.quantity, item.unit)} • Mínimo: ${ShoppingCategory.formatQuantity(item.minQuantity, item.unit)}"
                    )
                )
            }
        }

        // 2. Healthy inventory items (user can still select them to buy again)
        inventory.filter { !it.isLowStock }.forEach { item ->
            val key = makeKey(item.name, item.unit)
            if (seen.add(key)) {
                result.add(
                    RestockCandidate(
                        key = key,
                        name = item.name,
                        category = item.category,
                        unit = item.unit,
                        defaultQuantity = 1.0,
                        notes = item.notes,
                        photoUri = item.photoUri,
                        isLowStock = false,
                        inventoryItem = item,
                        subtitle = "Em casa: ${ShoppingCategory.formatQuantity(item.quantity, item.unit)} • Mínimo: ${ShoppingCategory.formatQuantity(item.minQuantity, item.unit)}"
                    )
                )
            }
        }

        // 3. Previously purchased items from Histórico not currently in inventory
        purchaseHistory.forEach { entry ->
            val key = makeKey(entry.productName, entry.unit)
            if (seen.add(key)) {
                result.add(
                    RestockCandidate(
                        key = key,
                        name = entry.productName,
                        category = entry.category,
                        unit = entry.unit,
                        defaultQuantity = entry.quantity.coerceAtLeast(1.0),
                        notes = entry.notes,
                        photoUri = null,
                        isLowStock = false,
                        inventoryItem = null,
                        subtitle = "Comprado em ${DateUtils.formatDayMonthYear(entry.purchaseDateMillis)} • ${ShoppingCategory.label(entry.category)}"
                    )
                )
            }
        }

        result
    }

    val selectedCandidates = candidates.filter { selectedMap[it.key] == true }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Native Restock Reminders Config Card
        AthillaPearlCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            tone = PearlCardTone.WARM_PEARL
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TabRestockBellIcon(size = 28.dp, showDot = lowStockItems.isNotEmpty())
                        Column {
                            Text(
                                text = "Lembretes de Reposição",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkNavyDark
                            )
                            Text(
                                text = "Avisar quando produtos do Athilla atingirem o estoque mínimo",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                        }
                    }
                    Switch(
                        checked = settings.restockRemindersEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateRestockSettings(
                                enabled,
                                settings.restockReminderHour,
                                settings.restockReminderMinute
                            )
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal),
                        modifier = Modifier.testTag("restock_reminder_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showTimeDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Horário: %02d:%02d".format(settings.restockReminderHour, settings.restockReminderMinute))
                    }
                    Button(
                        onClick = {
                            val res = onSendTestReminder()
                            reminderFeedback = res.fold(
                                onSuccess = { true to "Lembrete de reposição enviado!" },
                                onFailure = { false to (it.message ?: "Ative as permissões de notificação nas Configurações.") }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("restock_test_notification_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Testar")
                    }
                }

                reminderFeedback?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) SoftSuccessContainer else SoftWarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ok) SoftSuccess else SoftWarning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 2. Interactive Selection & Quantity Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reposição de produtos (${candidates.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Selecione os itens, ajuste a quantidade e envie para a Lista de Compras",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDCE8FF)
                )
            }
            Spacer(Modifier.width(8.dp))
            GoldBorderedAddButton(
                text = "Novo",
                testTag = "restock_add_new_product_button",
                onClick = onQuickAddShoppingItem
            )
        }

        // Batch Add Selected Products Banner
        if (selectedCandidates.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, GoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xE82A5CC6), Color(0xF011307A)))
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${selectedCandidates.size} ${if (selectedCandidates.size == 1) "produto selecionado" else "produtos selecionados"} para reposição",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldLight
                    )
                    Button(
                        onClick = {
                            val requests = selectedCandidates.map { c ->
                                RestockSelectionItem(
                                    name = c.name,
                                    category = c.category,
                                    quantity = desiredQtyMap[c.key] ?: c.defaultQuantity,
                                    unit = c.unit,
                                    notes = c.notes,
                                    photoUri = c.photoUri
                                )
                            }
                            onAddRestockSelections(requests)
                            selectedCandidates.forEach { selectedMap.remove(it.key) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = InkNavyDark
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restock_add_selected_button")
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Adicionar selecionados à Lista de Compras",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Nenhum produto para repor ainda",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavyDark
                    )
                    Text(
                        text = "Cadastre itens no Estoque em Casa, marque compras no Histórico ou toque em + Novo para adicionar direto à Lista de Compras.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onQuickAddShoppingItem,
                        colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("restock_empty_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Adicionar produto à Lista")
                    }
                }
            }
        } else {
            candidates.forEach { candidate ->
                val isSelected = selectedMap[candidate.key] == true
                val desiredQty = desiredQtyMap[candidate.key] ?: candidate.defaultQuantity
                val pendingItem = pendingByKey[candidate.key]
                val inv = candidate.inventoryItem
                val tagSuffix = inv?.id?.toString() ?: candidate.key.replace("|", "_").replace(" ", "_")

                AthillaPearlCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (candidate.isLowStock && inv != null) "restock_low_card_${inv.id}" else "restock_card_$tagSuffix"),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Selection checkbox (48.dp touch target)
                            IconButton(
                                onClick = { selectedMap[candidate.key] = !isSelected },
                                modifier = Modifier.testTag("restock_select_$tagSuffix")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) NightRoyal else Color.White)
                                        .border(
                                            width = 1.7.dp,
                                            color = if (isSelected) NightRoyal else Color(0xFF425E96),
                                            shape = RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Desmarcar ${candidate.name}",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            ProductVisualThumbnail(candidate.name, candidate.category, candidate.photoUri, size = 38.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = candidate.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InkNavyDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (candidate.isLowStock) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (inv != null && inv.quantity <= 0.0) SoftDangerContainer else SoftWarningContainer
                                        ) {
                                            Text(
                                                text = if (inv != null && inv.quantity <= 0.0) "Esgotado" else "Acabando",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (inv != null && inv.quantity <= 0.0) SoftDanger else SoftWarning,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = candidate.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (candidate.isLowStock) SoftWarning else InkNavyMuted,
                                    fontWeight = if (candidate.isLowStock) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (pendingItem != null) {
                                    Text(
                                        text = "Já na lista: ${ShoppingCategory.formatQuantity(pendingItem.quantity, pendingItem.unit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftSuccess
                                    )
                                }
                            }
                            if (inv != null) {
                                OutlinedButton(
                                    onClick = { onEditMinQuantity(inv) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("restock_min_${inv.id}")
                                ) {
                                    Text("Mínimo")
                                }
                            }
                        }

                        if (candidate.isLowStock && inv != null) {
                            val ratio = if (inv.minQuantity > 0.0) {
                                (inv.quantity / inv.minQuantity).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = if (inv.quantity <= 0.0) SoftDanger else SoftWarning,
                                trackColor = CardTopIce,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }

                        // Desired quantity selector row + direct add button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Qtd.:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkNavyMuted
                                )
                                IconButton(
                                    onClick = {
                                        val next = (desiredQty - 1.0).coerceAtLeast(1.0)
                                        desiredQtyMap[candidate.key] = next
                                    },
                                    enabled = desiredQty > 1.0,
                                    modifier = Modifier.testTag("restock_qty_dec_$tagSuffix")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(CardTopIce)
                                            .border(1.dp, CardDividerBlue, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Diminuir quantidade", tint = InkNavyDark, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CardTopIce,
                                    modifier = Modifier.testTag("restock_qty_val_$tagSuffix")
                                ) {
                                    Text(
                                        text = ShoppingCategory.formatQuantity(desiredQty, candidate.unit),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InkNavyDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        desiredQtyMap[candidate.key] = desiredQty + 1.0
                                    },
                                    modifier = Modifier.testTag("restock_qty_inc_$tagSuffix")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(NightRoyal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Aumentar quantidade", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onAddRestockSelections(
                                        listOf(
                                            RestockSelectionItem(
                                                name = candidate.name,
                                                category = candidate.category,
                                                quantity = desiredQty,
                                                unit = candidate.unit,
                                                notes = candidate.notes,
                                                photoUri = candidate.photoUri
                                            )
                                        )
                                    )
                                    selectedMap.remove(candidate.key)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag(
                                    if (inv != null) "restock_add_to_list_${inv.id}" else "restock_add_to_list_$tagSuffix"
                                )
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (pendingItem != null) "Somar" else "Adicionar")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        RestockReminderTimeDialog(
            initialHour = settings.restockReminderHour,
            initialMinute = settings.restockReminderMinute,
            onDismiss = { showTimeDialog = false },
            onSave = { h, m ->
                onUpdateRestockSettings(settings.restockRemindersEnabled, h, m)
                showTimeDialog = false
            }
        )
    }
}

@Composable
internal fun GoldBorderedAddButton(
    text: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = NightDeep,
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich))
        ),
        shadowElevation = 6.dp,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
    }
}
