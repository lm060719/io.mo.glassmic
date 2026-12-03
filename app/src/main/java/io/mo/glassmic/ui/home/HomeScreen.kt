package io.mo.glassmic.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import io.mo.glassmic.R
import io.mo.glassmic.data.runtime.HookActivity
import io.mo.glassmic.proto.PlaybackPolicy
import io.mo.glassmic.ui.common.GlassCard
import io.mo.glassmic.ui.common.GlassPage
import io.mo.glassmic.ui.common.GroupCard
import io.mo.glassmic.ui.common.LargeTitle
import io.mo.glassmic.ui.common.MonoFamily
import io.mo.glassmic.ui.common.Segmented
import io.mo.glassmic.ui.common.SettingRow
import io.mo.glassmic.ui.common.SoftButton
import io.mo.glassmic.ui.common.ToggleRow
import io.mo.glassmic.ui.common.glass
import io.mo.glassmic.ui.common.liquidClickable

@Composable
fun HomeScreen(
    onOpenLibrary: () -> Unit,
    onOpenScope: () -> Unit,
    onOpenDiagnostic: () -> Unit,
    vm: HomeViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    val policyStatus by vm.policyStatus.collectAsState()
    val t = glass

    GlassPage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LargeTitle(stringResource(R.string.home_brand))

            GroupCard {
                ToggleRow(
                    title = stringResource(R.string.home_virtual_mic),
                    checked = state.running,
                    onChange = vm::toggleMaster
                )
                ToggleRow(
                    title = stringResource(R.string.home_floating_ball),
                    checked = state.floatingWindowVisible,
                    enabled = state.running,
                    onChange = { vm.toggleFloating() }
                )
            }

            if (state.running) {
                NowPlayingCard(
                    state = state,
                    onChangeSource = onOpenLibrary,
                    onTogglePause = vm::togglePause,
                    onSeek = vm::seekTo,
                    onPolicy = vm::setPolicy
                )
            }

            val backendState = if (state.audioPolicyBackend) {
                "AudioPolicy · " + policyStatus.label(LocalContext.current)
            } else {
                "LSPosed · " + stringResource(
                    when (state.hookActivity) {
                        HookActivity.ACTIVE -> R.string.hook_pill_active
                        HookActivity.STALE -> R.string.hook_pill_stale
                        HookActivity.NEVER_PINGED -> R.string.hook_pill_never
                    }
                )
            }
            GroupCard {
                SettingRow(
                    title = stringResource(R.string.scope_title),
                    subtitle = state.scopeLabel,
                    onClick = onOpenScope,
                    chevron = true
                )
                SettingRow(
                    title = stringResource(R.string.diag_title),
                    subtitle = backendState,
                    onClick = onOpenDiagnostic,
                    chevron = true
                )
            }

            if (state.running) {
                TextButton(onClick = vm::restoreRealMic, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.home_restore_mic), color = t.err)
                }
            }
        }
    }
}

@Composable
private fun NowPlayingCard(
    state: HomeUiState,
    onChangeSource: () -> Unit,
    onTogglePause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPolicy: (PlaybackPolicy) -> Unit
) {
    val t = glass
    val streamLabel = stringResource(
        when {
            state.paused -> R.string.home_paused
            state.isStreaming -> R.string.float_streaming_live
            else -> R.string.float_streaming_idle
        }
    )
    GlassCard(Modifier.fillMaxWidth(), radius = 28.dp, contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).background(t.primarySoft, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(state.sourceEmoji, fontSize = 22.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(state.sourceName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        streamLabel,
                        fontSize = 12.sp, color = t.ink3, maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                SoftButton(stringResource(R.string.float_change_source), onChangeSource)
            }

            if (state.hasFileSource) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeekBar(
                        progress = state.progress.coerceIn(0f, 1f),
                        onSeek = { f -> if (state.durationMs > 0) onSeek((f * state.durationMs).toLong()) }
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(formatMs(state.positionMs), fontSize = 12.sp, color = t.ink3, fontFamily = MonoFamily, modifier = Modifier.weight(1f))
                        Text(formatMs(state.durationMs), fontSize = 12.sp, color = t.ink3, fontFamily = MonoFamily)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.hasFileSource) {
                    Box(
                        Modifier
                            .liquidClickable(pressed = 0.9f, onClick = onTogglePause)
                            .size(52.dp)
                            .shadow(10.dp, CircleShape, ambientColor = t.primary, spotColor = t.primary)
                            .background(t.primary, CircleShape)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (state.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            stringResource(if (state.paused) R.string.float_play_resume else R.string.float_pause),
                            tint = Color.White, modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Segmented(
                    options = listOf(
                        PlaybackPolicy.LOOP to stringResource(R.string.library_policy_loop),
                        PlaybackPolicy.SILENCE to stringResource(R.string.library_policy_silence),
                        PlaybackPolicy.REAL_MIC to stringResource(R.string.policy_real_short)
                    ),
                    selected = if (state.playbackPolicy == PlaybackPolicy.UNRECOGNIZED) PlaybackPolicy.LOOP else state.playbackPolicy,
                    onSelect = onPolicy,
                    height = 38.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** 6dp 轨道 + 16dp 白色滑块；点按或横向拖动跳转。 */
@Composable
private fun SeekBar(progress: Float, onSeek: (Float) -> Unit) {
    val t = glass
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(progress) }
    val shown = if (dragging) dragValue else progress
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(20.dp)
            .pointerInput(Unit) {
                detectTapGestures { o -> onSeek((o.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragging = true; dragValue = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { dragging = false; onSeek(dragValue) },
                    onDragCancel = { dragging = false }
                ) { change, _ ->
                    change.consume()
                    dragValue = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val w = maxWidth
        Box(Modifier.fillMaxWidth().height(6.dp).background(t.fill, RoundedCornerShape(3.dp)))
        Box(Modifier.width(w * shown).height(6.dp).background(t.primary, RoundedCornerShape(3.dp)))
        Box(
            Modifier
                .offset(x = (w * shown - 8.dp).coerceIn(0.dp, w - 16.dp))
                .size(16.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

private fun formatMs(ms: Long): String {
    val total = ms / 1000
    return "%02d:%02d".format(total / 60, total % 60)
}
