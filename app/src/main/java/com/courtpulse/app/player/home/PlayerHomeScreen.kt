package com.courtpulse.app.player.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerBottomBar
import com.courtpulse.app.player.components.PlayerChip
import com.courtpulse.app.player.components.PlayerEmptyState
import com.courtpulse.app.player.components.PlayerFieldCard
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTextField
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerFieldUi

/**
 * شاشة Player 4 من 11: الرئيسية / قائمة الملاعب (التصميم: 4._courts_list.html).
 * البحث والفلاتر (المنطقة / السعر / متاح الآن) شغالة محليًا على Mock Data.
 * TODO(Backend): جلب الملاعب approved فقط من Firestore عبر PlayerHomeViewModel.
 */
@Composable
fun PlayerHomeScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (fieldId: String) -> Unit,
    onFieldClick: (fieldId: String) -> Unit,
    onBookField: (fieldId: String) -> Unit,
    onTabSelected: (PlayerTab) -> Unit,
    fields: List<PlayerFieldUi> = MockPlayerData.fields
) {
    var query by rememberSaveable { mutableStateOf("") }
    var areaIndex by rememberSaveable { mutableIntStateOf(0) }
    var priceIndex by rememberSaveable { mutableIntStateOf(0) }
    var availableOnly by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(fields, query, areaIndex, priceIndex, availableOnly) {
        val q = query.trim()
        val area = MockPlayerData.areas[areaIndex]
        fields.filter { field ->
            (q.isEmpty() || field.name.contains(q, ignoreCase = true) || field.area.contains(q, ignoreCase = true)) &&
                (areaIndex == 0 || field.area == area) &&
                matchesPrice(field.pricePerHour, priceIndex) &&
                (!availableOnly || field.isAvailableNow)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(
            title = "الرئيسية",
            subtitle = "القاهرة • المعادي",
            actions = {
                // TODO(Backend): شاشة/قائمة الإشعارات (FCM) خارج نطاق الـ 11 شاشة الحالية.
                IconButton(onClick = {}) {
                    Icon(imageVector = PlayerIcons.Notifications, contentDescription = "الإشعارات")
                }
            }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PlayerTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "ابحث باسم الملعب أو المنطقة",
                    leadingIcon = PlayerIcons.Search
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterDropdownChip(
                        label = if (areaIndex == 0) "المنطقة" else MockPlayerData.areas[areaIndex],
                        options = MockPlayerData.areas,
                        selectedIndex = areaIndex,
                        onSelect = { areaIndex = it }
                    )
                    FilterDropdownChip(
                        label = if (priceIndex == 0) "السعر" else MockPlayerData.priceRanges[priceIndex],
                        options = MockPlayerData.priceRanges,
                        selectedIndex = priceIndex,
                        onSelect = { priceIndex = it }
                    )
                    PlayerChip(
                        text = "متاح الآن",
                        selected = availableOnly,
                        onClick = { availableOnly = !availableOnly }
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    PlayerEmptyState(
                        icon = PlayerIcons.Search,
                        title = "مفيش ملاعب مطابقة",
                        message = "جرّب تغيّر البحث أو الفلاتر.",
                        actionLabel = "مسح الفلاتر",
                        onAction = {
                            query = ""
                            areaIndex = 0
                            priceIndex = 0
                            availableOnly = false
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { field ->
                    PlayerFieldCard(
                        field = field,
                        onClick = { onFieldClick(field.id) },
                        onBook = { onBookField(field.id) },
                        isFavorite = field.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(field.id) }
                    )
                }
            }
        }
        PlayerBottomBar(selected = PlayerTab.Home, onTabSelected = onTabSelected)
    }
}

private fun matchesPrice(price: Int, rangeIndex: Int): Boolean = when (rangeIndex) {
    1 -> price < 300
    2 -> price in 300..400
    3 -> price > 400
    else -> true
}

@Composable
private fun FilterDropdownChip(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        PlayerChip(
            text = label,
            selected = selectedIndex != 0,
            onClick = { expanded = true },
            trailingIcon = PlayerIcons.ExpandMore
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(text = option) },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    },
                    trailingIcon = if (index == selectedIndex) {
                        {
                            Icon(
                                imageVector = PlayerIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerHomeScreenPreview() {
    PlayerTheme {
        PlayerHomeScreen(
            favoriteIds = setOf("field_arena_alpha"),
            onToggleFavorite = {},
            onFieldClick = {},
            onBookField = {},
            onTabSelected = {}
        )
    }
}
