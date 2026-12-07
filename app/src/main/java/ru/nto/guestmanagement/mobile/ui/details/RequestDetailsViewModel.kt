package ru.nto.guestmanagement.mobile.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class RequestDetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long,
    private val onSessionExpired: () -> Unit,
) : ViewModel() {

    private val api = RequestsApi(container.httpClient)
    private val refreshGate = RefreshGate()

    private val _state = MutableStateFlow(RequestDetailsState())
    val state: StateFlow<RequestDetailsState> = _state.asStateFlow()

    fun load() {
        refreshGate.launch(viewModelScope) {
            _state.value = _state.value.copy(
                loading = true,
                initialError = false,
                offline = false,
            )

            val code = container.session.current()
            if (code == null) {
                _state.value = _state.value.copy(loading = false)
                onSessionExpired()
                return@launch
            }

            when (val result = api.get(code, requestId)) {
                is ApiResult.Success -> {
                    val current = _state.value
                    _state.value = current.copy(
                        details = result.value,
                        loading = false,
                        initialError = false,
                        offline = false,
                        showCancelDialog = current.showCancelDialog &&
                                result.value.status == RequestStatus.PENDING,
                    )
                }

                ApiResult.Unauthorized -> {
                    container.session.clear()
                    _state.value = _state.value.copy(loading = false)
                    onSessionExpired()
                }

                else -> {
                    val hasDetails = _state.value.details != null
                    _state.value = _state.value.copy(
                        loading = false,
                        initialError = !hasDetails,
                        offline = hasDetails,
                    )
                }
            }
        }
    }

    fun openCancelDialog() {
        val current = _state.value
        if (current.cancelling) return
        if (current.details?.status != RequestStatus.PENDING) return
        _state.value = current.copy(showCancelDialog = true)
    }

    fun dismissCancelDialog() {
        _state.value = _state.value.copy(showCancelDialog = false)
    }

    fun cancelRequest() {
        val current = _state.value
        val details = current.details ?: return
        if (details.status != RequestStatus.PENDING || current.cancelling) return

        refreshGate.cancel()

        _state.value = current.copy(
            showCancelDialog = false,
            cancelling = true,
            loading = false,
        )

        viewModelScope.launch {
            val code = container.session.current()
            if (code == null) {
                _state.value = _state.value.copy(cancelling = false)
                onSessionExpired()
                return@launch
            }

            when (val result = api.cancel(code, details.id)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        details = result.value,
                        cancelling = false,
                        loading = false,
                        initialError = false,
                        offline = false,
                        cancelError = null,
                    )
                }

                ApiResult.Unauthorized -> {
                    container.session.clear()
                    _state.value = _state.value.copy(
                        cancelling = false,
                        loading = false,
                    )
                    onSessionExpired()
                }

                is ApiResult.Conflict -> {
                    _state.value = _state.value.copy(
                        cancelling = false,
                        loading = false,
                        cancelError = R.string.details_cancel_conflict,
                    )
                    reloadAfterConflict()
                }

                ApiResult.Network -> {
                    _state.value = _state.value.copy(
                        cancelling = false,
                        loading = false,
                        cancelError = R.string.details_cancel_network,
                    )
                }

                else -> {
                    _state.value = _state.value.copy(
                        cancelling = false,
                        loading = false,
                        cancelError = R.string.details_cancel_other,
                    )
                }
            }
        }
    }

    private fun reloadAfterConflict() {
        refreshGate.cancel()
        load()
    }
}