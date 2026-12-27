package com.vm.utilities.feature.pranayama
import com.vm.utilities.core.design.VmFilledButton

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PranayamaHubScreen(
    viewModel: PranayamaViewModel,
    onStartPattern: (Long) -> Unit,
    onEditPattern: (Long) -> Unit,
    onAddPattern: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val patterns by viewModel.patterns.collectAsState()
    val roundsLabel = stringResource(R.string.prana_rounds_short)
    val startLabel = stringResource(R.string.prana_start)
    val resetDone = stringResource(R.string.prana_defaults_restored)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.prana_title)) },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            Icons.Outlined.History,
                            contentDescription = stringResource(R.string.prana_history_title)
                        )
                    }
                    IconButton(onClick = {
                        viewModel.resetDefaults()
                        Toast.makeText(context, resetDone, Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.prana_reset_defaults)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (patterns.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onAddPattern,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.prana_add))
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.prana_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (patterns.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = stringResource(R.string.prana_empty),
                        actionLabel = stringResource(R.string.prana_add),
                        onAction = onAddPattern
                    )
                }
            } else {
                val quick = patterns.first()
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.prana_quick_start),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = quick.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                val cycleSec = quick.inhaleSec + quick.holdInSec + quick.exhaleSec + quick.holdOutSec
                                val totalMin = ((cycleSec * quick.rounds) + 59) / 60
                                Text(
                                    text = "${quick.inhaleSec}·${quick.holdInSec}·${quick.exhaleSec}·${quick.holdOutSec} · ${quick.rounds} $roundsLabel · ~$totalMin min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            VmFilledButton(onClick = { onStartPattern(quick.id) }) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                Text(startLabel)
                            }
                        }
                    }
                }

                item { SectionHeader(title = stringResource(R.string.prana_templates)) }
                item {
                    GroupedCard {
                        patterns.forEachIndexed { idx, p ->
                            val cycleSec = p.inhaleSec + p.holdInSec + p.exhaleSec + p.holdOutSec
                            val totalMin = ((cycleSec * p.rounds) + 59) / 60
                            val subtitle = "${p.inhaleSec}s · ${p.holdInSec}s · ${p.exhaleSec}s · ${p.holdOutSec}s  |  ${p.rounds} $roundsLabel (~$totalMin min)"
                            GroupedRow(
                                icon = Icons.Outlined.SelfImprovement,
                                title = p.name,
                                subtitle = subtitle,
                                isAccent = true,
                                showDividerAfter = idx < patterns.lastIndex,
                                onClick = { onStartPattern(p.id) },
                                trailing = {
                                    IconButton(onClick = { onEditPattern(p.id) }) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.prana_edit),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
