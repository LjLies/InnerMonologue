// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Bench
import io.github.ljlies.innerspeech.ai.Processor
import java.util.Locale

/** The processor setting's line: what's chosen, and what the test found. */
@Composable
fun processorSummary(choice: String, result: Bench.Result?): String = when (choice) {
    Settings.PROCESSOR_CPU -> stringResource(R.string.processor_cpu)
    Settings.PROCESSOR_YNNPACK -> stringResource(R.string.processor_ynnpack)
    Settings.PROCESSOR_GPU -> stringResource(R.string.processor_gpu)
    else -> when {
        result == null || result.key != Bench.key(LocalContext.current) -> stringResource(R.string.processor_auto_untested, engine(Bench.processor(LocalContext.current)))
        result.best == Processor.GPU -> stringResource(R.string.processor_auto_gpu, ratio(result, LocalConfiguration.current.locales[0]))
        else -> stringResource(R.string.processor_auto_cpu, engine(result.best), problemText(result))
    }
}

/** The CPU's engine by its name, which isn't translated. */
private fun engine(on: Processor) = if (on == Processor.YNNPACK) "YNNPACK" else "XNNPACK"

private fun ratio(r: Bench.Result, locale: Locale): String {
    val cpu = r.bestCpu?.costMs ?: return "—"
    val gpu = r.gpu?.costMs?.coerceAtLeast(1) ?: return "—"
    return String.format(locale, "%.1f", cpu.toDouble() / gpu)
}

@Composable
private fun problemText(r: Bench.Result): String = when (r.gpuProblem) {
    Bench.Problem.FAILED -> stringResource(R.string.bench_gpu_failed)
    Bench.Problem.CRASHED -> stringResource(R.string.bench_gpu_crashed)
    Bench.Problem.HUNG -> stringResource(R.string.bench_gpu_hung)
    Bench.Problem.FROZE -> stringResource(R.string.bench_gpu_froze)
    Bench.Problem.NOT_WATCHED -> stringResource(R.string.bench_gpu_not_watched)
    null -> stringResource(R.string.bench_gpu_not_faster)
}

@Composable
private fun runText(run: Bench.Run?, error: String?): String {
    val locale = LocalConfiguration.current.locales[0]
    fun s(ms: Long) = String.format(locale, "%.1f", ms / 1000.0)
    return when {
        run != null -> stringResource(
            R.string.bench_run, s(run.afterBreakMs), s(run.loadMs), s(run.readMs), s(run.nextMs), String.format(locale, "%.0f", run.perSecond),
        )
        else -> error ?: "—"
    }
}

/** Automatic, the CPU with either engine, or GPU; the last test's figures; and the test itself. */
@Composable
fun ProcessorDialog(choice: String, onChoice: (String) -> Unit, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val runner = Bench.runner(context)
    val state by runner.state.collectAsState()
    val running = state is Bench.State.Running
    val result = (state as? Bench.State.Done)?.result ?: Bench.saved(context)?.takeIf { it.key == Bench.key(context) }

    // While the GPU works, time this screen's frames: long gaps mean the GPU starves the display
    LaunchedEffect(state) {
        if (state != Bench.State.Running(Processor.GPU)) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            runner.frame(now - last)
            last = now
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { runner.notWatched() }
    // The screen stays on while the test runs: one that turns off can't be watched for freezes
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    AlertDialog(
        onDismissRequest = { if (!running) onDismiss() },
        title = { Text(stringResource(R.string.settings_processor)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((value, label) in listOf(
                    Settings.PROCESSOR_AUTO to R.string.processor_auto,
                    Settings.PROCESSOR_CPU to R.string.processor_cpu,
                    Settings.PROCESSOR_YNNPACK to R.string.processor_ynnpack,
                    Settings.PROCESSOR_GPU to R.string.processor_gpu,
                )) {
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = choice == value, enabled = !running) { onChoice(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = choice == value, onClick = { onChoice(value) }, enabled = !running)
                        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.size(8.dp))
                if (running) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        val on = (state as Bench.State.Running).on
                        Text(if (on == Processor.GPU) stringResource(R.string.bench_running_gpu) else stringResource(R.string.bench_running_cpu, engine(on)))
                    }
                    Text(stringResource(R.string.bench_keep_open), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (result != null) {
                    for ((on, text) in listOf(Processor.CPU to runText(result.cpu, result.cpuError), Processor.YNNPACK to runText(result.ynnpack, result.ynnpackError))) {
                        Text(stringResource(R.string.bench_cpu_line, engine(on), text), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        stringResource(R.string.bench_gpu_line, if (result.gpuProblem != null && result.gpu == null) problemText(result) else runText(result.gpu, null)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (result.gpu != null && result.gpuProblem != null) Text(problemText(result), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Text(
                        if (result.best == Processor.GPU) stringResource(R.string.bench_verdict_gpu)
                        else stringResource(R.string.bench_verdict_cpu, engine(result.best)),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(stringResource(R.string.bench_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.size(4.dp))
                if (!running) FilledTonalButton(onClick = { runner.start() }, modifier = Modifier.padding(top = 4.dp)) {
                    Text(stringResource(if (result == null) R.string.bench_start else R.string.bench_again))
                }
            }
        },
        confirmButton = {
            if (running) TextButton(onClick = { runner.cancel() }) { Text(stringResource(R.string.cancel)) }
            else TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
        },
    )
}
