package ru.nto.guestmanagement.mobile.ui.details

import androidx.annotation.StringRes
import ru.nto.guestmanagement.mobile.data.RequestDetails

data class RequestDetailsState(
    val details: RequestDetails? = null,
    val loading: Boolean = false,
    val initialError: Boolean = false,
    val offline: Boolean = false,
    val showCancelDialog: Boolean = false,
    val cancelling: Boolean = false,
    @StringRes val cancelError: Int? = null,
)