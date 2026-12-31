package com.suresh.sacredtimeline.ui.settings

import android.location.Address
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.app.AlarmManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.suresh.sacredtimeline.R
import com.suresh.sacredtimeline.data.BirthProfilesRepository
import com.suresh.sacredtimeline.data.RemindersRepository
import com.suresh.sacredtimeline.data.SettingsRepository
import com.suresh.sacredtimeline.ui.navigation.ViewMode
import com.suresh.sacredtimeline.ui.theme.CompatibilityConflicting
import com.suresh.sacredtimeline.ui.theme.CompatibilityFavorable
import com.suresh.sacredtimeline.worker.WatchdogWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToTimelineDisplaySettings: () -> Unit,
    onNavigateToRemindersSettings: () -> Unit,
    onNavigateToScoringWeightsSettings: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val compositeScale by viewModel.compositeScale.collectAsState()
    val singleViewScale by viewModel.singleViewScale.collectAsState()
    val defaultLaunchView by viewModel.defaultLaunchView.collectAsState()
    val timeFormat24h by viewModel.timeFormat24h.collectAsState()
    val dateFormat by viewModel.dateFormat.collectAsState()
    val showNowLine by viewModel.showNowLine.collectAsState()
    val pinchToZoomEnabled by viewModel.pinchToZoomEnabled.collectAsState()
    val columnVisibility by viewModel.columnVisibility.collectAsState()
    val columnOrder by viewModel.columnOrder.collectAsState()
    val widgetColumnVisibility by viewModel.widgetColumnVisibility.collectAsState()
    val widgetColumnOrder by viewModel.widgetColumnOrder.collectAsState()
    val language by viewModel.language.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val timelineViewStyle by viewModel.timelineViewStyle.collectAsState()
    
    @Composable
    fun getLocalizedViewModeName(mode: ViewMode): String = when (mode) {
        ViewMode.COMPOSITE -> stringResource(R.string.view_mode_composite)
        ViewMode.UNIVERSAL -> stringResource(R.string.view_mode_universal)
        ViewMode.NERAM_MUHURTHAM -> stringResource(R.string.view_mode_neram_muhurtham)
        ViewMode.NERAM -> stringResource(R.string.view_mode_neram)
        ViewMode.BRAHMA -> stringResource(R.string.muhurtham_brahma)
        ViewMode.ABHIJIT -> stringResource(R.string.muhurtham_abhijit)
        ViewMode.GOWRI -> stringResource(R.string.view_mode_gowri)
        ViewMode.HORA -> stringResource(R.string.nav_hora)
        ViewMode.MAITRA -> stringResource(R.string.timing_maitra)
        ViewMode.CHANDRASHTAMAM -> stringResource(R.string.label_chandrashtamam)
        ViewMode.YOGAM -> stringResource(R.string.nav_yoga)
        ViewMode.THARA_BALAM -> stringResource(R.string.nav_thara_balam)
        ViewMode.CUSTOM -> stringResource(R.string.nav_custom)
    }

    val englishLabel = "English"
    val tamilLabel = "தமிழ்"

    val currentLanguageLabel = remember(language) {
        if (language.startsWith("ta")) tamilLabel else englishLabel
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_cancel))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Calculation Standard Attribution
            item {
                SettingsSection(title = stringResource(R.string.calculation_standard)) {
                    Text(
                        text = stringResource(R.string.calculation_standard_value),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.calculation_standard_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // 1. General Settings
            item {
                SettingsSection(title = stringResource(R.string.settings_general)) {
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_language),
                        selected = currentLanguageLabel,
                        options = listOf(englishLabel, tamilLabel),
                        onOptionSelected = {
                            viewModel.setLanguage(if (it == englishLabel) "en" else "ta")
                        }
                    )

                    val themeSystem = stringResource(R.string.settings_theme_system)
                    val themeLight = stringResource(R.string.settings_theme_light)
                    val themeDark = stringResource(R.string.settings_theme_dark)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_theme),
                        selected = when (themeMode) {
                            "LIGHT" -> themeLight
                            "DARK" -> themeDark
                            else -> themeSystem
                        },
                        options = listOf(themeSystem, themeLight, themeDark),
                        onOptionSelected = {
                            val mode = when (it) {
                                themeLight -> "LIGHT"
                                themeDark -> "DARK"
                                else -> "SYSTEM"
                            }
                            viewModel.setThemeMode(mode)
                        }
                    )

                    val viewModeOptions = ViewMode.entries
                    val viewModeLabels = viewModeOptions.map { getLocalizedViewModeName(it) }
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_default_launch_view),
                        selected = getLocalizedViewModeName(defaultLaunchView),
                        options = viewModeLabels,
                        onOptionSelected = { label ->
                            val index = viewModeLabels.indexOf(label)
                            if (index != -1) viewModel.setDefaultLaunchView(viewModeOptions[index])
                        }
                    )

                    SettingsToggleItem(
                        label = stringResource(R.string.settings_time_format_24h),
                        checked = timeFormat24h,
                        onCheckedChange = { viewModel.setTimeFormat24h(it) }
                    )

                    val dateFormats = listOf("DD-MM-YYYY", "MM-DD-YYYY", "YYYY-MM-DD")
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_date_format),
                        selected = dateFormat,
                        options = dateFormats,
                        onOptionSelected = { viewModel.setDateFormat(it) }
                    )
                }
            }

            // Reminders & Alerts
            item {
                SettingsSection(title = stringResource(R.string.settings_reminders_section)) {
                    SettingsClickableItem(
                        label = stringResource(R.string.settings_manage_reminders),
                        onClick = onNavigateToRemindersSettings
                    )
                }
            }



            // Scoring & Power Meter
            item {
                SettingsSection(title = stringResource(R.string.section_scoring_power_meter)) {
                    SettingsClickableItem(
                        label = stringResource(R.string.settings_configure_scoring_weights),
                        onClick = onNavigateToScoringWeightsSettings
                    )
                    val showPowerMeterRow by viewModel.showPowerMeterRow.collectAsState(initial = true)
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_show_power_meter_row),
                        checked = showPowerMeterRow,
                        onCheckedChange = { viewModel.setShowPowerMeterRow(it) }
                    )
                    val showNowGauge by viewModel.showNowGauge.collectAsState(initial = true)
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_show_now_gauge),
                        checked = showNowGauge,
                        onCheckedChange = { viewModel.setShowNowGauge(it) }
                    )
                }
            }

            // 2. Traditional Conventions
            item {
                SettingsSection(title = stringResource(R.string.settings_conventions)) {
                    val lunarMonthSystem by viewModel.lunarMonthSystem.collectAsState()
                    val amantaLabel = stringResource(R.string.settings_amanta)
                    val purnimantaLabel = stringResource(R.string.settings_purnimanta)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_lunar_month_system),
                        selected = if (lunarMonthSystem == "AMANTA") amantaLabel else purnimantaLabel,
                        options = listOf(amantaLabel, purnimantaLabel),
                        onOptionSelected = {
                            viewModel.setLunarMonthSystem(if (it == amantaLabel) "AMANTA" else "PURNIMANTA")
                        }
                    )

                    val sunriseDefinition by viewModel.sunriseDefinition.collectAsState()
                    val scientificLabel = stringResource(R.string.settings_sunrise_scientific)
                    val traditionalLabel = stringResource(R.string.settings_sunrise_traditional)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_sunrise_definition),
                        selected = if (sunriseDefinition == "SCIENTIFIC") scientificLabel else traditionalLabel,
                        options = listOf(scientificLabel, traditionalLabel),
                        onOptionSelected = {
                            viewModel.setSunriseDefinition(if (it == scientificLabel) "SCIENTIFIC" else "TRADITIONAL")
                        }
                    )

                    val specialPeriodStyle by viewModel.specialPeriodStyle.collectAsState()
                    val proportionalLabel = stringResource(R.string.settings_style_proportional)
                    val fixedLabel = stringResource(R.string.settings_style_fixed)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_special_period_style),
                        selected = if (specialPeriodStyle == "PROPORTIONAL") proportionalLabel else fixedLabel,
                        options = listOf(proportionalLabel, fixedLabel),
                        onOptionSelected = {
                            viewModel.setSpecialPeriodStyle(if (it == proportionalLabel) "PROPORTIONAL" else "FIXED")
                        }
                    )
                }
            }

            // 3. Timeline Layout
            item {
                SettingsSection(title = stringResource(R.string.settings_timeline_layout)) {
                    val fixedTrackLabel = stringResource(R.string.settings_style_fixed_track)
                    val equalRectLabel = stringResource(R.string.settings_style_equal_rectangular)
                    val orthogonalSteppedLabel = stringResource(R.string.settings_style_orthogonal_stepped)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_timeline_style),
                        selected = when (timelineViewStyle) {
                            "FIXED_3_TRACK" -> fixedTrackLabel
                            "ORTHOGONAL_STEPPED" -> orthogonalSteppedLabel
                            else -> equalRectLabel
                        },
                        options = listOf(fixedTrackLabel, equalRectLabel, orthogonalSteppedLabel),
                        onOptionSelected = {
                            val style = when (it) {
                                fixedTrackLabel -> "FIXED_3_TRACK"
                                orthogonalSteppedLabel -> "ORTHOGONAL_STEPPED"
                                else -> "EQUAL_DISTRIBUTION"
                            }
                            viewModel.setTimelineViewStyle(style)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.settings_columns_composite),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Text(
                        stringResource(R.string.settings_columns_desc),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    columnOrder.forEachIndexed { index, colId ->
                        val isVisible = columnVisibility.contains(colId)
                        ColumnOrderItem(
                            name = when(colId) {
                                "UNIVERSAL" -> stringResource(R.string.nav_universal)
                                "NERAM_MUHURTHAM" -> stringResource(R.string.nav_neram_muhurtham)
                                "NERAM" -> stringResource(R.string.nav_nalla_neram)
                                "BRAHMA" -> stringResource(R.string.muhurtham_brahma)
                                "ABHIJIT" -> stringResource(R.string.muhurtham_abhijit)
                                "MAITRA" -> stringResource(R.string.timing_maitra)
                                "GOWRI" -> stringResource(R.string.nav_gowri_neram)
                                "HORA" -> stringResource(R.string.nav_hora)
                                "CHANDRASHTAMAM" -> stringResource(R.string.label_chandrashtamam)
                                "YOGAM" -> stringResource(R.string.nav_yoga)
                                "THARA_BALAM" -> stringResource(R.string.label_thara_balam)
                                else -> colId
                            },
                            isVisible = isVisible,
                            onToggleVisibility = { viewModel.updateColumnVisibility(colId, it) },
                            onMoveUp = if (index > 0) { { viewModel.moveColumn(colId, -1) } } else null,
                            onMoveDown = if (index < columnOrder.size - 1) { { viewModel.moveColumn(colId, 1) } } else null
                        )
                        if (index < columnOrder.size - 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), thickness = 0.5.dp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    SettingsSliderItem(
                        label = stringResource(R.string.settings_zoom_composite),
                        value = compositeScale,
                        onValueChange = { viewModel.updateCompositeScale(it) }
                    )
                    SettingsSliderItem(
                        label = stringResource(R.string.settings_zoom_single),
                        value = singleViewScale,
                        onValueChange = { viewModel.updateSingleViewScale(it) }
                    )
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_pinch_zoom),
                        checked = pinchToZoomEnabled,
                        onCheckedChange = { viewModel.setPinchToZoomEnabled(it) }
                    )
                }
            }

            // 4. Display & Indicators
            item {
                SettingsSection(title = stringResource(R.string.settings_display_indicators)) {
                    val nowLineColor by viewModel.nowLineColor.collectAsState()
                    val nowLineThickness by viewModel.nowLineThickness.collectAsState()
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_show_now_line),
                        checked = showNowLine,
                        onCheckedChange = { viewModel.setShowNowLine(it) }
                    )
                    if (showNowLine) {
                        Text(stringResource(R.string.settings_line_color), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            val colors = listOf(Color.Red, Color(0xFFFF5722), Color(0xFFFFC107), Color.White, Color(0xFF4CAF50), Color(0xFF2196F3))
                            colors.forEach { color ->
                                val isSelected = nowLineColor == color.toArgb()
                                Box(
                                    modifier = Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).background(color).border(
                                        width = if (isSelected) 3.dp else 1.dp, color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f), shape = androidx.compose.foundation.shape.CircleShape
                                    ).clickable { viewModel.setNowLineColor(color.toArgb()) }
                                )
                            }
                        }
                        SettingsSliderItem(
                            label = stringResource(R.string.settings_line_thickness),
                            value = nowLineThickness,
                            onValueChange = { viewModel.setNowLineThickness(it) },
                            valueRange = 1f..10f
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                    
                    TextButton(onClick = onNavigateToTimelineDisplaySettings, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = stringResource(R.string.settings_indicators), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 5. Location
            item {
                SettingsSection(title = stringResource(R.string.settings_location)) {
                    val locationMode by viewModel.locationMode.collectAsState()
                    val manualCityName by viewModel.manualCityName.collectAsState()
                    val searchState by viewModel.searchState.collectAsState()
                    val autoLabel = stringResource(R.string.settings_location_auto)
                    val manualLabel = stringResource(R.string.settings_location_manual)
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_location_mode),
                        selected = if (locationMode == "AUTO") autoLabel else manualLabel,
                        options = listOf(autoLabel, manualLabel),
                        onOptionSelected = { viewModel.setLocationMode(if (it == autoLabel) "AUTO" else "MANUAL") }
                    )
                    if (locationMode == "MANUAL") {
                        var localInput by remember { mutableStateOf(manualCityName) }
                        LaunchedEffect(manualCityName) { if (localInput != manualCityName) localInput = manualCityName }
                        OutlinedTextField(
                            value = localInput, onValueChange = { localInput = it }, label = { Text(stringResource(R.string.settings_city_name)) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), singleLine = true,
                            trailingIcon = {
                                if (searchState == SearchState.Searching) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                else IconButton(onClick = { viewModel.setManualCityName(localInput); viewModel.searchCity(localInput) }) {
                                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.settings_search_city))
                                }
                            },
                            isError = searchState is SearchState.Error
                        )
                        if (searchState is SearchState.Error) Text(text = (searchState as SearchState.Error).message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                        if (searchState is SearchState.Results) {
                            val results = (searchState as SearchState.Results).addresses
                            Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 8.dp, shadowElevation = 4.dp, shape = MaterialTheme.shapes.small) {
                                Column {
                                    results.forEach { address ->
                                        DropdownMenuItem(
                                            text = { Column { Text(address.locality ?: address.featureName ?: "Unknown"); Text("${address.adminArea ?: ""}, ${address.countryName ?: ""}", style = MaterialTheme.typography.labelSmall) } },
                                            onClick = { viewModel.selectCity(address) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Home Screen Widget - Panchangam Timings
            item {
                SettingsSection(title = stringResource(R.string.widget_panchangam_title)) {
                    val refreshMinutes by viewModel.widgetRefreshMinutes.collectAsState()
                    val refreshOptions = listOf(15, 30, 60)
                    val refreshLabels = refreshOptions.map { if (it < 60) stringResource(R.string.settings_refresh_min, it) else stringResource(R.string.settings_refresh_hr, it / 60) }
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_widget_refresh),
                        selected = if (refreshMinutes < 60) stringResource(R.string.settings_refresh_min, refreshMinutes) else stringResource(R.string.settings_refresh_hr, refreshMinutes / 60),
                        options = refreshLabels, onOptionSelected = { label -> val index = refreshLabels.indexOf(label); if (index != -1) viewModel.setWidgetRefreshMinutes(refreshOptions[index]) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                    Text(stringResource(R.string.settings_widget_columns), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
                    widgetColumnOrder.forEachIndexed { index, colId ->
                        val isVisible = widgetColumnVisibility.contains(colId)
                        ColumnOrderItem(
                            name = when(colId) {
                                "POWER_METER" -> stringResource(R.string.widget_power_meter_name)
                                "SCORE_GAUGE" -> stringResource(R.string.widget_score_gauge_name)
                                "UNIVERSAL" -> stringResource(R.string.nav_universal)
                                "NERAM_MUHURTHAM" -> stringResource(R.string.nav_neram_muhurtham)
                                "NERAM" -> stringResource(R.string.nav_nalla_neram)
                                "BRAHMA" -> stringResource(R.string.muhurtham_brahma)
                                "ABHIJIT" -> stringResource(R.string.muhurtham_abhijit)
                                "MAITRA" -> stringResource(R.string.timing_maitra)
                                "GOWRI" -> stringResource(R.string.nav_gowri_neram)
                                "HORA" -> stringResource(R.string.nav_hora)
                                "CHANDRASHTAMAM" -> stringResource(R.string.label_chandrashtamam)
                                "YOGAM" -> stringResource(R.string.nav_yoga)
                                "THARA_BALAM" -> stringResource(R.string.label_thara_balam)
                                else -> colId
                            },
                            isVisible = isVisible, onToggleVisibility = { viewModel.updateWidgetColumnVisibility(colId, it) },
                            onMoveUp = if (index > 0) { { viewModel.moveWidgetColumn(colId, -1) } } else null,
                            onMoveDown = if (index < widgetColumnOrder.size - 1) { { viewModel.moveWidgetColumn(colId, 1) } } else null
                        )
                        if (index < widgetColumnOrder.size - 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), thickness = 0.5.dp)
                    }
                }
            }

            // Home Screen Widget - Power Meter
            item {
                SettingsSection(title = stringResource(R.string.widget_power_meter_title)) {
                    val backgroundOpacity by viewModel.widgetBackgroundOpacity.collectAsState()
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.bg_opacity_tint), style = MaterialTheme.typography.bodyLarge)
                            Text("${(backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = backgroundOpacity,
                            onValueChange = { viewModel.setWidgetBackgroundOpacity(it) },
                            valueRange = 0.0f..1.0f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Home Screen Widget - Score Gauge
            item {
                SettingsSection(title = stringResource(R.string.widget_score_gauge_title)) {
                    val gaugeBgColor by viewModel.scoreGaugeBgColor.collectAsState()
                    val gaugeBgOpacity by viewModel.scoreGaugeBgOpacity.collectAsState()

                    val colorOptions = listOf(0x00000000, 0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF1B5E20.toInt(), 0xFFC62828.toInt(), 0xFFFF8F00.toInt())
                    val colorLabels = listOf(
                        stringResource(R.string.color_transparent),
                        stringResource(R.string.color_white),
                        stringResource(R.string.color_black),
                        stringResource(R.string.color_dark_green),
                        stringResource(R.string.color_dark_red),
                        stringResource(R.string.color_amber)
                    )
                    val selectedColorLabel = when (gaugeBgColor) {
                        0xFFFFFFFF.toInt() -> stringResource(R.string.color_white)
                        0xFF000000.toInt() -> stringResource(R.string.color_black)
                        0xFF1B5E20.toInt() -> stringResource(R.string.color_dark_green)
                        0xFFC62828.toInt() -> stringResource(R.string.color_dark_red)
                        0xFFFF8F00.toInt() -> stringResource(R.string.color_amber)
                        else -> stringResource(R.string.color_transparent)
                    }

                    SettingsDropdownItem(
                        label = stringResource(R.string.bg_color),
                        selected = selectedColorLabel,
                        options = colorLabels,
                        onOptionSelected = { label ->
                            val index = colorLabels.indexOf(label)
                            if (index != -1) viewModel.setScoreGaugeBgColor(colorOptions[index])
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.bg_opacity), style = MaterialTheme.typography.bodyLarge)
                            Text("${(gaugeBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = gaugeBgOpacity,
                            onValueChange = { viewModel.setScoreGaugeBgOpacity(it) },
                            valueRange = 0.0f..1.0f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 7. System & Advanced
            item {
                SettingsSection(title = stringResource(R.string.settings_advanced)) {
                    val preloadDays by viewModel.preloadDays.collectAsState()
                    val preloadOptions = listOf(3, 7, 15, 30)
                    val preloadLabels = preloadOptions.map { stringResource(R.string.settings_preload_days, it) }
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_preload_range),
                        selected = stringResource(R.string.settings_preload_days, preloadDays),
                        options = preloadLabels, onOptionSelected = { label -> val index = preloadLabels.indexOf(label); if (index != -1) viewModel.setPreloadDays(preloadOptions[index]) }
                    )
                    Button(onClick = { viewModel.clearCache() }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                        Text(stringResource(R.string.settings_clear_cache))
                    }
                }
            }

            // 8. Background Health & Watchdog
            item {
                HealthCheckSection(LocalContext.current)
            }
        }
    }
}

@Composable
fun ColumnOrderItem(
    name: String,
    isVisible: Boolean,
    onToggleVisibility: (Boolean) -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onToggleVisibility(!isVisible) }) {
            Icon(
                imageVector = if (isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = stringResource(R.string.label_toggle_visibility),
                tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
        
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        )

        IconButton(onClick = onMoveUp ?: {}, enabled = onMoveUp != null) {
            Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.label_move_up), modifier = Modifier.size(20.dp))
        }

        IconButton(onClick = onMoveDown ?: {}, enabled = onMoveDown != null) {
            Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.label_move_down), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SettingsToggleItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label, 
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 16.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingsSliderItem(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0.2f..3.0f
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text("${String.format(Locale.US, "%.1f", value)}${if (valueRange.start == 0.2f) "x" else "dp"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SettingsDropdownItem(
    label: String,
    selected: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    description: String? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Box(modifier = Modifier.align(Alignment.End)) {
            TextButton(
                onClick = { expanded = true },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = selected,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsClickableItem(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label, 
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 16.dp)
        )
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HealthCheckSection(context: Context) {
    val scope = rememberCoroutineScope()
    val profilesRepo = remember { BirthProfilesRepository(context) }
    val settingsRepo = remember { SettingsRepository(context) }
    val primaryProfile = remember { profilesRepo.getPrimaryProfile() }
    val primaryName = primaryProfile?.nameEnglish ?: "Primary"

    val is24Hour by settingsRepo.timeFormat24h.collectAsState(initial = false)
    val dateFormat by settingsRepo.dateFormat.collectAsState(initial = "DD-MM-YYYY")
    val lastUpdateTimestamp by settingsRepo.widgetLastUpdateTimestamp.collectAsState(initial = 0L)

    var widgetState by remember { mutableStateOf("Loading...") }
    var reminderState by remember { mutableStateOf("Loading...") }
    var lastReminderText by remember { mutableStateOf<String?>(null) }
    var lastReminderTime by remember { mutableStateOf(0L) }
    var componentToStop by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            widgetState = WatchdogWorker.getComponentState(context, "WidgetUpdateWorker")
            reminderState = WatchdogWorker.getComponentState(context, "ReminderWorker")
            if (settingsRepo.widgetLastUpdateTimestamp.first() == 0L) {
                settingsRepo.setWidgetLastUpdateTimestamp(System.currentTimeMillis())
            }
            try {
                val reminders = RemindersRepository(context).getAllReminders()
                if (reminders.isNotEmpty()) {
                    val latest = reminders.maxByOrNull { it.triggerTime.toEpochMilli() }
                    if (latest != null) {
                        lastReminderText = latest.eventTitle
                        lastReminderTime = latest.triggerTime.toEpochMilli()
                    }
                }
            } catch (_: Exception) {}
        }
    }

    if (componentToStop != null) {
        AlertDialog(
            onDismissRequest = { componentToStop = null },
            title = { Text(stringResource(R.string.stop_component_title)) },
            text = { Text(stringResource(R.string.stop_component_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    val key = componentToStop!!
                    componentToStop = null
                    scope.launch(Dispatchers.IO) {
                        WatchdogWorker.stopComponent(context, key)
                        if (key == "WidgetUpdateWorker") {
                            widgetState = WatchdogWorker.getComponentState(context, key)
                        } else {
                            reminderState = WatchdogWorker.getComponentState(context, key)
                        }
                    }
                }) {
                    Text(stringResource(R.string.btn_stop), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { componentToStop = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SettingsSection(title = stringResource(R.string.bg_health_watchdog)) {
            Text(
                text = stringResource(R.string.active_primary_profile_format, "$primaryName - Primary"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 1. Widget Update Worker Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(R.string.widget_update_worker), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(text = stringResource(R.string.status_format, getLocalizedStatusText(context, widgetState)), style = MaterialTheme.typography.bodySmall, color = when(widgetState.uppercase()) {
                        "RUNNING", "ENQUEUED" -> CompatibilityFavorable
                        "FAILED", "CANCELLED" -> CompatibilityConflicting
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    })
                    val formattedUpdate = formatTimestamp(lastUpdateTimestamp, is24Hour, dateFormat, context)
                    Text(text = stringResource(R.string.last_update_label, formattedUpdate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (widgetState == "STOPPED_BY_USER") {
                            Button(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    WatchdogWorker.restartComponent(context, "WidgetUpdateWorker")
                                    widgetState = WatchdogWorker.getComponentState(context, "WidgetUpdateWorker")
                                }
                            }) {
                                Text(stringResource(R.string.btn_resume))
                            }
                        } else {
                            OutlinedButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    WatchdogWorker.restartComponent(context, "WidgetUpdateWorker")
                                    widgetState = WatchdogWorker.getComponentState(context, "WidgetUpdateWorker")
                                }
                            }) {
                                Text(stringResource(R.string.btn_restart))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { componentToStop = "WidgetUpdateWorker" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(R.string.btn_stop))
                            }
                        }
                    }
                }
            }

            // 2. Reminders Engine Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(R.string.reminders_engine), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(text = stringResource(R.string.status_format, getLocalizedStatusText(context, reminderState)), style = MaterialTheme.typography.bodySmall, color = when(reminderState.uppercase()) {
                        "RUNNING", "ENQUEUED" -> CompatibilityFavorable
                        "FAILED", "CANCELLED" -> CompatibilityConflicting
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    })
                    val formattedReminderTime = formatTimestamp(lastReminderTime, is24Hour, dateFormat, context)
                    val reminderDisplay = if (lastReminderText != null) {
                        stringResource(R.string.last_reminder_label, lastReminderText!!, formattedReminderTime)
                    } else {
                        stringResource(R.string.no_reminders)
                    }
                    Text(text = reminderDisplay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (reminderState == "STOPPED_BY_USER") {
                            Button(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    WatchdogWorker.restartComponent(context, "ReminderWorker")
                                    reminderState = WatchdogWorker.getComponentState(context, "ReminderWorker")
                                }
                            }) {
                                Text(stringResource(R.string.btn_resume))
                            }
                        } else {
                            OutlinedButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    WatchdogWorker.restartComponent(context, "ReminderWorker")
                                    reminderState = WatchdogWorker.getComponentState(context, "ReminderWorker")
                                }
                            }) {
                                Text(stringResource(R.string.btn_restart))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { componentToStop = "ReminderWorker" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(R.string.btn_stop))
                            }
                        }
                    }
                }
            }

            // 3. Background Startup & Reliability Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Startup & Background Reliability", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)

                    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
                    val isIgnoringBattery = remember(powerManager) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                        } else true
                    }
                    val alarmManager = remember { context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager }
                    val canScheduleExact = remember(alarmManager) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            alarmManager?.canScheduleExactAlarms() == true
                        } else true
                    }

                    Text(
                        text = if (isIgnoringBattery) "Battery Optimization: Allowed\n(Background running enabled)" else "Battery Optimization: Restricted\n(Tap Configure Battery below)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isIgnoringBattery) CompatibilityFavorable else CompatibilityConflicting,
                        softWrap = true,
                        maxLines = Int.MAX_VALUE
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                                try {
                                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (ex: Exception) {
                                    ex.printStackTrace()
                                    android.widget.Toast.makeText(context, "Unable to open battery settings.", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Configure Battery")
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (canScheduleExact) "Exact Alarms: Granted\n(Timely notifications enabled)" else "Exact Alarms: Restricted\n(Tap Grant Exact Alarms below)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canScheduleExact) CompatibilityFavorable else CompatibilityConflicting,
                        softWrap = true,
                        maxLines = Int.MAX_VALUE
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Grant Exact Alarms")
                    }

                    var showAutoStartDialog by remember { mutableStateOf(false) }
                    if (showAutoStartDialog) {
                        AlertDialog(
                            onDismissRequest = { showAutoStartDialog = false },
                            title = { Text("Tecno HiOS Background Guide") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("On Tecno devices (HiOS / Android 14):")
                                    Text("1. Tap Configure Battery above and set battery usage to Unrestricted.")
                                    Text("2. Open Recent Apps, and lock Sacred Timeline in memory (pull down on the app card).")
                                    Text("This ensures your reminders and notifications are never put to sleep.")
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAutoStartDialog = false }) {
                                    Text("Got it")
                                }
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val intents = listOf(
                                Intent().setComponent(android.content.ComponentName("com.transsion.phonemanager", "com.transsion.phonemanager.module.autostart.view.AutoStartActivity")),
                                Intent().setComponent(android.content.ComponentName("com.transsion.phonemanager", "com.transsion.phonemanager.autostart.AutoStartActivity")),
                                Intent().setComponent(android.content.ComponentName("com.transsion.powermaster", "com.transsion.powermaster.ui.PowerSavingActivity")),
                                Intent().setComponent(android.content.ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                                Intent().setComponent(android.content.ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
                                Intent().setComponent(android.content.ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
                                Intent().setComponent(android.content.ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.PurviewTabActivity")),
                                Intent().setComponent(android.content.ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupui.StartupAppControlActivity"))
                            )
                            var launched = false
                            for (intent in intents) {
                                try {
                                    context.startActivity(intent)
                                    launched = true
                                    break
                                } catch (_: Exception) {}
                            }
                            if (!launched) {
                                try {
                                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                            showAutoStartDialog = true
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Auto-Start Settings")
                    }
                }
            }
        }
    }
}

private fun getLocalizedStatusText(context: Context, state: String): String {
    val resId = when (state.uppercase()) {
        "RUNNING" -> R.string.status_running
        "ENQUEUED" -> R.string.status_enqueued
        "SUCCEEDED" -> R.string.status_succeeded
        "FAILED" -> R.string.status_failed
        "CANCELLED" -> R.string.status_cancelled
        "STOPPED_BY_USER" -> R.string.status_stopped_by_user
        else -> R.string.status_enqueued
    }
    return context.getString(resId)
}

private fun formatTimestamp(epochMillis: Long, is24Hour: Boolean, dateFormat: String, context: Context): String {
    if (epochMillis == 0L) return context.getString(R.string.never)
    try {
        val instant = java.time.Instant.ofEpochMilli(epochMillis)
        val zone = java.time.ZoneId.systemDefault()
        val zdt = instant.atZone(zone)
        val datePattern = when (dateFormat) {
            "MM-DD-YYYY" -> "MM-dd-yyyy"
            "YYYY-MM-DD" -> "yyyy-MM-dd"
            else -> "dd-MM-yyyy"
        }
        val timePattern = if (is24Hour) "HH:mm:ss" else "hh:mm a"
        val formatter = java.time.format.DateTimeFormatter.ofPattern("$datePattern • $timePattern")
        return zdt.format(formatter)
    } catch (_: Exception) {
        return epochMillis.toString()
    }
}
