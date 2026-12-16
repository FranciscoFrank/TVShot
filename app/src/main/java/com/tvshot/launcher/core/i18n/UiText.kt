package com.tvshot.launcher.core.i18n

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources

/**
 * Text for the UI that is resolved against the system language only when it is shown (LN-37.2).
 *
 * ViewModels, UI-state models and pure logic return a [UiText] instead of a ready string, so they
 * need no `Context` and stay testable on the JVM: tests compare [Res.id] / [Plural.id] and the
 * arguments. Composables call [asString]; services and notifications call [asString] with
 * `context.resources`.
 *
 * Arguments may themselves be [UiText]; they are resolved first. Other arguments are passed to
 * `String.format` as they are, so the string resource decides their order (`%1$s`, `%2$d`).
 */
@Immutable
sealed interface UiText {
    /** A string that must not be translated: file, station or app names, user input. */
    data class Raw(val value: String) : UiText

    /** A `<string>` resource. */
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    /**
     * A `<plurals>` resource: [count] picks the form (Ukrainian has one / few / many / other) and,
     * unless [args] says otherwise, is also the only format argument.
     */
    data class Plural(@PluralsRes val id: Int, val count: Int, val args: List<Any> = listOf(count)) : UiText

    companion object {
        /** Empty text, for optional subtitles and the like. */
        val Empty: UiText = Raw("")

        fun res(@StringRes id: Int, vararg args: Any): UiText = Res(id, args.toList())

        fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): UiText =
            Plural(id, count, if (args.isEmpty()) listOf(count) else args.toList())
    }
}

/** Resolves the text with [resources], for code outside composition (services, notifications). */
fun UiText.asString(resources: Resources): String = when (this) {
    is UiText.Raw -> value
    is UiText.Res -> if (args.isEmpty()) resources.getString(id) else resources.getString(id, *resolved(args, resources))
    is UiText.Plural -> resources.getQuantityString(id, count, *resolved(args, resources))
}

/**
 * Resolves the text in composition. [LocalResources] follows a change of the system language, so
 * the text updates even where the Activity is not recreated.
 */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = asString(LocalResources.current)

private fun resolved(args: List<Any>, resources: Resources): Array<Any> =
    Array(args.size) { i -> args[i].let { if (it is UiText) it.asString(resources) else it } }
