package com.tvshot.launcher.feature.onboarding

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.ThemeMode

/** Кроки майстра першого запуску (LN-20.1). */
enum class OnboardingStep {
    Theme,
    City,
    Home;

    /** Номер для людини: 1..[COUNT]. */
    val number: Int get() = ordinal + 1

    /** Наступний крок або `null` на останньому. */
    fun next(): OnboardingStep? = values().getOrNull(ordinal + 1)

    /** Попередній крок або `null` на першому. */
    fun previous(): OnboardingStep? = values().getOrNull(ordinal - 1)

    companion object {
        val COUNT: Int = values().size
    }
}

@Immutable
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Theme,
    /** Обрана тема й акцент: майстер одразу показується в них (живий перегляд). */
    val theme: ThemeMode = ThemeMode.Light,
    val accent: Accent = Accent.Olive,
    /** Міста-підказки кроку 2. */
    val cities: List<String> = emptyList(),
    val selectedCity: String? = null,
)

@Immutable
class OnboardingActions(
    val onSelectTheme: (ThemeMode) -> Unit,
    val onSelectAccent: (Accent) -> Unit,
    val onSelectCity: (String) -> Unit,
    /** «Інше місто…»: хост відкриває пошук. */
    val onOtherCity: () -> Unit,
    /** «Далі» / «Пропустити» на кроці 2. */
    val onNext: () -> Unit,
    /** Крок назад (кнопка «Назад» і системна Back). */
    val onBack: () -> Unit,
    /** Відкрити системний вибір головного екрана (крок 3). */
    val onOpenHomePicker: () -> Unit,
    val onFinish: () -> Unit,
) {
    companion object {
        val Noop = OnboardingActions({}, {}, {}, {}, {}, {}, {}, {})
    }
}

private val FakeCities = listOf("Київ", "Львів", "Одеса", "Харків", "Дніпро", "Запоріжжя", "Івано-Франківськ", "Чернівці")

fun fakeOnboardingState(step: OnboardingStep = OnboardingStep.Theme) = OnboardingUiState(
    step = step,
    cities = FakeCities,
    selectedCity = "Київ",
)
