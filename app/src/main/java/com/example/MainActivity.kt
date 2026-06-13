package com.example

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.DividerColor
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GhostGray
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg),
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets.safeDrawing
                ) { innerPadding ->
                    MainScreen(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: JamEngineViewModel = viewModel()
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Observe StateFlow properties
    val isListening by viewModel.isListening.collectAsState()
    val detectedNote by viewModel.detectedNote.collectAsState()
    val detectedFrequency by viewModel.detectedFrequency.collectAsState()
    val rmsAmplitude by viewModel.rmsAmplitude.collectAsState()
    val detectedKey by viewModel.detectedKey.collectAsState()
    val detectedBPM by viewModel.detectedBPM.collectAsState()
    val rawWaveform by viewModel.rawWaveform.collectAsState()
    val permissionDenied by viewModel.permissionDenied.collectAsState()

    val vibeText by viewModel.vibeText.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val selectedChips by viewModel.selectedChips.collectAsState()
    val soundDensity by viewModel.soundDensity.collectAsState()

    val progressionMode by viewModel.progressionMode.collectAsState()
    val customProgressionInput by viewModel.customProgressionInput.collectAsState()
    val generatedChordSequence by viewModel.generatedChordSequence.collectAsState()

    val isGenerating by viewModel.isGenerating.collectAsState()
    val terminalLogs by viewModel.terminalLogs.collectAsState()
    val jsonPayload by viewModel.jsonPayload.collectAsState()
    val generatedTrackName by viewModel.generatedTrackName.collectAsState()
    val isSettingsSaved by viewModel.isSettingsSaved.collectAsState()
    val isOnsetPulse by viewModel.isOnsetPulse.collectAsState()
    val isRhythmLocked by viewModel.isRhythmLocked.collectAsState()

    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsState()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsState()
    val isLooping by viewModel.isLooping.collectAsState()
    val selectedPresetIndex by viewModel.selectedPresetIndex.collectAsState()

    val isMetronomeEnabled by viewModel.isMetronomeEnabled.collectAsState()
    val metronomeTickState by viewModel.metronomeTickState.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()
    val exportMessage by viewModel.exportMessage.collectAsState()

    LaunchedEffect(exportMessage) {
        exportMessage?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearExportMessage()
        }
    }

    var showTerminalDetail by remember { mutableStateOf(false) }

    // Audio recording permission state launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.toggleListen(isGranted)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- Header Section ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "AUDIO DNA",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 1.sp,
                    style = TextStyle(
                        brush = Brush.horizontalGradient(listOf(ElectricCyan, NeonPurple))
                    ),
                    modifier = Modifier.testTag("app_brand_title")
                )
                Text(
                    text = "& JAM SYSTEM",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GhostGray,
                    letterSpacing = 2.sp
                )
            }

            // Beautiful Glow indicator for mic activity
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurface)
                    .border(1.dp, if (isListening) ElectricCyan.copy(alpha = 0.5f) else DividerColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isListening) ElectricCyan else Color.DarkGray)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isListening) "ANALYZER ACTIVE" else "STUDIO OFF",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isListening) ElectricCyan else TextSecondary,
                    letterSpacing = 1.sp
                )
            }
        }

        // --- SECTION 1: LISTEN & AUDIO DNA MONITOR ---
        AudioDNAMonitorCard(
            isListening = isListening,
            detectedNote = detectedNote,
            detectedFrequency = detectedFrequency,
            rmsAmplitude = rmsAmplitude,
            detectedKey = detectedKey,
            detectedBPM = detectedBPM,
            rawWaveform = rawWaveform,
            permissionDenied = permissionDenied,
            isSettingsSaved = isSettingsSaved,
            isOnsetPulse = isOnsetPulse,
            isRhythmLocked = isRhythmLocked,
            onManualTap = viewModel::triggerManualTap,
            onSaveSettings = viewModel::saveSettingsManually,
            onListenToggle = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    viewModel.toggleListen(true)
                } else {
                    permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION 2: STEER THE VIBE (INPUTS) ---
        VibeConfigureCard(
            vibeText = vibeText,
            selectedGenre = selectedGenre,
            selectedChips = selectedChips,
            soundDensity = soundDensity,
            onVibeChanged = viewModel::setVibeText,
            onGenreChanged = viewModel::setGenre,
            onChipToggled = viewModel::toggleChip,
            onDensityChanged = viewModel::setSoundDensity,
            onDoneKeyboard = { keyboardController?.hide() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION 2.5: SCALE HARMONY & CHORD ENGINE (CHORDS) ---
        ChordProgressionSelectorCard(
            progressionMode = progressionMode,
            customProgressionInput = customProgressionInput,
            detectedKey = detectedKey,
            translateFn = viewModel::translateRomanToChords,
            onModeChanged = viewModel::setProgressionMode,
            onInputChanged = viewModel::setCustomProgressionInput
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Preset Track Selector Row
        PresetSelectorSection(
            presetTracks = viewModel.presetTracks,
            selectedIndex = selectedPresetIndex,
            onSelectPreset = { index ->
                viewModel.selectPresetTrack(index)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION 3: GENERATE BUTTON & LOADER ---
        GenerateJamButtonSection(
            isGenerating = isGenerating,
            terminalLogs = terminalLogs,
            jsonPayload = jsonPayload,
            showTerminalDetail = showTerminalDetail,
            onToggleTerminalDetail = { showTerminalDetail = !showTerminalDetail },
            onGenerateClicked = {
                keyboardController?.hide()
                viewModel.generateJamTrack()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION 4: MEDIAPLAYER BACKING TRACK CARD ---
        ExoPlayerPlayCard(
            isPlaying = isPlaying,
            playbackProgress = playbackProgress,
            playbackPositionMs = playbackPositionMs,
            playbackDurationMs = playbackDurationMs,
            isLooping = isLooping,
            trackName = generatedTrackName,
            detectedKey = detectedKey,
            detectedBPM = detectedBPM,
            generatedChordSequence = generatedChordSequence,
            isMetronomeEnabled = isMetronomeEnabled,
            metronomeTickState = metronomeTickState,
            isExporting = isExporting,
            onPlayPauseClicked = { viewModel.togglePlayPause() },
            onLoopToggled = { viewModel.toggleLooping() },
            onScrub = { progress -> viewModel.seekToProgress(progress) },
            onMetronomeClicked = { viewModel.toggleMetronome() },
            onExportClicked = { viewModel.exportCurrentlyPlayingTrack() }
        )

        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "AI Studio Build • Pure Performance Engine",
            fontSize = 9.sp,
            color = GhostGray,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
    }
}

@Composable
fun AudioDNAMonitorCard(
    isListening: Boolean,
    detectedNote: String,
    detectedFrequency: Double,
    rmsAmplitude: Double,
    detectedKey: String,
    detectedBPM: Int,
    rawWaveform: FloatArray,
    permissionDenied: Boolean,
    isSettingsSaved: Boolean,
    isOnsetPulse: Boolean,
    isRhythmLocked: Boolean,
    onManualTap: () -> Unit,
    onSaveSettings: () -> Unit,
    onListenToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_dna_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStrokeCustom(1.dp, DividerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Title + Listen Action Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Real-time Tracker",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Sing or strum guitar to analyze",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                // Styled modern listen Switch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(32.dp))
                        .clickable { onListenToggle() }
                        .background(if (isListening) ElectricCyan.copy(alpha = 0.15f) else ObsidianBg)
                        .border(1.dp, if (isListening) ElectricCyan else DividerColor, RoundedCornerShape(32.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "LISTEN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isListening) ElectricCyan else TextPrimary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isListening,
                        onCheckedChange = { onListenToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ElectricCyan,
                            checkedTrackColor = ElectricCyan.copy(alpha = 0.3f),
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .height(24.dp)
                            .testTag("mic_listen_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Waveform Box Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBg)
                    .border(1.dp, DividerColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (isListening && rmsAmplitude > 50) {
                    CustomWaveformCanvas(
                        waveform = rawWaveform,
                        rms = rmsAmplitude
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isListening) "Listening... Waiting for audio input" else "Muted. Toggle LISTEN to check tuner",
                            fontSize = 11.sp,
                            color = GhostGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Pitch, BPM and Key dashboard row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Pitch (Note) display
                MetricBox(
                    label = "DETECTED PITCH",
                    value = if (isListening && detectedFrequency > 0) detectedNote else "---",
                    subValue = if (isListening && detectedFrequency > 0) String.format(Locale.US, "%.1f Hz", detectedFrequency) else "no signal",
                    accentColor = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Key estimate
                MetricBox(
                    label = "ESTIMATED KEY",
                    value = detectedKey,
                    subValue = "based on DNA",
                    accentColor = NeonPurple,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // BPM estimate
                MetricBox(
                    label = "ESTIMATED BPM",
                    value = "$detectedBPM",
                    subValue = "rhythmic pulse",
                    accentColor = CyberOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            // Permission Error State Warning
            AnimatedVisibility(visible = permissionDenied) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberOrange.copy(alpha = 0.12f))
                        .border(1.dp, CyberOrange, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning Info",
                        tint = CyberOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recording audio permission was denied. Microphone is required for real-time chord detection.",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rhythm / Tempo Sync Controller HUD
            Text(
                text = "RHYTHM ANALYSIS & TEMPO SYNC",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBg)
                    .border(1.dp, DividerColor, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Flashing pulse indicator representing actual beat onset
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (isOnsetPulse) CyberOrange else CyberOrange.copy(alpha = 0.2f)
                            )
                            .border(
                                1.dp,
                                if (isOnsetPulse) Color.White else CyberOrange.copy(alpha = 0.4f),
                                CircleShape
                            )
                            .testTag("rhythm_pulse_indicator")
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = if (isRhythmLocked) "🔒 TEMPO SYNCED" else "⏳ ANALYZING RHYTHM",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRhythmLocked) ElectricCyan else CyberOrange,
                            modifier = Modifier.testTag("rhythm_status_text")
                        )
                        Text(
                            text = if (isRhythmLocked) "Synced to user input at $detectedBPM BPM!" else "Strum or clap 3+ beats to lock",
                            fontSize = 8.5.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Interactive Manual Tapper to tap-along & sync manually!
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onManualTap() }
                        .background(if (isOnsetPulse) CyberOrange.copy(alpha = 0.25f) else DividerColor.copy(alpha = 0.4f))
                        .border(1.dp, if (isOnsetPulse) CyberOrange else DividerColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("manual_tap_tempo_btn")
                ) {
                    Text(
                        text = "TAP TEMPO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOnsetPulse) CyberOrange else Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(DividerColor)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "💾",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = if (isSettingsSaved) "Session Settings Saved" else "Session changed",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettingsSaved) ElectricCyan else CyberOrange,
                        modifier = Modifier.testTag("db_status_text")
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSaveSettings() }
                        .background(if (isSettingsSaved) ObsidianBg else ElectricCyan.copy(alpha = 0.15f))
                        .border(1.dp, if (isSettingsSaved) DividerColor else ElectricCyan, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("save_settings_btn")
                ) {
                    Text(
                        text = if (isSettingsSaved) "PERSISTED" else "SAVE DNA",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isSettingsSaved) GhostGray else ElectricCyan
                    )
                }
            }
        }
    }
}

@Composable
fun CustomWaveformCanvas(
    waveform: FloatArray,
    rms: Double
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val middleY = height / 2

        // Visual design: Render beautiful symmetrical digital bar spikes
        val barCount = waveform.size
        val gap = 4f
        val totalGaps = (barCount - 1) * gap
        val barWidth = (width - totalGaps) / barCount

        val gridBrush = Brush.verticalGradient(
            listOf(ElectricCyan, NeonPurple)
        )

        for (i in waveform.indices) {
            val rawSample = waveform[i]
            // Amplification factor to make visual action dynamic but bounded
            val amplitude = (rawSample * (height * 0.75f)).coerceIn(-(height / 2), height / 2)
            val x = i * (barWidth + gap)

            // Draw a neat Rounded Line representing the amplitude wave
            drawRoundRect(
                brush = gridBrush,
                topLeft = Offset(x, middleY - abs(amplitude) - 2f),
                size = Size(barWidth, (abs(amplitude) * 2f).coerceAtLeast(4f)),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

@Composable
fun MetricBox(
    label: String,
    value: String,
    subValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
            .border(1.dp, DividerColor, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Text(
                text = label,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subValue,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeConfigureCard(
    vibeText: String,
    selectedGenre: String,
    selectedChips: Set<String>,
    soundDensity: Float,
    onVibeChanged: (String) -> Unit,
    onGenreChanged: (String) -> Unit,
    onChipToggled: (String) -> Unit,
    onDensityChanged: (Float) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vibe_config_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStrokeCustom(1.dp, DividerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Steer the Vibe",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = NeonPurple
            )
            Text(
                text = "Infuse musical personality into the generation",
                fontSize = 11.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Text Input Field styled elegantly
            OutlinedTextField(
                value = vibeText,
                onValueChange = onVibeChanged,
                label = { Text("Describe backing track style...") },
                placeholder = { Text("e.g., Moody slow blues, atmospheric acoustic") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("steer_the_vibe_input"),
                shape = RoundedCornerShape(10.dp),
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonPurple,
                    unfocusedBorderColor = DividerColor,
                    focusedLabelColor = NeonPurple,
                    unfocusedLabelColor = GhostGray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = ObsidianBg,
                    unfocusedContainerColor = ObsidianBg
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            var expandedGenre by remember { mutableStateOf(false) }

            Text(
                text = "BACKING TRACK GENRE",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .border(1.dp, DividerColor, RoundedCornerShape(10.dp))
                        .clickable { expandedGenre = !expandedGenre }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("genre_dropdown_selector"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🎵",
                            fontSize = 14.sp,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = selectedGenre,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = if (expandedGenre) "▲" else "▼",
                        color = NeonPurple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                DropdownMenu(
                    expanded = expandedGenre,
                    onDismissRequest = { expandedGenre = false },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .background(DarkSurface)
                        .border(1.dp, DividerColor, RoundedCornerShape(8.dp))
                        .testTag("genre_dropdown_menu")
                ) {
                    val genres = listOf("Rock", "Jazz", "Blues", "Electronic", "Ambient", "Funk", "Pop")
                    genres.forEach { genreName ->
                        val isCurrent = selectedGenre.equals(genreName, ignoreCase = true)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = genreName,
                                        color = if (isCurrent) NeonPurple else Color.White,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 14.sp
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "✓",
                                            color = NeonPurple,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onGenreChanged(genreName)
                                expandedGenre = false
                            },
                            modifier = Modifier.testTag("genre_item_$genreName")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "PRESET VIBES",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            val vibePresets = listOf("Lo-fi Jazz", "Hard Rock", "Ambient Synth", "Moody Blues", "Acoustic Folk")

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                vibePresets.forEach { preset ->
                    val isSelected = vibeText.equals(preset, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) NeonPurple.copy(alpha = 0.15f) else ObsidianBg)
                            .border(
                                1.dp,
                                if (isSelected) NeonPurple else DividerColor,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onVibeChanged(preset) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("vibe_preset_$preset")
                    ) {
                        Text(
                            text = preset,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Configuration Chips Section
            Text(
                text = "INSTRUMENT LAYERS",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            val chips = listOf("Mute Drums", "Mute Bass", "Only Bass & Drums", "Double Tempo", "Ambient Space")

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { chipName ->
                    val isSelected = selectedChips.contains(chipName)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onChipToggled(chipName) }
                            .background(if (isSelected) NeonPurple.copy(alpha = 0.2f) else ObsidianBg)
                            .border(
                                1.dp,
                                if (isSelected) NeonPurple else DividerColor,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("vibe_chip_$chipName")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NeonPurple)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = chipName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sound Density slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SOUND DENSITY",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = GhostGray,
                    letterSpacing = 1.sp
                )
                
                val densityValue = (soundDensity * 100).toInt()
                val densityLabel = when {
                    soundDensity < 0.25f -> "Sparse Accent"
                    soundDensity < 0.6f -> "Melodic Loop"
                    soundDensity < 0.85f -> "Full Ensemble"
                    else -> "Wall of Sound"
                }
                
                Text(
                    text = "$densityValue% ($densityLabel)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberOrange
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Slider(
                value = soundDensity,
                onValueChange = onDensityChanged,
                colors = SliderDefaults.colors(
                    activeTrackColor = CyberOrange,
                    inactiveTrackColor = DividerColor,
                    thumbColor = CyberOrange
                ),
                modifier = Modifier
                    .fillModifierHeight48()
                    .testTag("sound_density_slider")
            )
        }
    }
}

@Composable
fun PresetSelectorSection(
    presetTracks: List<JamEngineViewModel.PresetTrack>,
    selectedIndex: Int,
    onSelectPreset: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "PRESET JAM SELECTION",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = GhostGray,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presetTracks.forEachIndexed { index, track ->
                val isSelected = selectedIndex == index
                val borderGlow = if (isSelected) ElectricCyan else DividerColor
                val backgroundTint = if (isSelected) ElectricCyan.copy(alpha = 0.08f) else DarkSurface

                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(backgroundTint)
                        .border(1.dp, borderGlow, RoundedCornerShape(12.dp))
                        .clickable { onSelectPreset(index) }
                        .padding(12.dp)
                        .testTag("preset_track_card_$index")
                ) {
                    Column {
                        // Icon bubble
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) ElectricCyan else ObsidianBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "♫",
                                fontSize = 12.sp,
                                color = if (isSelected) ObsidianBg else ElectricCyan
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = track.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.defaultKey} @ ${track.defaultBpm} BPM",
                            fontSize = 9.sp,
                            color = GhostGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GenerateJamButtonSection(
    isGenerating: Boolean,
    terminalLogs: List<String>,
    jsonPayload: String,
    showTerminalDetail: Boolean,
    onToggleTerminalDetail: () -> Unit,
    onGenerateClicked: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onGenerateClicked,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("generate_jam_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(12.dp),
            enabled = !isGenerating
        ) {
            if (isGenerating) {
                Text(
                    text = "GENERATING JAM DNA...",
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = ObsidianBg
                )
            } else {
                Text(
                    text = "GENERATE JAM TRACK 🚀",
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    fontSize = 14.sp
                )
            }
        }

        // Expanded Terminal Log Simulator Box
        if (isGenerating || terminalLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF070A0F))
                    .border(1.dp, Color(0xFF1E2836), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isGenerating) CyberOrange else ElectricCyan)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GEMINI-API: models/lyria-3-clip-preview",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFA5B4FC)
                        )
                    }

                    // Toggle for viewing full formatted JSON request payload
                    Text(
                        text = if (showTerminalDetail) "HIDE PAYLOAD" else "VIEW PAYLOAD JSON",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = ElectricCyan,
                        modifier = Modifier
                            .clickable { onToggleTerminalDetail() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (showTerminalDetail && jsonPayload.isNotEmpty()) {
                    Text(
                        text = jsonPayload,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF22C55E), // Terminal green
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E2836)))
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Standard terminal output logs simulation
                terminalLogs.forEach { log ->
                    Text(
                        text = log,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (log.contains("Success")) ElectricCyan else Color(0xFFD1D5DB),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                if (isGenerating) {
                    Text(
                        text = "█ compiling audio stream packets...",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberOrange,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ExoPlayerPlayCard(
    isPlaying: Boolean,
    playbackProgress: Float,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    isLooping: Boolean,
    trackName: String,
    detectedKey: String,
    detectedBPM: Int,
    generatedChordSequence: String,
    isMetronomeEnabled: Boolean,
    metronomeTickState: Boolean,
    isExporting: Boolean,
    onPlayPauseClicked: () -> Unit,
    onLoopToggled: () -> Unit,
    onScrub: (Float) -> Unit,
    onMetronomeClicked: () -> Unit,
    onExportClicked: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exo_player_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStrokeCustom(1.dp, DividerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Track metadata & active looping indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.radialGradient(listOf(NeonPurple, Color.Black)))
                            .border(1.dp, NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "▶",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "ENGAGED BACKING TRACK",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonPurple,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = trackName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.testTag("player_track_name")
                        )
                    }
                }

                // Loop Toggle Switch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onLoopToggled() }
                        .padding(4.dp)
                ) {
                    Text(
                        text = "LOOP",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLooping) CyberOrange else GhostGray
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = isLooping,
                        onCheckedChange = { onLoopToggled() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberOrange,
                            checkedTrackColor = CyberOrange.copy(alpha = 0.3f),
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .height(20.dp)
                            .testTag("loop_toggle_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real-time audio adaptive visualizer
            JamTrackVisualizer(
                isPlaying = isPlaying,
                bpm = detectedBPM,
                musicalKey = detectedKey
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Metronome active HUD overlay if enabled
            AnimatedVisibility(visible = isMetronomeEnabled) {
                // Swinging retro analog gauge or ticking visual bar
                var isRightSwing by remember { mutableStateOf(false) }
                LaunchedEffect(metronomeTickState) {
                    if (metronomeTickState) {
                        isRightSwing = !isRightSwing
                    }
                }
                
                val swingAngle by animateFloatAsState(
                    targetValue = if (isRightSwing) 35f else -35f,
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "pendulum_swing"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (metronomeTickState) CyberOrange else ElectricCyan)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "METRONOME HUD OVERLAY",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Text(
                                text = "$detectedBPM BPM",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = GhostGray
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Custom drawn pendulum canvas for high-fidelity interactive feedback!
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val pivotX = w / 2f
                            val pivotY = 2f

                            // Draw arc scale background ticks
                            val tickCount = 13
                            for (t in 0 until tickCount) {
                                val fraction = t.toFloat() / (tickCount - 1).toFloat()
                                val tickAngleDeg = -45f + (90f * fraction)
                                val rad = Math.toRadians(tickAngleDeg.toDouble())
                                val tsX = pivotX + sin(rad).toFloat() * (h * 0.9f)
                                val tsY = pivotY + cos(rad).toFloat() * (h * 0.9f)
                                drawCircle(
                                    color = if (Math.abs(tickAngleDeg - swingAngle) < 15f && metronomeTickState) CyberOrange else DividerColor.copy(alpha = 0.5f),
                                    radius = if (Math.abs(tickAngleDeg - swingAngle) < 15f && metronomeTickState) 3f else 1.5f,
                                    center = Offset(tsX, tsY)
                                )
                            }

                            // Calculate needle position based on springed swing angle
                            val needleRad = Math.toRadians(swingAngle.toDouble())
                            val needleX = pivotX + sin(needleRad).toFloat() * (h * 0.85f)
                            val needleY = pivotY + cos(needleRad).toFloat() * (h * 0.85f)

                            // Pivot line
                            drawLine(
                                color = if (metronomeTickState) CyberOrange else NeonPurple,
                                start = Offset(pivotX, pivotY),
                                end = Offset(needleX, needleY),
                                strokeWidth = 2.5f
                            )

                            // Draw core tip
                            drawCircle(
                                color = if (metronomeTickState) CyberOrange else NeonPurple,
                                radius = 4.5f,
                                center = Offset(needleX, needleY)
                            )
                            
                            // Draw pivot pin
                            drawCircle(
                                color = Color.White,
                                radius = 2.5f,
                                center = Offset(pivotX, pivotY)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar Slider Row
            Slider(
                value = playbackProgress,
                onValueChange = onScrub,
                colors = SliderDefaults.colors(
                    activeTrackColor = NeonPurple,
                    inactiveTrackColor = DividerColor,
                    thumbColor = NeonPurple
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillModifierHeight48()
                    .testTag("playback_scrubber")
            )

            // Duration labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(playbackPositionMs),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = formatTime(playbackDurationMs),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Real-time calculated backing chords sequence display
            if (generatedChordSequence.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                ScrollingChordDisplayOverlay(
                    generatedChordSequence = generatedChordSequence,
                    detectedKey = detectedKey,
                    playbackPositionMs = playbackPositionMs,
                    playbackDurationMs = playbackDurationMs,
                    isPlaying = isPlaying,
                    modifier = Modifier.testTag("chord_display_overlay")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Playback & Tool Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Metronome Toggle Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMetronomeEnabled) ElectricCyan.copy(alpha = 0.12f) else ObsidianBg)
                        .border(
                            1.dp,
                            if (isMetronomeEnabled) ElectricCyan else DividerColor,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onMetronomeClicked() }
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                        .testTag("metronome_toggle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isMetronomeEnabled && metronomeTickState) CyberOrange else if (isMetronomeEnabled) ElectricCyan else GhostGray)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isMetronomeEnabled) "METRO ON" else "METRO OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isMetronomeEnabled) ElectricCyan else GhostGray
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Center: Play / Pause Circle Button
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) Color.White else NeonPurple)
                        .clickable { onPlayPauseClicked() }
                        .testTag("play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPlaying) "⏸" else "▶",
                        fontSize = 20.sp,
                        color = if (isPlaying) ObsidianBg else Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = if (isPlaying) 0.dp else 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right: Export Track Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isExporting) NeonPurple.copy(alpha = 0.12f) else ObsidianBg)
                        .border(
                            1.dp,
                            if (isExporting) NeonPurple else DividerColor,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = !isExporting) { onExportClicked() }
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                        .testTag("export_backing_track_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                color = NeonPurple,
                                strokeWidth = 1.5.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SAVING...",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurple
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Export Track icon",
                                tint = GhostGray,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "EXPORT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GhostGray
                            )
                        }
                    }
                }
            }
        }
    }
}

// Helper to expand sliders touch targets to 48dp+ to adhere to Android Accessibility
fun Modifier.fillModifierHeight48(): Modifier = this.height(48.dp)

// Custom implementation of Border Stroke that supports rich Jetpack Compose configurations
@Composable
fun BorderStrokeCustom(width: androidx.compose.ui.unit.Dp, color: Color) = androidx.compose.foundation.BorderStroke(width, color)

// Helper to format ExoPlayer position ms to 00:00 style
fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordProgressionSelectorCard(
    progressionMode: String,
    customProgressionInput: String,
    detectedKey: String,
    translateFn: (String, String, String) -> String,
    onModeChanged: (String) -> Unit,
    onInputChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chord_progression_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStrokeCustom(1.dp, DividerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Scale Harmony & Chord Engine",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ElectricCyan
            )
            Text(
                text = "Optionally guide or suggest chord structures for the AI jam track",
                fontSize = 11.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Two toggle buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // AI Suggest
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (progressionMode == "AI") ElectricCyan.copy(alpha = 0.12f) else ObsidianBg)
                        .border(1.dp, if (progressionMode == "AI") ElectricCyan else DividerColor, RoundedCornerShape(10.dp))
                        .clickable { onModeChanged("AI") }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "AI Suggest Progression",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (progressionMode == "AI") ElectricCyan else GhostGray
                        )
                        Text(
                            text = "Based on $detectedKey",
                            fontSize = 8.5.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Custom Input
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (progressionMode == "CUSTOM") ElectricCyan.copy(alpha = 0.12f) else ObsidianBg)
                        .border(1.dp, if (progressionMode == "CUSTOM") ElectricCyan else DividerColor, RoundedCornerShape(10.dp))
                        .clickable { onModeChanged("CUSTOM") }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Custom Progression",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (progressionMode == "CUSTOM") ElectricCyan else GhostGray
                        )
                        Text(
                            text = "Input Roman numerals or chords",
                            fontSize = 8.5.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Custom Input block
            AnimatedVisibility(visible = progressionMode == "CUSTOM") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = customProgressionInput,
                        onValueChange = onInputChanged,
                        label = { Text("Enter Roman Progressions or actual chords") },
                        placeholder = { Text("e.g., I - IV - V  or  ii - V - I  or  Am - D - G") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_chords_input"),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = DividerColor,
                            focusedLabelColor = ElectricCyan,
                            unfocusedLabelColor = GhostGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "QUICK ROMAN PRESETS",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = GhostGray,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("I - IV - V", "I - V - vi - IV", "ii - V - I", "I - vi - IV - V").forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ObsidianBg)
                                    .border(1.dp, if (customProgressionInput == preset) ElectricCyan else DividerColor, RoundedCornerShape(8.dp))
                                    .clickable { onInputChanged(preset) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (customProgressionInput == preset) ElectricCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pre-visualized chord mapping outputs
            val previewSequence = remember(detectedKey, progressionMode, customProgressionInput) {
                translateFn(detectedKey, progressionMode, customProgressionInput)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBg)
                    .border(1.dp, DividerColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PRE-VISUALIZED CHORD MAP IN $detectedKey",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = GhostGray,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = previewSequence.ifEmpty { "---" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberOrange
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Preview indicator",
                        tint = GhostGray.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun JamTrackVisualizer(
    isPlaying: Boolean,
    bpm: Int,
    musicalKey: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "visualizer_drift")
    val timeState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    var currentPulseScale by remember { mutableStateOf(1f) }

    LaunchedEffect(isPlaying, bpm) {
        if (isPlaying) {
            val beatIntervalMs = (60f / bpm.coerceAtLeast(40)) * 1000f
            while (true) {
                currentPulseScale = 1.35f
                delay(100)
                currentPulseScale = 1.0f
                delay((beatIntervalMs - 100f).toLong().coerceAtLeast(10))
            }
        } else {
            currentPulseScale = 1.0f
        }
    }

    val livePulseScale by animateFloatAsState(
        targetValue = currentPulseScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "pulse_spring"
    )

    val primaryColor = remember(musicalKey) {
        when {
            musicalKey.contains("Minor", ignoreCase = true) -> ElectricCyan
            musicalKey.contains("Major", ignoreCase = true) -> NeonPurple
            musicalKey.contains("Drop D", ignoreCase = true) -> CyberOrange
            else -> Color(0xFF10B981)
        }
    }

    val secondaryColor = remember(musicalKey) {
        when {
            musicalKey.contains("Minor", ignoreCase = true) -> Color(0xFF3B82F6)
            musicalKey.contains("Major", ignoreCase = true) -> Color(0xFFEC4899)
            musicalKey.contains("Drop D", ignoreCase = true) -> Color(0xFFEF4444)
            else -> Color(0xFF06B6D4)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
            .border(1.dp, DividerColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f
            val time = timeState.value

            drawLine(
                color = DividerColor.copy(alpha = 0.3f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 1f
            )

            val pathMajor = Path()
            val pathMinor = Path()

            pathMajor.moveTo(0f, centerY)
            pathMinor.moveTo(0f, centerY)

            val pointsCount = 45
            val step = width / pointsCount

            val intensity = if (isPlaying) 1.0f else 0.08f
            val amplitudeBase = (height * 0.35f) * intensity * livePulseScale

            val pi = 3.14159265f

            for (i in 0..pointsCount) {
                val x = i * step
                val angleMajor = (i.toFloat() / pointsCount.toFloat()) * (4f * pi) + time
                val yMajor = centerY + sin(angleMajor) * amplitudeBase

                val angleMinor = (i.toFloat() / pointsCount.toFloat()) * (6f * pi) - (time * 1.2f)
                val yMinor = centerY + cos(angleMinor) * (amplitudeBase * 0.6f)

                pathMajor.lineTo(x, yMajor)
                pathMinor.lineTo(x, yMinor)
            }

            drawPath(
                path = pathMajor,
                brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )

            drawPath(
                path = pathMinor,
                brush = Brush.horizontalGradient(listOf(secondaryColor.copy(alpha = 0.5f), primaryColor.copy(alpha = 0.5f))),
                style = Stroke(width = 2f, cap = StrokeCap.Round)
            )

            val particleCount = 12
            for (p in 0 until particleCount) {
                val offsetFraction = p.toFloat() / particleCount.toFloat()
                val particleX = offsetFraction * width
                val particlePhase = offsetFraction * 2f * pi + (time * 1.4f)
                
                val bounceAmp = (height * 0.25f) * intensity * livePulseScale
                val particleY = centerY + sin(particlePhase) * bounceAmp

                drawCircle(
                    color = primaryColor.copy(alpha = if (isPlaying) 0.8f else 0.3f),
                    radius = (4f + sin(particlePhase) * 1.5f) * (if (isPlaying) 1.25f else 0.8f),
                    center = Offset(particleX, particleY)
                )

                if (isPlaying && p % 2 == 0) {
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.6f),
                        radius = 2.5f,
                        center = Offset(particleX + cos(particlePhase * 2f) * 12f, particleY + sin(particlePhase * 1.5f) * 8f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "PULSING SPECTRUM • ${bpm} BPM • $musicalKey",
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = GhostGray,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun ScrollingChordDisplayOverlay(
    generatedChordSequence: String,
    detectedKey: String,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val chordsList = remember(generatedChordSequence) {
        generatedChordSequence.split(Regex("[-]+")).map { it.trim() }.filter { it.isNotEmpty() }
    }

    if (chordsList.isEmpty()) return

    // Segment duration for each chord
    val segmentDurationMs = if (chordsList.isNotEmpty()) {
        playbackDurationMs / chordsList.size
    } else {
        1L
    }

    // Active chord index calculation
    val activeIndex = if (playbackDurationMs > 0 && chordsList.isNotEmpty()) {
        val rawIndex = (playbackPositionMs * chordsList.size) / playbackDurationMs
        rawIndex.toInt().coerceIn(0, chordsList.lastIndex)
    } else {
        0
    }

    // State for LazyRow automatic centering scrolling
    val listState = rememberLazyListState()

    // Smooth scroll to keep the active index centered or visible
    LaunchedEffect(activeIndex) {
        if (chordsList.isNotEmpty()) {
            listState.animateScrollToItem(index = activeIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurfaceVariant)
            .border(1.dp, DividerColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) ElectricCyan else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIVE CHORD TELEPROMPTER • $detectedKey",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = GhostGray,
                        letterSpacing = 0.5.sp
                    )
                }

                if (chordsList.isNotEmpty() && activeIndex in chordsList.indices) {
                    Text(
                        text = "CHORD ${activeIndex + 1} OF ${chordsList.size}",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Scrolling chord display tape
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 40.dp) // Centering padding for first/last elements
            ) {
                itemsIndexed(chordsList) { i, chord ->
                    val isActive = i == activeIndex
                    val isPast = i < activeIndex
                    val isFuture = i > activeIndex

                    val cardBg = when {
                        isActive -> ElectricCyan.copy(alpha = 0.15f)
                        isPast -> ObsidianBg.copy(alpha = 0.5f)
                        else -> ObsidianBg
                    }

                    val borderColor = when {
                        isActive -> ElectricCyan
                        isPast -> DividerColor.copy(alpha = 0.3f)
                        else -> DividerColor
                    }

                    val textColor = when {
                        isActive -> Color.White
                        isPast -> GhostGray.copy(alpha = 0.4f)
                        else -> GhostGray
                    }

                    val scaleMultiplier = if (isActive) 1.15f else 0.9f
                    val springScale by animateFloatAsState(
                        targetValue = scaleMultiplier,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "chord_scale"
                    )

                    // For the active chord, compute internal time progress filling
                    val activeProgress = if (isActive && segmentDurationMs > 0) {
                        val startMs = i * segmentDurationMs
                        ((playbackPositionMs - startMs).toFloat() / segmentDurationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = springScale
                                scaleY = springScale
                            }
                            .width(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardBg)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = chord,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = textColor,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        // Progress indicator or label
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (isPast) ElectricCyan.copy(alpha = 0.3f) else DividerColor.copy(alpha = 0.3f))
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(activeProgress)
                                        .height(3.dp)
                                        .background(ElectricCyan)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                isActive -> "PLAYING"
                                isPast -> "PAST"
                                else -> "UPCOMING"
                            },
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isActive -> ElectricCyan
                                isPast -> GhostGray.copy(alpha = 0.4f)
                                else -> GhostGray.copy(alpha = 0.7f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}
