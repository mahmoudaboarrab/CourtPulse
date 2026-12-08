package com.courtpulse.app.player.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.courtpulse.app.player.components.PlayerBottomBar
import com.courtpulse.app.player.components.PlayerColors
import com.courtpulse.app.player.components.PlayerEmptyState
import com.courtpulse.app.player.components.PlayerFieldCard
import com.courtpulse.app.player.components.PlayerIcons
import com.courtpulse.app.player.components.PlayerStatusBadge
import com.courtpulse.app.player.components.PlayerTab
import com.courtpulse.app.player.components.PlayerTheme
import com.courtpulse.app.player.components.PlayerTopBar
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerFieldUi

/**
 * شاشة Player 10 من 11: المفضلة (التصميم: 10._favorites.html).
 * favoriteIds جاية من الـ NavHost عشان تفضل متزامنة مع الرئيسية وتفاصيل الملعب.
 * TODO(Backend): حفظ المفضلة في Firestore — مفيش حقل/Collection لها في العقد المشترك حاليًا (محتاج اتفاق الفريق).
 */
@Composable
fun PlayerFavoritesScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (fieldId: String) -> Unit,
    onFieldClick: (fieldId: String) -> Unit,
    onBookField: (fieldId: String) -> Unit,
    onTabSelected: (PlayerTab) -> Unit,
    fields: List<PlayerFieldUi> = MockPlayerData.fields
) {
    val favorites = fields.filter { it.id in favoriteIds }

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerTopBar(
            title = "المفضلة",
            actions = {
                PlayerStatusBadge(
                    text = "${favorites.size} ملاعب",
                    contentColor = MaterialTheme.colorScheme.primary,
                    containerColor = PlayerColors.PrimarySoft,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        )
        if (favorites.isEmpty()) {
            Box(modifier = Modifier.weight(1f)) {
                PlayerEmptyState(
                    icon = PlayerIcons.FavoriteBorder,
                    title = "مفيش ملاعب في المفضلة",
                    message = "دوس على القلب في أي ملعب عشان توصله بسرعة من هنا.",
                    actionLabel = "تصفح الملاعب",
                    onAction = { onTabSelected(PlayerTab.Home) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favorites, key = { it.id }) { field ->
                    PlayerFieldCard(
                        field = field,
                        onClick = { onFieldClick(field.id) },
                        onBook = { onBookField(field.id) },
                        isFavorite = true,
                        onToggleFavorite = { onToggleFavorite(field.id) }
                    )
                }
            }
        }
        PlayerBottomBar(selected = PlayerTab.Favorites, onTabSelected = onTabSelected)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F14, widthDp = 390, heightDp = 844)
@Composable
private fun PlayerFavoritesScreenPreview() {
    PlayerTheme {
        PlayerFavoritesScreen(
            favoriteIds = setOf("field_arena_alpha", "field_apex_rooftop"),
            onToggleFavorite = {},
            onFieldClick = {},
            onBookField = {},
            onTabSelected = {}
        )
    }
}
