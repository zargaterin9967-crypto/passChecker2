package ru.nto.guestmanagement.mobile.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer

class LoginViewModel(
    private val container: AppContainer,
    private val onLoggedIn: () -> Unit,
) : ViewModel() {

    private val api = RequestsApi(container.httpClient)

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val savedCode = container.session.current()

            if (savedCode != null) {
                onLoggedIn()
            } else {
                _state.value = _state.value.copy(checkingSession = false)
            }
        }
    }

    fun onCodeChange(value: String) {
        _state.value = _state.value.copy(
            code = value,
            errorRes = null,
        )
    }

    fun login() {
        val current = _state.value
        if (current.loading || !isValidLoginCode(current.code)) return

        _state.value = current.copy(
            loading = true,
            errorRes = null,
        )

        viewModelScope.launch {
            when (api.auth(current.code)) {
                is ApiResult.Success -> {
                    container.session.save(current.code)
                    _state.value = _state.value.copy(loading = false)
                    onLoggedIn()
                }

                ApiResult.Unauthorized -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        errorRes = R.string.login_error_unknown_code,
                    )
                }

                ApiResult.Network -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        errorRes = R.string.login_error_network,
                    )
                }

                else -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        errorRes = R.string.login_error_other,
                    )
                }
            }
        }
    }
}

internal fun isValidLoginCode(code: String): Boolean {
    if (code.length != 4) return false
    return code.all { char ->
        char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9'
    }
}