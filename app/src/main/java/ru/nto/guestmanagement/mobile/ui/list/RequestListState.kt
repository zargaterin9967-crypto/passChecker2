package ru.nto.guestmanagement.mobile.ui.list
import androidx.annotation.StringRes
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.ui.TestIds

enum class ListFilter(
    val status: RequestStatus?,
    @StringRes val label: Int,
    val tag: String,
) {
    ALL(null, R.string.filter_all, TestIds.REQUESTS_FILTER_ALL),
    PENDING(RequestStatus.PENDING, R.string.filter_pending, TestIds.REQUESTS_FILTER_PENDING),
    APPROVED(RequestStatus.APPROVED, R.string.filter_approved, TestIds.REQUESTS_FILTER_APPROVED),
    REJECTED(RequestStatus.REJECTED, R.string.filter_rejected, TestIds.REQUESTS_FILTER_REJECTED),
    CANCELLED(RequestStatus.CANCELLED, R.string.filter_cancelled, TestIds.REQUESTS_FILTER_CANCELLED),
}

data class RequestListState(
    val items: List<RequestSummary> = emptyList(),
    val filter: ListFilter = ListFilter.ALL,
    val loading: Boolean = true,
    val loadedOnce: Boolean = false,
    val initialError: Boolean = false,
    val offline: Boolean = false,
)