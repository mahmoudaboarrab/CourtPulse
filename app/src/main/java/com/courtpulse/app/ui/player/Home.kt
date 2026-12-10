package com.courtpulse.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.R
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.ui.common.CollectMessages
import com.courtpulse.app.ui.common.CpBottomSheet
import com.courtpulse.app.ui.common.CpViewModel
import com.courtpulse.app.ui.common.Load
import com.courtpulse.app.ui.common.Loader
import com.courtpulse.app.ui.common.LocalAppLanguage
import com.courtpulse.app.ui.common.areaLabel
import com.courtpulse.app.ui.common.courtSubtitle
import com.courtpulse.app.ui.common.map
import com.courtpulse.app.ui.common.priceLabel
import com.courtpulse.app.ui.common.surfaceLabel
import com.courtpulse.app.ui.components.BtnSize
import com.courtpulse.app.ui.components.BtnStyle
import com.courtpulse.app.ui.components.CourtImage
import com.courtpulse.app.ui.components.CpButton
import com.courtpulse.app.ui.components.CpCard
import com.courtpulse.app.ui.components.CpChip
import com.courtpulse.app.ui.components.EmptyState
import com.courtpulse.app.ui.components.ErrorState
import com.courtpulse.app.ui.components.HDivider
import com.courtpulse.app.ui.components.RatingPill
import com.courtpulse.app.ui.components.SearchField
import com.courtpulse.app.ui.components.Skeleton
import com.courtpulse.app.ui.components.TabHeader
import com.courtpulse.app.ui.theme.CpColors
import com.courtpulse.app.ui.theme.CpShapes
import com.courtpulse.app.ui.theme.CpSpacing
import com.courtpulse.app.ui.theme.CpTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** The only 3 filters allowed by the spec: area / price / available now. */
enum class PriceFilter { ANY, UNDER_250, FROM_250_TO_350, OVER_350;

    fun matches(p: Int) = when (this) {
        ANY -> true
        UNDER_250 -> p < 250
        FROM_250_TO_350 -> p in 250..350
        OVER_350 -> p > 350
    }
}

data class HomeFilters(
    val query: String = "",
    val area: Area? = null,
    val price: PriceFilter = PriceFilter.ANY,
    val availableNow: Boolean = false,
) {
    val active: Boolean get() = query.isNotBlank() || area != null || price != PriceFilter.ANY || availableNow
}

data class HomeUi(
    val courts: Load<List<Court>> = Load.Loading,
    val filters: HomeFilters = HomeFilters(),
    val areas: List<Area> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(private val courts: CourtRepository) : CpViewModel() {
    private val loader = Loader(viewModelScope) { courts.refresh() }
    private val filters = MutableStateFlow(HomeFilters())

    val ui: StateFlow<HomeUi> = combine(
        loader.state, courts.observeCourts(), courts.observeAvailableNow(), filters,
    ) { load, list, availableNow, f ->
        val q = f.query.trim()
        val filtered = list.filter { c ->
            (q.isEmpty() || c.name.contains(q, ignoreCase = true) || c.nameEn.contains(q, ignoreCase = true)) &&
                (f.area == null || c.area == f.area) &&
                f.price.matches(c.pricePerHour) &&
                (!f.availableNow || c.id in availableNow)
        }
        HomeUi(load.map { filtered }, f, list.map { it.area }.distinct().sortedBy { it.ordinal })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi())

    fun setQuery(q: String) = filters.update { it.copy(query = q) }
    fun setArea(a: Area?) = filters.update { it.copy(area = a) }
    fun setPrice(p: PriceFilter) = filters.update { it.copy(price = p) }
    fun toggleAvailableNow() = filters.update { it.copy(availableNow = !it.availableNow) }
    fun clearFilters() = filters.update { HomeFilters() }
    fun retry() = loader.reload()
}

private enum class HomeSheet { AREA, PRICE }

@Composable
fun HomeScreen(onCourt: (Long) -> Unit, onBook: (Long) -> Unit, vm: HomeViewModel = hiltViewModel()) {
    CollectMessages(vm)
    val ui by vm.ui.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<HomeSheet?>(null) }
    val f = ui.filters

    LazyColumn(
        Modifier.fillMaxSize().background(CpColors.Surface),
        contentPadding = PaddingValues(bottom = CpSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CpSpacing.lg),
    ) {
        item {
            TabHeader(
                stringResource(R.string.tab_home),
                overline = f.area?.let { areaLabel(it) } ?: stringResource(R.string.filter_area_all),
            )
        }
        item {
            SearchField(
                f.query, vm::setQuery, stringResource(R.string.home_search_placeholder),
                Modifier.padding(horizontal = CpSpacing.page),
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = CpSpacing.page),
                horizontalArrangement = Arrangement.spacedBy(CpSpacing.sm),
            ) {
                CpChip(f.area?.let { areaLabel(it) } ?: stringResource(R.string.filter_area), f.area != null, { sheet = HomeSheet.AREA })
                CpChip(
                    if (f.price == PriceFilter.ANY) stringResource(R.string.filter_price) else priceFilterLabel(f.price),
                    f.price != PriceFilter.ANY, { sheet = HomeSheet.PRICE },
                )
                CpChip(stringResource(R.string.filter_available_now), f.availableNow, vm::toggleAvailableNow)
            }
        }
        when (val load = ui.courts) {
            Load.Loading -> items(3) {
                Column(Modifier.padding(horizontal = CpSpacing.page), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
                    Skeleton(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                    Skeleton(Modifier.fillMaxWidth(0.6f).height(20.dp), CpShapes.sm)
                    Skeleton(Modifier.fillMaxWidth(0.4f).height(14.dp), CpShapes.sm)
                }
            }
            Load.Failed -> item { ErrorState(vm::retry) }
            is Load.Ready -> if (load.value.isEmpty()) {
                item {
                    EmptyState(Icons.Outlined.SearchOff, stringResource(R.string.home_empty_title), stringResource(R.string.home_empty_body)) {
                        if (f.active) CpButton(stringResource(R.string.action_clear_filters), vm::clearFilters, size = BtnSize.Sm, style = BtnStyle.Secondary)
                    }
                }
            } else {
                items(load.value, key = { it.id }) { court ->
                    CourtCard(
                        court, onClick = { onCourt(court.id) }, onBook = { onBook(court.id) },
                        modifier = Modifier.padding(horizontal = CpSpacing.page),
                    )
                }
            }
        }
    }

    when (sheet) {
        HomeSheet.AREA -> CpBottomSheet(onDismiss = { sheet = null }) {
            Text(stringResource(R.string.filter_area_title), style = CpTheme.type.headlineMd, color = CpColors.OnSurface)
            Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                OptionRow(stringResource(R.string.filter_area_all), f.area == null) { vm.setArea(null); sheet = null }
                ui.areas.forEach { a -> OptionRow(areaLabel(a), f.area == a) { vm.setArea(a); sheet = null } }
            }
        }
        HomeSheet.PRICE -> CpBottomSheet(onDismiss = { sheet = null }) {
            Text(stringResource(R.string.filter_price_title), style = CpTheme.type.headlineMd, color = CpColors.OnSurface)
            Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.sm)) {
                PriceFilter.entries.forEach { p -> OptionRow(priceFilterLabel(p), f.price == p) { vm.setPrice(p); sheet = null } }
            }
        }
        null -> Unit
    }
}

@Composable
fun priceFilterLabel(p: PriceFilter): String = when (p) {
    PriceFilter.ANY -> stringResource(R.string.price_any)
    PriceFilter.UNDER_250 -> stringResource(R.string.price_under, 250)
    PriceFilter.FROM_250_TO_350 -> stringResource(R.string.price_between, 250, 350)
    PriceFilter.OVER_350 -> stringResource(R.string.price_over, 350)
}

/** Single-choice row used inside bottom sheets. */
@Composable
fun OptionRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CpShapes.md)
            .background(if (selected) CpColors.Primary.copy(alpha = 0.12f) else CpColors.SurfaceContainerHigh)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = CpSpacing.lg, vertical = CpSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text, style = CpTheme.type.labelLg, color = if (selected) CpColors.Primary else CpColors.OnSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(Icons.Outlined.Check, null, tint = CpColors.Primary, modifier = Modifier.size(20.dp))
    }
}

/** `card-action` from the courts list: 16:9 photo + rating, name, subtitle, price + "احجز الآن". */
@Composable
fun CourtCard(
    court: Court,
    onClick: () -> Unit,
    onBook: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: (@Composable () -> Unit)? = null,
) {
    val lang = LocalAppLanguage.current
    CpCard(modifier, padding = PaddingValues(0.dp), gap = 0.dp, onClick = onClick) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(CpColors.SurfaceContainerLowest)) {
            CourtImage(court.photos.firstOrNull(), court.displayName(lang), Modifier.fillMaxSize())
            RatingPill(court.ratingLabel, Modifier.align(Alignment.TopEnd).padding(CpSpacing.md))
            if (overlay != null) Box(Modifier.align(Alignment.TopStart).padding(CpSpacing.md)) { overlay() }
        }
        Column(Modifier.padding(CpSpacing.lg), verticalArrangement = Arrangement.spacedBy(CpSpacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                Text(court.displayName(lang), style = CpTheme.type.titleLg, color = CpColors.OnSurface)
                Text(
                    courtSubtitle(court) + " " + surfaceLabel(court.surface),
                    style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                )
            }
            Column {
                HDivider()
                Spacer(Modifier.height(CpSpacing.sm))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(CpSpacing.xs)) {
                        Text(priceLabel(court.pricePerHour), style = CpTheme.type.headlineMd, color = CpColors.Primary)
                        Text(
                            stringResource(R.string.per_hour), style = CpTheme.type.bodySm, color = CpColors.OnSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                    CpButton(stringResource(R.string.action_book_now), onBook, size = BtnSize.Sm)
                }
            }
        }
    }
}
