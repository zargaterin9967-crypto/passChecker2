package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val vm: RequestListViewModel = containerViewModel {
        RequestListViewModel(container, onLogout, onSessionExpired)
    }
    val state by vm.state.collectAsState()

    ResumeEffect { vm.load() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.list_title)) },
                actions = {
                    TextButton(
                        onClick = { vm.refresh() },
                        modifier = Modifier.testTag(TestIds.REQUESTS_REFRESH),
                    ) {
                        Text(stringResource(R.string.action_refresh))
                    }

                    TextButton(
                        onClick = { vm.logout() },
                        modifier = Modifier.testTag(TestIds.REQUESTS_LOGOUT),
                    ) {
                        Text(stringResource(R.string.action_logout))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Button(
                onClick = onAddRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag(TestIds.REQUESTS_ADD),
            ) {
                Text(stringResource(R.string.action_add))
            }

            Spacer(Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ListFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { vm.onFilterChange(filter) },
                        label = { Text(stringResource(filter.label)) },
                        modifier = Modifier.testTag(filter.tag),
                    )
                }
            }

            if (state.offline) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.offline),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(TestIds.REQUESTS_OFFLINE),
                )
            }

            if (state.initialError) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.list_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(TestIds.REQUESTS_ERROR),
                )
            }

            Spacer(Modifier.height(8.dp))

            when {
                state.loading && !state.loadedOnce && !state.initialError -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.loadedOnce &&
                        state.items.isEmpty() &&
                        !state.initialError &&
                        !state.offline -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.list_empty),
                            modifier = Modifier.testTag(TestIds.REQUESTS_EMPTY),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                    ) {
                        itemsIndexed(
                            items = state.items,
                            key = { _, request -> request.id },
                        ) { index, request ->
                            RequestCard(
                                index = index,
                                request = request,
                                onOpen = { onOpenDetails(request.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(
    index: Int,
    request: RequestSummary,
    onOpen: () -> Unit,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestIds.requestsPos(index))
            .semantics(mergeDescendants = false) {
                role = Role.Button
                onClick {
                    currentOnOpen()
                    true
                }
            }
            .pointerInput(request.id) {
                detectTapGestures {
                    currentOnOpen()
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Text(
                text = request.fullName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(TestIds.REQUEST_NAME),
            )

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDate(request.validFrom),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(TestIds.REQUEST_DATE),
                )

                Text(
                    text = formatInterval(request.validFrom, request.validTo),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(TestIds.REQUEST_TIME),
                )
            }

            Spacer(Modifier.height(4.dp))

            StatusLabel(
                status = request.status,
                tag = TestIds.REQUEST_STATUS,
            )
        }
    }
}