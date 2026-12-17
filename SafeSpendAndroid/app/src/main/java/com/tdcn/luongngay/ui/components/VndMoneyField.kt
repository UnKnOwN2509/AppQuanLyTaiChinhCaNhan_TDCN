package com.tdcn.luongngay.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.tdcn.luongngay.domain.BudgetCalculator

class VndThousandSeparatorTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val formatted = BudgetCalculator.formatDigitsWithDots(raw)
        val origLen = raw.length
        val transLen = formatted.length

        val origToTrans = IntArray(origLen + 1)
        val transToOrig = IntArray(transLen + 1)

        var digitsSeen = 0
        origToTrans[0] = 0
        for (j in formatted.indices) {
            transToOrig[j] = digitsSeen.coerceIn(0, origLen)
            if (formatted[j].isDigit()) {
                digitsSeen++
                if (digitsSeen <= origLen) {
                    origToTrans[digitsSeen] = j + 1
                }
            }
        }
        transToOrig[transLen] = digitsSeen.coerceIn(0, origLen)
        for (i in (digitsSeen + 1)..origLen) {
            origToTrans[i] = transLen
        }

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, origLen)].coerceIn(0, transLen)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, transLen)].coerceIn(0, origLen)
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@Composable
fun VndMoneyField(
    label: String,
    digitsValue: String,
    onDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = digitsValue,
        onValueChange = { input ->
            val filtered = input.filter { it.isDigit() }.take(12)
            onDigitsChange(filtered)
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        suffix = { Text("đ", style = MaterialTheme.typography.bodySmall) },
        supportingText = if (supportingText != null) {
            { Text(supportingText, style = MaterialTheme.typography.labelSmall) }
        } else null,
        visualTransformation = VndThousandSeparatorTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
