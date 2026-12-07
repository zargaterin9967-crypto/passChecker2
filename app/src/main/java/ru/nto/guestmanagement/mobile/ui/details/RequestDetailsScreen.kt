package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.formatDateTime
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailsScreen(
    container: AppContainer,
    requestId: Long,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm: RequestDetailsViewModel = containerViewModel {
        RequestDetailsViewModel(container, requestId, onSessionExpired)
    }
    val state by vm.state.collectAsState()

    ResumeEffect { vm.load() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.details_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.testTag(TestIds.DETAILS_BACK),
                    ) {
                        Text(stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = { vm.load() },
                        enabled = !state.cancelling,
                        modifier = Modifier.testTag(TestIds.DETAILS_REFRESH),
                    ) {
                        Text(stringResource(R.string.action_refresh))
                    }
                },
            )
        },
    ) { innerPadding ->
        val details = state.details

        when {
            details == null && state.initialError -> {
                InitialErrorContent(
                    onRetry = { vm.load() },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            details == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                DetailsContent(
                    details = details,
                    offline = state.offline,
                    cancelError = state.cancelError,
                    cancelling = state.cancelling,
                    onCancel = { vm.openCancelDialog() },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }

    if (state.showCancelDialog) {
        CancelDialog(
            onConfirm = { vm.cancelRequest() },
            onDismiss = { vm.dismissCancelDialog() },
        )
    }
}

@Composable
private fun DetailsContent(
    details: RequestDetails,
    offline: Boolean,
    cancelError: Int?,
    cancelling: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val organization = details.organization?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        if (offline) {
            Text(
                text = stringResource(R.string.offline),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(TestIds.DETAILS_OFFLINE),
            )
            Spacer(Modifier.height(8.dp))
        }

        DetailRow(
            label = stringResource(R.string.details_label_id),
            value = details.id.toString(),
            tag = TestIds.DETAILS_ID,
        )

        DetailRow(
            label = stringResource(R.string.details_label_name),
            value = details.fullName,
            tag = TestIds.DETAILS_NAME,
        )

        DetailRow(
            label = stringResource(R.string.details_label_phone),
            value = details.phone,
            tag = TestIds.DETAILS_PHONE,
        )

        if (organization != null) {
            DetailRow(
                label = stringResource(R.string.details_label_organization),
                value = organization,
                tag = TestIds.DETAILS_ORGANIZATION,
            )
        }

        DetailRow(
            label = stringResource(R.string.details_label_purpose),
            value = details.purpose,
            tag = TestIds.DETAILS_PURPOSE,
        )

        DetailRow(
            label = stringResource(R.string.details_label_from),
            value = formatDateTime(details.validFrom),
            tag = TestIds.DETAILS_VALID_FROM,
        )

        DetailRow(
            label = stringResource(R.string.details_label_to),
            value = formatDateTime(details.validTo),
            tag = TestIds.DETAILS_VALID_TO,
        )

        StatusRow(status = details.status)

        DetailRow(
            label = stringResource(R.string.details_label_created),
            value = formatDateTime(details.createdAt),
            tag = TestIds.DETAILS_CREATED_AT,
        )

        DetailRow(
            label = stringResource(R.string.details_label_updated),
            value = formatDateTime(details.updatedAt),
            tag = TestIds.DETAILS_UPDATED_AT,
        )

        if (details.status == RequestStatus.REJECTED) {
            DetailRow(
                label = stringResource(R.string.details_label_comment),
                value = details.comment.orEmpty(),
                tag = TestIds.DETAILS_COMMENT,
            )
        }

        if (cancelError != null) {
            Text(
                text = stringResource(cancelError),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag(TestIds.DETAILS_CANCEL_ERROR),
            )
            Spacer(Modifier.height(8.dp))
        }

        if (details.status == RequestStatus.PENDING) {
            Button(
                onClick = onCancel,
                enabled = !cancelling,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.DETAILS_CANCEL),
            ) {
                Text(stringResource(R.string.details_cancel))
            }
        }
    }
}

@Composable
private fun InitialErrorContent(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.details_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(TestIds.DETAILS_ERROR),
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier.testTag(TestIds.DETAILS_RETRY),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    tag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun StatusRow(status: RequestStatus) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.details_label_status),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StatusLabel(
            status = status,
            tag = TestIds.DETAILS_STATUS,
        )
    }
}

@Composable
private fun CancelDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.details_cancel_title)) },
        text = { Text(stringResource(R.string.details_cancel_text)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_CONFIRM),
            ) {
                Text(stringResource(R.string.details_cancel))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_DISMISS),
            ) {
                Text(stringResource(R.string.action_back))
            }
        },
    )
}