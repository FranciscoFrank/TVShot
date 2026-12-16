package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.settings.AudioLanguage
import com.tvshot.launcher.core.data.settings.MediaSettingsState
import com.tvshot.launcher.core.data.settings.MediaSortDefault
import com.tvshot.launcher.core.data.settings.NextVideoMode
import com.tvshot.launcher.core.data.settings.ResumeMode
import com.tvshot.launcher.core.data.settings.SeekStep
import com.tvshot.launcher.core.data.settings.SlideshowInterval
import com.tvshot.launcher.core.data.settings.SubtitleBackground
import com.tvshot.launcher.core.data.settings.SubtitleColor
import com.tvshot.launcher.core.data.settings.SubtitleDefault
import com.tvshot.launcher.core.data.settings.SubtitleLanguage
import com.tvshot.launcher.core.data.settings.SubtitleSize
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.SubtitleColors
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.feature.player.SubtitleStyle
import com.tvshot.launcher.feature.player.SubtitleText
import kotlinx.coroutines.launch

/** Вкладки розділу (макет MediaSettings*, LN-33.5). */
enum class MediaSettingsTab { Playback, Subtitles, Files }

@Immutable
data class MediaSettingsUiState(
    val header: SettingsHeaderState,
    val settings: MediaSettingsState,
)

/**
 * «Медіа і плеєр» (LN-33.6, LN-33.7): як відкриваються відео, музика й фото. Значення читає плеєр
 * під час відкриття файлу, тож зміна діє з наступного відео.
 */
@Composable
fun MediaSettingsScreen(
    state: MediaSettingsUiState,
    nav: SettingsNavActions,
    onChange: ((MediaSettingsState) -> MediaSettingsState) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: MediaSettingsTab = MediaSettingsTab.Playback,
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(initialTab.ordinal) }
    val tab = MediaSettingsTab.entries[tabIndex]
    val s = state.settings
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.MEDIA,
        nav = nav,
        modifier = modifier,
        aside = {
            when (tab) {
                MediaSettingsTab.Playback -> HintCard(
                    stringResource(R.string.settings_media_hint_playback_title),
                    listOf(stringResource(R.string.settings_media_hint_playback_body)),
                )
                MediaSettingsTab.Subtitles -> {
                    SubtitlePreview(s)
                    HintCard(
                        stringResource(R.string.settings_media_hint_subtitles_title),
                        listOf(stringResource(R.string.settings_media_hint_subtitles_body)),
                    )
                }
                MediaSettingsTab.Files -> HintCard(
                    stringResource(R.string.settings_media_hint_files_title),
                    listOf(stringResource(R.string.settings_media_hint_files_body)),
                )
            }
        },
    ) { first ->
        Box(Modifier.padding(bottom = TvShotTheme.spacing.xs)) {
            Segmented(
                options = listOf(
                    stringResource(R.string.settings_media_tab_playback),
                    stringResource(R.string.settings_media_tab_subtitles),
                    stringResource(R.string.settings_media_tab_files),
                ),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it },
                contentDescription = stringResource(R.string.settings_section_media_title),
            )
        }
        SectionList(Modifier.weight(1f)) {
            when (tab) {
                MediaSettingsTab.Playback -> playbackRows(s, onChange, first)
                MediaSettingsTab.Subtitles -> subtitleRows(s, onChange, first)
                MediaSettingsTab.Files -> fileRows(s, onChange, first)
            }
        }
    }
}

private typealias Change = ((MediaSettingsState) -> MediaSettingsState) -> Unit

private fun androidx.compose.foundation.lazy.LazyListScope.playbackRows(
    s: MediaSettingsState,
    onChange: Change,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    item(key = "resume") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_resume),
            options = listOf(
                stringResource(R.string.settings_media_resume_from_stop),
                stringResource(R.string.settings_media_resume_from_start),
            ),
            selectedIndex = s.resume.ordinal,
            onSelect = { i -> onChange { it.copy(resume = ResumeMode.entries[i]) } },
            focusRequester = first,
        )
    }
    item(key = "next") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_next),
            subtitle = stringResource(R.string.settings_media_next_hint),
            options = listOf(stringResource(R.string.settings_media_next_auto), stringResource(R.string.settings_media_next_stop)),
            selectedIndex = s.nextVideo.ordinal,
            onSelect = { i -> onChange { it.copy(nextVideo = NextVideoMode.entries[i]) } },
        )
    }
    item(key = "audio") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_audio),
            subtitle = stringResource(R.string.settings_media_audio_hint),
            options = listOf(stringResource(R.string.settings_media_audio_uk), stringResource(R.string.settings_media_audio_file)),
            selectedIndex = s.audioLanguage.ordinal,
            onSelect = { i -> onChange { it.copy(audioLanguage = AudioLanguage.entries[i]) } },
        )
    }
    item(key = "seek") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_seek),
            subtitle = stringResource(R.string.settings_media_seek_hint),
            options = SeekStep.entries.map { stringResource(R.string.settings_media_seconds, (it.ms / 1000).toInt()) },
            selectedIndex = s.seekStep.ordinal,
            onSelect = { i -> onChange { it.copy(seekStep = SeekStep.entries[i]) } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.subtitleRows(
    s: MediaSettingsState,
    onChange: Change,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    item(key = "subtitles") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_subtitles),
            options = listOf(stringResource(R.string.settings_media_subtitles_off), stringResource(R.string.settings_media_subtitles_on)),
            selectedIndex = s.subtitles.ordinal,
            onSelect = { i -> onChange { it.copy(subtitles = SubtitleDefault.entries[i]) } },
            focusRequester = first,
        )
    }
    item(key = "language") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_subtitle_language),
            subtitle = stringResource(R.string.settings_media_subtitle_language_hint),
            options = listOf(stringResource(R.string.settings_media_language_uk), stringResource(R.string.settings_media_language_en)),
            selectedIndex = s.subtitleLanguage.ordinal,
            onSelect = { i -> onChange { it.copy(subtitleLanguage = SubtitleLanguage.entries[i]) } },
        )
    }
    item(key = "size") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_subtitle_size),
            subtitle = stringResource(R.string.settings_media_subtitle_size_hint),
            options = listOf(
                stringResource(R.string.settings_media_size_small),
                stringResource(R.string.settings_media_size_medium),
                stringResource(R.string.settings_media_size_large),
            ),
            selectedIndex = s.subtitleSize.ordinal,
            onSelect = { i -> onChange { it.copy(subtitleSize = SubtitleSize.entries[i]) } },
        )
    }
    item(key = "background") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_subtitle_background),
            options = listOf(
                stringResource(R.string.settings_media_background_plate),
                stringResource(R.string.settings_media_background_translucent),
                stringResource(R.string.settings_media_background_outline),
            ),
            selectedIndex = s.subtitleBackground.ordinal,
            onSelect = { i -> onChange { it.copy(subtitleBackground = SubtitleBackground.entries[i]) } },
        )
    }
    item(key = "color") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_subtitle_color),
            subtitle = stringResource(R.string.settings_media_subtitle_color_hint),
            options = listOf(stringResource(R.string.settings_media_color_light), stringResource(R.string.settings_media_color_warm)),
            selectedIndex = s.subtitleColor.ordinal,
            onSelect = { i -> onChange { it.copy(subtitleColor = SubtitleColor.entries[i]) } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.fileRows(
    s: MediaSettingsState,
    onChange: Change,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    item(key = "sort") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_sort),
            options = listOf(
                stringResource(R.string.settings_media_sort_name),
                stringResource(R.string.settings_media_sort_newest),
                stringResource(R.string.settings_media_sort_last),
            ),
            selectedIndex = s.sortDefault.ordinal,
            onSelect = { i -> onChange { it.copy(sortDefault = MediaSortDefault.entries[i]) } },
            focusRequester = first,
        )
    }
    item(key = "slideshow") {
        SegmentedSettingRow(
            title = stringResource(R.string.settings_media_slideshow),
            subtitle = stringResource(R.string.settings_media_slideshow_hint),
            options = SlideshowInterval.entries.map { stringResource(R.string.settings_media_seconds, it.seconds) },
            selectedIndex = s.slideshow.ordinal,
            onSelect = { i -> onChange { it.copy(slideshow = SlideshowInterval.entries[i]) } },
        )
    }
}

/** Фрагмент кадру з рядком субтитрів у справжньому розмірі (макет 38a). */
@Composable
private fun SubtitlePreview(s: MediaSettingsState) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(Radii.card)
    androidx.compose.foundation.layout.Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(TvShotTheme.spacing.xl),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel(stringResource(R.string.settings_media_preview_label), color = c.textMuted)
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(SubtitleColors.previewFrame, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            SubtitleText(
                stringResource(R.string.settings_media_preview_sample),
                SubtitleStyle(s.subtitleSize, s.subtitleBackground, s.subtitleColor),
                Modifier.padding(bottom = 24.dp),
            )
        }
    }
}
/** Розділ на справжніх налаштуваннях. */
@Composable
internal fun MediaSettingsEntry(graph: AppGraph, nav: SettingsNavActions, clockText: String) {
    val settings by graph.mediaSettings.settings.collectAsStateWithLifecycle(initialValue = MediaSettingsState())
    val scope = rememberCoroutineScope()
    val onChange = remember(graph, scope) {
        { transform: (MediaSettingsState) -> MediaSettingsState -> scope.launch { graph.mediaSettings.update(transform) }; Unit }
    }
    MediaSettingsScreen(MediaSettingsUiState(SettingsHeaderState(clockText), settings), nav, onChange)
}

@Preview(name = "MediaSettings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun MediaSettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) {
        MediaSettingsScreen(MediaSettingsUiState(SettingsHeaderState("09:52"), MediaSettingsState()), demoNav(), {})
    }
}

@Preview(name = "MediaSettings subtitles dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun MediaSettingsSubtitlesDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) {
        MediaSettingsScreen(
            MediaSettingsUiState(SettingsHeaderState("09:52"), MediaSettingsState()),
            demoNav(), {}, initialTab = MediaSettingsTab.Subtitles,
        )
    }
}
