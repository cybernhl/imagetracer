package jankovicsandras.imagetracer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import jankovicsandras.imagetracer.models.TracingOptions

@Composable
fun OptionsPanel(options: TracingOptions, onUpdate: (TracingOptions) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tracing Options", style = MaterialTheme.typography.titleLarge)

        OptionSlider("ltres", options.ltres, 0f, 10f) { onUpdate(options.copy(ltres = it)) }
        OptionSlider("qtres", options.qtres, 0f, 10f) { onUpdate(options.copy(qtres = it)) }
        OptionSlider("numberofcolors", options.numberofcolors.toFloat(), 2f, 64f) { onUpdate(options.copy(numberofcolors = it.toInt())) }
        OptionSlider("blurradius", options.blurradius, 0f, 10f) { onUpdate(options.copy(blurradius = it)) }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = options.useOctree, onCheckedChange = { onUpdate(options.copy(useOctree = it)) })
            Text("Use Octree")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = options.useCIELAB, onCheckedChange = { onUpdate(options.copy(useCIELAB = it)) })
            Text("Use CIELAB")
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