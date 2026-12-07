package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm: RequestFormViewModel = containerViewModel {
        RequestFormViewModel(container, onCreated, onSessionExpired)
    }
    val state by vm.state.collectAsState()

    val fullNameError = fieldError(
        clientRes = state.clientErrors.fullName,
        serverMessage = state.serverErrors[FormFieldKeys.FULL_NAME],
    )
    val phoneError = fieldError(
        clientRes = state.clientErrors.phone,
        serverMessage = state.serverErrors[FormFieldKeys.PHONE],
    )
    val organizationError = fieldError(
        clientRes = state.clientErrors.organization,
        serverMessage = state.serverErrors[FormFieldKeys.ORGANIZATION],
    )
    val purposeError = fieldError(
        clientRes = state.clientErrors.purpose,
        serverMessage = state.serverErrors[FormFieldKeys.PURPOSE],
    )
    val dateError = fieldError(
        clientRes = state.clientErrors.date,
        serverMessage = null,
    )
    val timeFromError = fieldError(
        clientRes = state.clientErrors.validFrom,
        serverMessage = state.serverErrors[FormFieldKeys.VALID_FROM],
    )
    val timeToError = fieldError(
        clientRes = state.clientErrors.validTo,
        serverMessage = state.serverErrors[FormFieldKeys.VALID_TO],
    )
    val commonError = state.commonError

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.form_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.testTag(TestIds.FORM_BACK),
                    ) {
                        Text(stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .testTag(TestIds.FORM_LOADING),
                            strokeWidth = 2.dp,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            FormField(
                value = state.fullName,
                onValueChange = vm::onFullNameChange,
                label = stringResource(R.string.form_full_name),
                tag = TestIds.FORM_FULL_NAME,
                error = fullNameError,
                errorTag = TestIds.FORM_ERROR_FULL_NAME,
                enabled = !state.loading,
            )

            FormField(
                value = state.phone,
                onValueChange = vm::onPhoneChange,
                label = stringResource(R.string.form_phone),
                tag = TestIds.FORM_PHONE,
                error = phoneError,
                errorTag = TestIds.FORM_ERROR_PHONE,
                enabled = !state.loading,
            )

            FormField(
                value = state.organization,
                onValueChange = vm::onOrganizationChange,
                label = stringResource(R.string.form_organization),
                tag = TestIds.FORM_ORGANIZATION,
                error = organizationError,
                errorTag = TestIds.FORM_ERROR_ORGANIZATION,
                enabled = !state.loading,
            )

            FormField(
                value = state.purpose,
                onValueChange = vm::onPurposeChange,
                label = stringResource(R.string.form_purpose),
                tag = TestIds.FORM_PURPOSE,
                error = purposeError,
                errorTag = TestIds.FORM_ERROR_PURPOSE,
                enabled = !state.loading,
            )

            FormField(
                value = state.date,
                onValueChange = vm::onDateChange,
                label = stringResource(R.string.form_date),
                tag = TestIds.FORM_DATE,
                error = dateError,
                errorTag = TestIds.FORM_ERROR_DATE,
                enabled = !state.loading,
            )

            FormField(
                value = state.timeFrom,
                onValueChange = vm::onTimeFromChange,
                label = stringResource(R.string.form_time_from),
                tag = TestIds.FORM_TIME_FROM,
                error = timeFromError,
                errorTag = TestIds.FORM_ERROR_VALID_FROM,
                enabled = !state.loading,
            )

            FormField(
                value = state.timeTo,
                onValueChange = vm::onTimeToChange,
                label = stringResource(R.string.form_time_to),
                tag = TestIds.FORM_TIME_TO,
                error = timeToError,
                errorTag = TestIds.FORM_ERROR_VALID_TO,
                enabled = !state.loading,
            )

            if (commonError != null) {
                Text(
                    text = stringResource(commonError),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag(TestIds.FORM_ERROR_COMMON),
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { vm.submit() },
                enabled = !state.loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.FORM_SUBMIT),
            ) {
                Text(stringResource(R.string.form_submit))
            }
        }
    }
}

@Composable
private fun fieldError(
    clientRes: Int?,
    serverMessage: String?,
): String? = if (clientRes != null) {
    stringResource(clientRes)
} else {
    serverMessage
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    error: String?,
    errorTag: String,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    )

    ErrorText(text = error, tag = errorTag)

    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ErrorText(text: String?, tag: String) {
    if (text != null) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp)
                .testTag(tag),
        )
    }
}