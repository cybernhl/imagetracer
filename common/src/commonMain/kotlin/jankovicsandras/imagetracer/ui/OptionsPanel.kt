package jankovicsandras.imagetracer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets

@Composable
fun OptionsPanel(options: TracingOptions, onUpdate: (TracingOptions) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tracing Options", style = MaterialTheme.typography.titleLarge)

        OptionSlider("ltres", options.ltres, 0f, 10f) { onUpdate(options.copy(ltres = it)) }
        OptionSlider("qtres", options.qtres, 0f, 10f) { onUpdate(options.copy(qtres = it)) }
        OptionSlider("numberofcolors", options.numberofcolors.toFloat(), 2f, 64f) { onUpdate(options.copy(numberofcolors = it.toInt())) }
        OptionSlider("blurradius", options.blurradius, 0f, 10f) { onUpdate(options.copy(blurradius = it)) }

        Text("Presets", style = MaterialTheme.typography.titleMedium)
        Row {
            TextButton(onClick = { onUpdate(TracingPresets.smallIcon()) }) { Text("Small icon") }
            TextButton(onClick = { onUpdate(TracingPresets.curvy()) }) { Text("Curvy") }
            TextButton(onClick = { onUpdate(TracingPresets.detailed()) }) { Text("Detailed") }
            TextButton(onClick = { onUpdate(TracingPresets.sharp()) }) { Text("Sharp") }
        }

        Text("Quantization", style = MaterialTheme.typography.titleMedium)
        QuantizationAlgorithm.entries.forEach { algorithm ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = options.quantization == algorithm,
                    onClick = { onUpdate(options.copy(quantization = algorithm)) }
                )
            ) {
                RadioButton(
                    selected = options.quantization == algorithm,
                    onClick = { onUpdate(options.copy(quantization = algorithm)) }
                )
                Text(algorithm.displayName)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = options.refineWithKMeans,
                onCheckedChange = { onUpdate(options.copy(refineWithKMeans = it)) }
            )
            Text("Refine with CIELAB K-Means")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = options.dithering,
                onCheckedChange = { onUpdate(options.copy(dithering = it)) }
            )
            Text("Dithering (Floyd-Steinberg)")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = options.useCubic, onCheckedChange = { onUpdate(options.copy(useCubic = it)) })
            Text("Use Cubic Bezier")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = options.gapFilling, onCheckedChange = { onUpdate(options.copy(gapFilling = it)) })
            Text("Gap Filling")
        }
    }
}
