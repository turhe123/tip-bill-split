package io.github.turhe123.tipbillsplit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.util.Currency
import java.util.Locale

private val QUICK_TIPS = listOf(10, 15, 18, 20)

private fun currencySymbol(): String = try {
    Currency.getInstance(Locale.getDefault()).getSymbol(Locale.getDefault())
} catch (e: IllegalArgumentException) {
    ""
}

@Composable
fun AppContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bill by rememberSaveable { mutableStateOf("") }
    var quickTip by rememberSaveable { mutableIntStateOf(SettingsStore.DEFAULT_TIP) }
    var customTip by rememberSaveable { mutableStateOf("") }
    var roundUp by rememberSaveable { mutableStateOf(false) }
    var people by rememberSaveable { mutableIntStateOf(1) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    val billFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!loaded) {
            val s = SettingsStore.load(context)
            quickTip = s.quickTip
            customTip = s.customTip
            roundUp = s.roundUp
            people = s.people
            loaded = true
        }
    }
    LaunchedEffect(quickTip, customTip, roundUp, people, loaded) {
        if (loaded) SettingsStore.save(context, Saved(quickTip, customTip, roundUp, people))
    }

    val tipText = customTip.ifEmpty { quickTip.toString() }
    val billValue = BillMath.parseBill(bill)
    val tipValue = BillMath.parseTip(tipText)
    val tipTooHigh = BillMath.isTipTooHigh(customTip)

    Column(
        modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.intro),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { bill = ""; people = 1 }) { Text("Reset") }
        }
        OutlinedTextField(
            value = bill,
            onValueChange = { bill = BillMath.filterBill(it) },
            label = { Text("Bill amount") },
            prefix = { Text(currencySymbol()) },
            supportingText = { Text("The total on the receipt, before tip.") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().focusRequester(billFocus),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QUICK_TIPS.forEach { pct ->
                val selected = customTip.isEmpty() && quickTip == pct
                val onClick = { quickTip = pct; customTip = "" }
                val buttonModifier = Modifier.weight(1f).heightIn(min = 48.dp)
                val padding = ButtonDefaults.ContentPadding
                if (selected) {
                    Button(onClick, buttonModifier, contentPadding = padding) { Text("$pct%", maxLines = 1) }
                } else {
                    OutlinedButton(onClick, buttonModifier, contentPadding = padding) { Text("$pct%", maxLines = 1) }
                }
            }
        }
        OutlinedTextField(
            value = customTip,
            onValueChange = { customTip = BillMath.filterTip(it) },
            label = { Text("Custom tip %") },
            supportingText = {
                Text(if (tipTooHigh) "Tip must be between 0 and 100" else "Optional. Replaces the buttons above.")
            },
            isError = tipTooHigh,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("People", style = MaterialTheme.typography.titleMedium)
                Text("Who shares the bill (1 to 50).", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(
                onClick = { people = BillMath.clampPeople(people - 1) },
                enabled = people > BillMath.MIN_PEOPLE,
            ) { Icon(Icons.Filled.Clear, contentDescription = "Remove one person", Modifier.size(20.dp)) }
            Text(
                people.toString(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { contentDescription = "People: $people" }.padding(horizontal = 8.dp),
            )
            IconButton(
                onClick = { people = BillMath.clampPeople(people + 1) },
                enabled = people < BillMath.MAX_PEOPLE,
            ) { Icon(Icons.Filled.Add, contentDescription = "Add one person") }
        }
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Round each share up", style = MaterialTheme.typography.titleMedium)
                Text("Each person pays a whole amount.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = roundUp, onCheckedChange = { roundUp = it })
        }
        if (billValue == null || tipValue == null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (billValue == null) "Enter a bill amount to see the split" else "Fix the tip to see the split",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (billValue == null) {
                        FilledTonalButton(onClick = { billFocus.requestFocus() }) { Text("Start with the bill") }
                    }
                }
            }
        } else {
            Results(BillMath.split(billValue, tipValue, people, roundUp))
        }
    }
}

@Composable
private fun Results(s: Split) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ResultLine("Tip", s.tip)
            ResultLine("Total", s.total)
            ResultLine("Each pays", s.each, big = true)
            ResultLine("Tip each", s.tipEach)
            s.rounding?.let { ResultLine("Rounding", it) }
            s.lastPays?.let { ResultLine("Last person pays", it) }
        }
    }
}

@Composable
private fun ResultLine(label: String, value: BigDecimal, big: Boolean = false) {
    val style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = style)
        Text(BillMath.format(value), style = style)
    }
}
