package io.qzz.xandll.morgo.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.qzz.xandll.morgo.domain.model.AlarmPlan
import io.qzz.xandll.morgo.domain.model.ConnectionStatus
import io.qzz.xandll.morgo.domain.model.CountdownText
import io.qzz.xandll.morgo.domain.model.DayLabel
import io.qzz.xandll.morgo.domain.model.DayOverrideMode
import io.qzz.xandll.morgo.domain.model.HomeAssistantEntity
import io.qzz.xandll.morgo.domain.model.WakeActionList
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Feste Uhr für Paparazzi und Tests. In der App gilt die Systemzeit. */
val LocalHomeClock = staticCompositionLocalOf { Clock.systemDefaultZone() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    openOverride: Boolean = false,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val entities by viewModel.homeAssistantEntities.collectAsState()
    val showOverride by viewModel.showOverride.collectAsState()

    LaunchedEffect(openOverride) {
        if (openOverride) viewModel.openOverride()
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.refreshOnResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MorningDashboard(
        state = uiState,
        entities = entities,
        onSettings = onNavigateToSettings,
        onRefresh = { viewModel.loadData() },
        onChangeTomorrow = { viewModel.openOverride() },
        onTurnOff = { viewModel.applyOverride(DayOverrideMode.OFF, null) },
        onActivate = { viewModel.activateEntity(it) }
    )

    if (showOverride) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeOverride() },
            sheetState = sheetState
        ) {
            val editorDate = (uiState as? HomeUiState.Ready)?.date ?: LocalDate.now().plusDays(1)
            TomorrowEditor(
                date = editorDate,
                onCustom = { viewModel.applyOverride(DayOverrideMode.CUSTOM, it) },
                onOff = { viewModel.applyOverride(DayOverrideMode.OFF, null) },
                onForce = { viewModel.applyOverride(DayOverrideMode.FORCE_ON, null) },
                onDismiss = { viewModel.closeOverride() }
            )
        }
    }
}


@Composable
fun MorningDashboard(
    state: HomeUiState,
    entities: List<HomeAssistantEntity>,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onChangeTomorrow: () -> Unit,
    onTurnOff: () -> Unit,
    onActivate: (String) -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        when (state) {
            HomeUiState.Loading -> LoadingMorning(dark, onSettings, padding)
            is HomeUiState.Error -> ErrorMorning(state.message, onRefresh, onSettings, padding)
            is HomeUiState.Ready -> ReadyMorning(
                state = state,
                entities = entities,
                dark = dark,
                onSettings = onSettings,
                onChangeTomorrow = onChangeTomorrow,
                onTurnOff = onTurnOff,
                onActivate = onActivate,
                padding = padding
            )
        }
    }
}

private fun Color.luminance(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

/** Farben des Hero-Bereichs: eine einfarbige Fläche, kein Verlauf. */
private class HeroColors(val container: Color, val ink: Color, val panel: Color)

@Composable
private fun heroColors(dynamic: Boolean): HeroColors {
    val scheme = MaterialTheme.colorScheme
    return if (dynamic) {
        HeroColors(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.onPrimaryContainer.copy(alpha = 0.10f))
    } else {
        HeroColors(scheme.surface, scheme.onSurface, scheme.onSurface.copy(alpha = 0.07f))
    }
}

private val HeroShape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)

/** Karten: im festen Schema weiße/dunkle Fläche mit Rand, bei Dynamic Color getönte Container-Fläche. */
@Composable
private fun HomeCard(
    dynamic: Boolean,
    modifier: Modifier = Modifier,
    container: Color? = null,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.extraLarge,
        color = container ?: if (dynamic) scheme.surfaceContainerHigh else scheme.surface,
        border = if (dynamic) null else BorderStroke(1.dp, scheme.outline.copy(alpha = 0.7f)),
        content = content
    )
}

@Composable
private fun CardTitle(icon: ImageVector, title: String, tint: Color, trailing: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
private fun LoadingMorning(dark: Boolean, onSettings: () -> Unit, padding: PaddingValues) {
    val colors = heroColors(dynamic = false)
    Column(Modifier.fillMaxSize().padding(padding)) {
        HeroHeader(colors = colors, dateLabel = "Wecker wird vorbereitet", onSettings = onSettings) {
            CircularProgressIndicator(
                color = colors.ink,
                trackColor = colors.ink.copy(alpha = 0.15f),
                strokeWidth = 4.dp,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text("Stundenplan und Zug werden gelesen …", color = colors.ink, style = MaterialTheme.typography.bodyLarge)
        }
        Column(
            Modifier.padding(horizontal = 20.dp).padding(top = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(2) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                )
            }
        }
    }
}

@Composable
private fun ErrorMorning(message: String, onRefresh: () -> Unit, onSettings: () -> Unit, padding: PaddingValues) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text("Der Morgen lässt sich gerade nicht laden", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRefresh, modifier = Modifier.heightIn(min = 48.dp)) { Text("Erneut versuchen") }
        TextButton(onClick = onSettings) { Text("Einstellungen") }
    }
}

@Composable
private fun ReadyMorning(
    state: HomeUiState.Ready,
    entities: List<HomeAssistantEntity>,
    dark: Boolean,
    onSettings: () -> Unit,
    onChangeTomorrow: () -> Unit,
    onTurnOff: () -> Unit,
    onActivate: (String) -> Unit,
    padding: PaddingValues
) {
    val plan = state.plan
    val dynamic = state.dynamicColor
    val colors = heroColors(dynamic)
    val today = LocalDate.now(LocalHomeClock.current)
    val dateLabel = state.date.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN))
    val dayName = DayLabel.capitalized(state.date, today)
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            HeroHeader(colors = colors, dateLabel = dateLabel, onSettings = onSettings) {
                HeroTime(plan, state.date, state.lightHint, state.leaveHint, state.extraLines, colors)
            }
        }
        item {
            Column(
                Modifier.padding(horizontal = 20.dp).padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TrainCard(plan, state.date, dynamic)
                SmartHomeCard(state.wakeActions, entities, onActivate, dynamic)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onChangeTomorrow,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    ) { Text("$dayName anders", textAlign = TextAlign.Center) }
                    FilledTonalButton(
                        onClick = onTurnOff,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    ) { Text("$dayName aus", textAlign = TextAlign.Center) }
                }
            }
        }
    }
}

@Composable
private fun HeroHeader(
    colors: HeroColors,
    dateLabel: String,
    onSettings: () -> Unit,
    body: @Composable () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(colors.container)
            .statusBarsPadding()
            .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 28.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Morgo", color = colors.ink.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge)
                    Text(dateLabel, color = colors.ink, style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Einstellungen", tint = colors.ink)
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.padding(end = 12.dp)) { body() }
        }
    }
}

@Composable
private fun HeroLine(icon: ImageVector, text: String, ink: Color, emphasized: Boolean = false) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = ink.copy(alpha = 0.85f), modifier = Modifier.padding(top = 2.dp).size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            color = ink,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun HeroTime(
    plan: AlarmPlan?,
    date: LocalDate,
    lightHint: String?,
    leaveHint: String?,
    extraLines: List<String>,
    colors: HeroColors
) {
    val ink = colors.ink
    val rings = plan?.rings == true
    val timeText = if (rings && plan != null) {
        plan.alarmTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    } else {
        "Kein Wecker"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (rings) Icons.Outlined.Alarm else Icons.Outlined.AlarmOff,
            contentDescription = null,
            tint = ink.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (rings) "Nächster Wecker" else "Wecker",
            color = ink.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelLarge
        )
    }
    AnimatedContent(targetState = timeText, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "weckzeit") { text ->
        Text(
            text = text,
            color = ink,
            style = if (rings) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displayMedium,
            modifier = Modifier.semantics { contentDescription = "Nächster Wecker $text" }
        )
    }
    if (rings && plan != null) {
        Countdown(date, plan.alarmTime, colors)
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(colors.panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val detail = buildString {
                plan.lessonNumber?.let { append("$it. Stunde") }
                plan.firstLesson?.let {
                    if (isNotEmpty()) append(" ")
                    append(it.startTime.format(DateTimeFormatter.ofPattern("HH:mm")))
                    if (it.subject.isNotBlank()) append(" · ${it.subject}")
                }
                if (isEmpty()) append(plan.reason)
            }
            HeroLine(Icons.Outlined.School, detail, ink, emphasized = true)
            if (lightHint != null) HeroLine(Icons.Outlined.Lightbulb, lightHint, ink)
            if (leaveHint != null) HeroLine(Icons.Outlined.DirectionsWalk, leaveHint, ink)
            extraLines.forEach { line -> HeroLine(Icons.Outlined.Alarm, line, ink) }
            if (plan.usedCache) HeroLine(Icons.Outlined.Info, "Stundenplan aus dem Zwischenspeicher", ink)
            if (plan.uncertain) HeroLine(Icons.Outlined.CloudOff, "WebUntis nicht erreichbar, der Wecker bleibt an", ink)
        }
    } else {
        Spacer(Modifier.height(6.dp))
        Text(
            plan?.reason ?: "Wecker ist ausgeschaltet",
            color = ink.copy(alpha = 0.92f),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun Countdown(date: LocalDate, time: LocalTime, colors: HeroColors) {
    var label by remember { mutableStateOf("") }
    val clock = LocalHomeClock.current
    LaunchedEffect(date, time, clock) {
        while (true) {
            label = CountdownText.label(LocalDateTime.now(clock), date.atTime(time))
            delay(30_000)
        }
    }
    if (label.isNotEmpty()) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .clip(CircleShape)
                .background(colors.panel)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            AnimatedContent(targetState = label, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "countdown") { text ->
                Text(text, color = colors.ink, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Zugstatus-Farben mit fester, geprüfter Kontrastwirkung in Hell und Dunkel (unabhängig von Dynamic Color). */
private class StatusColors(val label: String, val fg: Color, val container: Color)

private fun statusColors(status: ConnectionStatus, dark: Boolean): StatusColors = when (status) {
    ConnectionStatus.ON_TIME ->
        if (dark) StatusColors("pünktlich", Color(0xFF8FE0B0), Color(0xFF163D2A))
        else StatusColors("pünktlich", Color(0xFF14653F), Color(0xFFD9F3E4))
    ConnectionStatus.DELAYED ->
        if (dark) StatusColors("verspätet", Color(0xFFFFC27A), Color(0xFF4A3000))
        else StatusColors("verspätet", Color(0xFF7A4300), Color(0xFFFFE6C2))
    ConnectionStatus.CANCELLED ->
        if (dark) StatusColors("fällt aus", Color(0xFFFFB4AB), Color(0xFF5A1612))
        else StatusColors("fällt aus", Color(0xFF9C1B14), Color(0xFFFFDAD6))
}

@Composable
fun TrainCard(plan: AlarmPlan?, date: LocalDate = LocalDate.now().plusDays(1), dynamic: Boolean = false) {
    val train = plan?.trainConnection
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val status = train?.let { statusColors(it.status, dark) }
    val problem = train != null && train.status != ConnectionStatus.ON_TIME
    val container by animateColorAsState(
        if (problem && status != null) status.container
        else if (dynamic) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        label = "zugkarte"
    )
    HomeCard(dynamic = dynamic, container = container) {
        Column(Modifier.padding(20.dp)) {
            CardTitle(Icons.Outlined.Train, "Zug", MaterialTheme.colorScheme.primary) {
                if (status != null) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (problem) status.fg.copy(alpha = 0.16f) else status.container)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .semantics { contentDescription = "Zug ${status.label}" },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(status.fg))
                        Text("  ${status.label}", color = status.fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (train == null || status == null) {
                Text(
                    if (plan?.rings == false) "${DayLabel.capitalized(date, LocalDate.now(LocalHomeClock.current))} ist kein Zug nötig." else "Noch keine Verbindung für diesen Morgen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val fmt = DateTimeFormatter.ofPattern("HH:mm")
                val cancelled = train.status == ConnectionStatus.CANCELLED
                val onContainer = if (problem) status.fg else MaterialTheme.colorScheme.onSurface
                val muted = if (problem) status.fg.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        train.departure.plannedTime.format(fmt),
                        style = MaterialTheme.typography.headlineLarge,
                        color = onContainer,
                        textDecoration = if (cancelled) TextDecoration.LineThrough else null
                    )
                    val actual = train.departure.actualTime
                    if (actual != null && actual != train.departure.plannedTime && !cancelled) {
                        Text(
                            "  ${actual.format(fmt)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = status.fg
                        )
                    }
                    Text(
                        "  ab ${train.departure.station}",
                        style = MaterialTheme.typography.titleMedium,
                        color = onContainer,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "an ${train.arrival.plannedTime.format(fmt)} ${train.arrival.station}",
                    color = muted,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
fun SmartHomeCard(
    actions: List<String>,
    entities: List<HomeAssistantEntity>,
    onActivate: (String) -> Unit,
    dynamic: Boolean = false
) {
    HomeCard(dynamic = dynamic) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle(Icons.Outlined.WbSunny, "Smarthome", MaterialTheme.colorScheme.tertiaryForIcon())
            val items = WakeActionList.resolve(actions, entities)
            if (items.isEmpty()) {
                Text(
                    "Beim Wecken passiert hier noch nichts. Home Assistant kannst du unter Smarthome verbinden.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "${items.size} Aktion${if (items.size == 1) "" else "en"} beim Wecken",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                items.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                            .clickable { onActivate(item.entityId) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.name,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

/** Das helle Sonnengelb des festen Schemas ist als Icon auf Weiß zu schwach; dort die Primärfarbe nehmen. */
@Composable
private fun androidx.compose.material3.ColorScheme.tertiaryForIcon(): Color =
    if (tertiary.luminance() > 0.6f && background.luminance() > 0.5f) primary else tertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TomorrowEditor(
    onCustom: (LocalTime) -> Unit,
    onOff: () -> Unit,
    onForce: () -> Unit,
    onDismiss: () -> Unit,
    date: LocalDate = LocalDate.now(LocalHomeClock.current).plusDays(1)
) {
    val today = LocalDate.now(LocalHomeClock.current)
    val picker = rememberTimePickerState(initialHour = 6, initialMinute = 30, is24Hour = true)
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("Nur für ${DayLabel.short(date, today)}", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Gilt einmal und wird danach verworfen.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TimePicker(state = picker)
        Button(
            onClick = { onCustom(LocalTime.of(picker.hour, picker.minute)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text("Diese Weckzeit") }
        FilledTonalButton(onClick = onOff, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text("Wecker ${DayLabel.at(date, today)} aus")
        }
        OutlinedButton(onClick = onForce, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text("Trotzdem einschalten")
        }
        TextButton(onClick = onDismiss) { Text("Abbrechen") }
    }
}
