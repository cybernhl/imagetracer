package com.cybernhl.imagetracer.idea

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import jankovicsandras.imagetracer.output.OutputFormat
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel

/** 轉換選項對話框：演算法、色數與優化開關。 */
class ConvertOptionsDialog(
    project: Project?,
    private val fileName: String
) : DialogWrapper(project) {

    private val algorithmBox = JComboBox(
        QuantizationAlgorithm.entries.map { it.displayName }.toTypedArray()
    ).apply {
        selectedIndex = QuantizationAlgorithm.entries.indexOf(
            QuantizationAlgorithm.MEDIAN_CUT
        )
    }
    private val colorsSpinner = JSpinner(SpinnerNumberModel(16, 2, 256, 1))
    private val refineCheck = JBCheckBox("Refine with CIELAB K-Means")
    private val ditherCheck = JBCheckBox("Dithering (Floyd-Steinberg, photos)")
    private val cubicCheck = JBCheckBox("Cubic Bezier fitting")
    private val gapCheck = JBCheckBox("Gap filling")
    private val smallIconCheck =
        JBCheckBox("Small icon preset (<=64px, smooth curves, no fat stroke)")
    private val svgCheck = JBCheckBox("SVG (.svg, intermediate/reference)", true)
    private val vectorDrawableCheck =
        JBCheckBox("Android VectorDrawable (.xml, aapt2-safe)")
    private val imageVectorCheck =
        JBCheckBox("Compose ImageVector (.kt)")
    private val keepSvgCheck =
        JBCheckBox("Keep intermediate SVG", true)
    private val outDirField = JBTextField().apply {
        emptyText.text = "Output directory (empty = same as image)"
    }
    private val packageField =
        JBTextField("jankovicsandras.imagetracer.generated")

    init {
        title = "Convert Image: $fileName"
        init()
    }

    override fun createCenterPanel(): JComponent =
        FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("Quantization:"), algorithmBox)
            .addLabeledComponent(JBLabel("Number of colors:"), colorsSpinner)
            .addComponent(refineCheck)
            .addComponent(ditherCheck)
            .addComponent(cubicCheck)
            .addComponent(gapCheck)
            .addComponent(smallIconCheck)
            .addComponent(JBLabel("Output formats:"))
            .addComponent(svgCheck)
            .addComponent(vectorDrawableCheck)
            .addComponent(imageVectorCheck)
            .addComponent(keepSvgCheck)
            .addLabeledComponent(JBLabel("Output directory:"), outDirField)
            .addLabeledComponent(JBLabel("Kotlin package:"), packageField)
            .panel

    fun formats(): Set<OutputFormat> = buildSet {
        if (svgCheck.isSelected) add(OutputFormat.SVG)
        if (vectorDrawableCheck.isSelected) add(OutputFormat.VECTOR_DRAWABLE)
        if (imageVectorCheck.isSelected) add(OutputFormat.IMAGE_VECTOR)
    }

    fun keepSvg(): Boolean = keepSvgCheck.isSelected

    fun outDir(): String = outDirField.text.trim()

    fun packageName(): String = packageField.text.trim()

    override fun doValidate(): ValidationInfo? =
        if (formats().isEmpty() && !keepSvg()) {
            ValidationInfo("Select at least one output format", svgCheck)
        } else {
            null
        }

    fun tracingOptions(): TracingOptions {
        if (smallIconCheck.isSelected) {
            return TracingPresets.smallIcon().copy(
                quantization = QuantizationAlgorithm.entries[algorithmBox.selectedIndex],
                numberofcolors = colorsSpinner.value as Int
            )
        }
        return TracingOptions(
        quantization = QuantizationAlgorithm.entries[algorithmBox.selectedIndex],
        numberofcolors = colorsSpinner.value as Int,
        refineWithKMeans = refineCheck.isSelected,
        dithering = ditherCheck.isSelected,
        useCubic = cubicCheck.isSelected,
            gapFilling = gapCheck.isSelected
        )
    }
}
