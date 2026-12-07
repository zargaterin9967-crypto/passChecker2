package ru.nto.guestmanagement.mobile.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class RequestListViewModel(
    private val container: AppContainer,
    private val onLogout: () -> Unit,
    private val onSessionExpired: () -> Unit,
) : ViewModel() {

    private val api = RequestsApi(container.httpClient)
    private val refreshGate = RefreshGate()

    private val _state = MutableStateFlow(RequestListState())
    val state: StateFlow<RequestListState> = _state.asStateFlow()

    fun onFilterChange(filter: ListFilter) {
        if (_state.value.filter == filter) return

        refreshGate.cancel()
        _state.value = _state.value.copy(filter = filter)
        load()
    }

    fun refresh() {
        load()
    }

    fun load() {
        refreshGate.launch(viewModelScope) {
            _state.value = _state.value.copy(
                loading = true,
                initialError = false,
                offline = false,
            )

            val filter = _state.value.filter

            val code = container.session.current()
            if (code == null) {
                _state.value = _state.value.copy(loading = false)
                onSessionExpired()
            } else {
                when (val result = api.list(code, filter.status)) {
                    is ApiResult.Success -> {
                        _state.value = _state.value.copy(
                            items = result.value,
                            loading = false,
                            loadedOnce = true,
                            initialError = false,
                            offline = false,
                        )
                    }

                    ApiResult.Unauthorized -> {
                        container.session.clear()
                        _state.value = _state.value.copy(loading = false)
                        onSessionExpired()
                    }

                    else -> {
                        val hasData = _state.value.loadedOnce
                        _state.value = _state.value.copy(
                            loading = false,
                            initialError = !hasData,
                            offline = hasData,
                        )
                    }
                }
            }
        }
    }
    fun logout() {
        refreshGate.cancel()
        viewModelScope.launch {
            container.session.clear()
            onLogout()
        }
    }
}