package ru.nto.guestmanagement.mobile.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.data.toApi
import ru.nto.guestmanagement.mobile.di.AppContainer

class RequestFormViewModel(
    private val container: AppContainer,
    private val onCreated: () -> Unit,
    private val onSessionExpired: () -> Unit,
) : ViewModel() {

    private val api = RequestsApi(container.httpClient)

    private val _state = MutableStateFlow(RequestFormState())
    val state: StateFlow<RequestFormState> = _state.asStateFlow()

    fun onFullNameChange(value: String) =
        update(FormFieldKeys.FULL_NAME) { it.copy(fullName = value) }

    fun onPhoneChange(value: String) =
        update(FormFieldKeys.PHONE) { it.copy(phone = value) }

    fun onOrganizationChange(value: String) =
        update(FormFieldKeys.ORGANIZATION) { it.copy(organization = value) }

    fun onPurposeChange(value: String) =
        update(FormFieldKeys.PURPOSE) { it.copy(purpose = value) }

    fun onDateChange(value: String) =
        update(null) { it.copy(date = value) }

    fun onTimeFromChange(value: String) =
        update(FormFieldKeys.VALID_FROM) { it.copy(timeFrom = value) }

    fun onTimeToChange(value: String) =
        update(FormFieldKeys.VALID_TO) { it.copy(timeTo = value) }

    fun submit() {
        val current = _state.value
        if (current.loading) return

        val validation = validateRequestForm(
            fullName = current.fullName,
            phone = current.phone,
            organization = current.organization,
            purpose = current.purpose,
            date = current.date,
            timeFrom = current.timeFrom,
            timeTo = current.timeTo,
            now = container.timeProvider.now(),
        )

        if (validation.errors.hasErrors) {
            _state.value = current.copy(
                attempted = true,
                loading = false,
                clientErrors = validation.errors,
                serverErrors = emptyMap(),
                commonError = null,
            )
            return
        }

        val validFrom = validation.validFrom
        val validTo = validation.validTo

        if (validFrom == null || validTo == null) {
            _state.value = current.copy(
                attempted = true,
                loading = false,
                clientErrors = FormErrors(),
                serverErrors = emptyMap(),
                commonError = R.string.form_error_other,
            )
            return
        }

        _state.value = current.copy(
            attempted = true,
            loading = true,
            clientErrors = FormErrors(),
            serverErrors = emptyMap(),
            commonError = null,
        )

        viewModelScope.launch {
            val code = container.session.current()

            if (code == null) {
                _state.value = _state.value.copy(loading = false)
                onSessionExpired()
                return@launch
            }

            val body = CreateRequestBody(
                fullName = current.fullName.trim(),
                phone = current.phone.trim(),
                organization = current.organization.trim().ifEmpty { null },
                purpose = current.purpose.trim(),
                validFrom = validFrom.toApi(),
                validTo = validTo.toApi(),
            )

            when (val result = api.create(code, body)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false)
                    onCreated()
                }

                ApiResult.Unauthorized -> {
                    container.session.clear()
                    _state.value = _state.value.copy(loading = false)
                    onSessionExpired()
                }

                is ApiResult.FieldErrors -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        serverErrors = result.errors,
                        commonError = if (result.errors.isEmpty()) {
                            R.string.form_error_other
                        } else {
                            null
                        },
                    )
                }

                is ApiResult.Conflict -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        serverErrors = emptyMap(),
                        commonError = R.string.form_error_duplicate,
                    )
                }

                ApiResult.Network -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        commonError = R.string.form_error_network,
                    )
                }

                else -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        commonError = R.string.form_error_other,
                    )
                }
            }
        }
    }

    private fun update(
        serverKey: String?,
        transform: (RequestFormState) -> RequestFormState,
    ) {
        val current = _state.value

        val next = transform(current).copy(
            serverErrors = if (serverKey == null) {
                current.serverErrors
            } else {
                current.serverErrors - serverKey
            },
            commonError = null,
        )

        _state.value = if (next.attempted) {
            next.copy(
                clientErrors = validateRequestForm(
                    fullName = next.fullName,
                    phone = next.phone,
                    organization = next.organization,
                    purpose = next.purpose,
                    date = next.date,
                    timeFrom = next.timeFrom,
                    timeTo = next.timeTo,
                    now = container.timeProvider.now(),
                ).errors,
            )
        } else {
            next
        }
    }
}