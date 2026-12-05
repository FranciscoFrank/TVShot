package com.tvshot.launcher.feature.weather

import com.tvshot.launcher.core.data.weather.GeoCity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Пошук міста з debounce: кожна нова літера скасовує попередній запит. [search] сам іде на IO. */
class CitySearchController(
    private val scope: CoroutineScope,
    private val search: suspend (String) -> List<GeoCity>,
) {
    private val _state = MutableStateFlow(CitySearchState())
    val state: StateFlow<CitySearchState> = _state.asStateFlow()
    private var job: Job? = null

    fun onQueryChange(query: String) {
        job?.cancel()
        _state.update { CitySearchLogic.reduce(it, CitySearchEvent.QueryChanged(query)) }
        if (!CitySearchLogic.isSearchable(query)) return
        job = scope.launch {
            delay(CitySearchLogic.DEBOUNCE_MILLIS)
            val event = try {
                CitySearchEvent.Loaded(query, search(query))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CitySearchEvent.Failed(query)
            }
            _state.update { CitySearchLogic.reduce(it, event) }
        }
    }
}
