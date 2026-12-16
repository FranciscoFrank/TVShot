package com.tvshot.launcher.feature.media

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import com.tvshot.launcher.feature.player.MiniPlayerState
import com.tvshot.launcher.feature.player.fakeMiniPlayerState

@Immutable
data class MediaSource(
    val id: String,
    /** Скорочена мітка у значку, якщо [usb] = false (`SD`, `Вн`). */
    val mono: UiText,
    val usb: Boolean,
    /** Назва тому з системи (`Raw`) або власна («Внутрішня памʼять»). */
    val name: UiText,
    /** `32 ГБ · 18,7 ГБ вільно` або `не вставлено`. */
    val meta: UiText,
    /** Частка зайнятого місця для смужки; `null` = смужки немає. */
    val usedFraction: Float? = null,
    /** Мало вільного місця (внутрішня пам'ять, LN-9.6). */
    val lowSpace: Boolean = false,
    /** Знімний том (USB/SD): для нього доступне «Безпечне вилучення» (LN-8.3). */
    val removable: Boolean = false,
    /** «Усі фото» (LN-28.2): значок фото замість монограми. */
    val gallery: Boolean = false,
)

@Immutable
data class NetworkSource(val id: String, val name: UiText, val protocol: String)

/** Картка файлу чи папки. [meta] готовий (`1080p · HEVC · 1:12:40`); [progress] 0..1 для «Продовжити». */
@Immutable
data class MediaItem(
    val id: String,
    val name: String,
    val meta: UiText,
    val kind: MediaKind,
    /** Дата зміни (мс) для підпису файлу у фільтрі «Файли»; форматується в UI, щоб мова була актуальною. */
    val metaDateMs: Long = 0L,
    val progress: Float? = null,
    /** Формат, який Android 6 не відтворює (HEIC): показуємо, але не відкриваємо. */
    val unsupported: Boolean = false,
)

/** Що показувати в області вмісту. */
enum class MediaContent { Items, Loading, Empty, Error, NoSource, NeedsPermission }

@Immutable
data class MediaUiState(
    val sources: List<MediaSource>,
    val selectedSourceId: String,
    val network: List<NetworkSource>,
    /** Кнопка «Додати мережеву папку»: SMB ще немає (LN-9.1, перший етап), тож типово прихована. */
    val canAddNetwork: Boolean = false,
    val filter: MediaFilter,
    /** Хлібні крихти, готові до показу (див. [buildBreadcrumbs]). */
    val breadcrumbs: List<UiText>,
    /** `8 елементів · за датою ↓` (див. [itemsSummary]). */
    val summary: UiText,
    val items: List<MediaItem>,
    val emptyText: UiText = UiText.res(R.string.media_empty_default),
    val miniPlayer: MiniPlayerState? = null,
    val content: MediaContent = MediaContent.Items,
    val sort: SortOrder = SortOrder.DateDesc,
    /** Стан дозволу для пояснення, коли [content] = [MediaContent.NeedsPermission]. */
    val permission: StoragePermissionState = StoragePermissionState.Granted,
    /** Банер над сіткою: мало місця, формат не підтримується тощо. */
    val warning: UiText? = null,
    /** Картка, на яку повернути фокус (папка, з якої піднялися), або `null` = перша. */
    val focusItemId: String? = null,
    /** Збільшується при переході між папками: екран заново ставить фокус. */
    val focusTick: Int = 0,
    /** Рядок «Продовжити перегляд» над сіткою (LN-10.4); порожній = рядка немає. */
    val continueItems: List<MediaItem> = emptyList(),
    /** Галерея: групи за місяцем; картки ті самі, що в [items], але з заголовками (LN-28.2). */
    val gallerySections: List<GalleryUiSection> = emptyList(),
    /** Файлові операції (LN-28.4). */
    val fileOps: FileOpsUi = FileOpsUi(),
)

@Immutable
data class GalleryUiSection(val year: Int, val month: Int, val items: List<MediaItem>)

/** Дії екрана; лямбди стабільні, ідентифікатори замість об'єктів. */
@Immutable
class MediaActions(
    val onBack: () -> Unit = {},
    val onFilter: (MediaFilter) -> Unit = {},
    val onSort: () -> Unit = {},
    val onPermission: () -> Unit = {},
    val onSource: (String) -> Unit = {},
    val onNetworkSource: (String) -> Unit = {},
    val onAddNetwork: () -> Unit = {},
    val onItem: (String) -> Unit = {},
    /** Картка з рядка «Продовжити перегляд»: шлях відео (LN-10.4). */
    val onContinue: (String) -> Unit = {},
    /** Довге OK на картці: меню дій. */
    val onItemMenu: (String) -> Unit = {},
    /** «Безпечне вилучення»: відкрити системний екран сховища цією `Settings.ACTION_*`. */
    val onOpenSystemStorage: (action: String) -> Unit = {},
    /** Вибір у меню картки. */
    val onFileAction: (FileAction) -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    /** «Зберегти» / «Створити» у діалозі назви. */
    val onSubmitName: (String) -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onNewFolder: () -> Unit = {},
    val onPaste: () -> Unit = {},
    val onCancelClip: () -> Unit = {},
    val onCancelOperation: () -> Unit = {},
    val onMiniPlayPause: () -> Unit = {},
    val onMiniNext: () -> Unit = {},
) {
    companion object {
        val Noop = MediaActions()
    }
}

fun fakeMediaState(
    filter: MediaFilter = MediaFilter.Video,
    withMiniPlayer: Boolean = true,
): MediaUiState {
    val gib = 1024L * 1024 * 1024
    // Демо-дані для превʼю: назви файлів і підписи не потрапляють на справжній екран.
    fun item(id: String, name: String, meta: String, kind: MediaKind, progress: Float? = null) =
        MediaItem(id, name, UiText.Raw(meta), kind, progress = progress)
    val all = listOf(
        item("v1", "Відпустка 2025.mkv", "1080p · HEVC · 1:12:40", MediaKind.Video, progress = 0.47f),
        item("f1", "Фільми", "14 файлів", MediaKind.Folder),
        item("f2", "Серіали", "3 папки", MediaKind.Folder),
        item("v2", "Концерт.mp4", "1080p · H.264 · 58:03", MediaKind.Video),
        item("v3", "Таймлапс.mp4", "4K → 1080p · 03:20", MediaKind.Video),
        item("v4", "Інтервʼю.avi", "720p · MPEG-4 · 24:10", MediaKind.Video),
        item("f3", "Мультфільми", "22 файли", MediaKind.Folder),
        item("v5", "Запис екрана.ts", "1080p · H.264 · 12:47", MediaKind.Video),
        item("a1", "Трек 04.flac", "FLAC · 04:05", MediaKind.Audio),
        item("p1", "Карпати 12.jpg", "4032×3024", MediaKind.Photo),
    )
    val items = filterItems(all, filter)
    return MediaUiState(
        sources = listOf(
            MediaSource("usb", UiText.Raw("USB"), true, UiText.Raw("USB-накопичувач"), storageMeta(32 * gib, (18.7 * gib).toLong()), usedFraction(32 * gib, (18.7 * gib).toLong())),
            MediaSource("sd", UiText.Raw("SD"), false, UiText.Raw("SD-картка"), UiText.Raw("не вставлено")),
            MediaSource("int", UiText.Raw("Вн"), false, UiText.Raw("Внутрішня памʼять"), UiText.Raw("2,4 ГБ вільно")),
        ),
        selectedSourceId = "usb",
        network = listOf(
            NetworkSource("dlna1", UiText.Raw("Медіасервер ПК"), "DLNA"),
            NetworkSource("smb1", UiText.Raw("NAS · Фільми"), "SMB"),
        ),

        canAddNetwork = true,
        filter = filter,
        breadcrumbs = buildBreadcrumbs(UiText.Raw("USB"), emptyList(), filter),
        summary = itemsSummary(items.size, SortOrder.DateDesc),
        items = items,
        miniPlayer = if (withMiniPlayer) fakeMiniPlayerState() else null,
    )
}
