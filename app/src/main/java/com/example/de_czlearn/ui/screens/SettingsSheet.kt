package com.example.de_czlearn.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.de_czlearn.model.AppSettings
import com.example.de_czlearn.model.ThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetProgress: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Nastavení", style = MaterialTheme.typography.headlineMedium)

            Text("Vzhled aplikace", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(mode.labelCz) }
                    )
                }
            }

            HorizontalDivider()

            SettingToggleRow(
                title = "Vyžadovat členy (der/die/das) při psaní",
                subtitle = "Můžeš vybrat tlačítkem i napsat ručně. Vypni, pokud chceš psát jen samotná slova.",
                checked = settings.requireArticlesInTyping,
                onCheckedChange = { v -> onUpdateSettings { it.copy(requireArticlesInTyping = v) } }
            )

            SettingToggleRow(
                title = "Přísná kontrola přehlásek (ä, ö, ü, ß)",
                subtitle = "Když je vypnuto, zapomněná přehláska se bere jako varování místo chyby.",
                checked = settings.strictDiacritics,
                onCheckedChange = { v -> onUpdateSettings { it.copy(strictDiacritics = v) } }
            )

            SettingToggleRow(
                title = "Zvuková odezva (správně / špatně)",
                subtitle = "Přehraje krátký zvuk při vyhodnocení odpovědi a dokončení lekce.",
                checked = settings.soundEffectsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(soundEffectsEnabled = v) } }
            )

            SettingToggleRow(
                title = "Automatická výslovnost",
                subtitle = "Automaticky přečte německé slovo při zobrazení karty nebo po odpovědi.",
                checked = settings.autoPlayTts,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoPlayTts = v) } }
            )

            HorizontalDivider()

            Text("Denní cíl (odpovědí za den)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 20, 30, 50).forEach { goal ->
                    FilterChip(
                        selected = settings.dailyGoal == goal,
                        onClick = { onUpdateSettings { it.copy(dailyGoal = goal) } },
                        label = { Text("$goal") }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { confirmReset = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Resetovat veškerý pokrok")
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Resetovat pokrok?") },
            text = { Text("Vymaže se historie procvičování slovíček, statistiky, gramatické výsledky i splněná cvičení a testy z učebnice.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetProgress()
                    confirmReset = false
                    onDismiss()
                }) {
                    Text("Vymazat", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Zrušit") }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
