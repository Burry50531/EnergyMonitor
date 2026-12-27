
package com.example.energymonitor.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.energymonitor.data.EnergyMeasurement
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Composable
fun DataToolsScreen(
    measurements: List<EnergyMeasurement>,
    onImport: (List<EnergyMeasurement>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val jsonExportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(
                "application/json"
            )
        ) { uri ->
            if (uri != null) {
                exportJson(context, uri, measurements)
            }
        }

    val csvExportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(
                "text/csv"
            )
        ) { uri ->
            if (uri != null) {
                exportCsv(context, uri, measurements)
            }
        }

    val jsonImportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                importJson(context, uri, onImport)
            }
        }

    val csvImportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                importCsv(context, uri, onImport)
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Робота з CSV і JSON",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Експорт та імпорт історії вимірювань " +
                    "енергоспоживання."
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Поточні дані",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text("Кількість вимірювань: ${measurements.size}")

                val totalEnergy = measurements.sumOf {
                    it.energyKwh
                }

                Text(
                    "Загальне споживання: " +
                            "%.3f кВт·год".format(totalEnergy)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "ЕКСПОРТ",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                jsonExportLauncher.launch("energy_measurements.json")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Експортувати у JSON")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                csvExportLauncher.launch("energy_measurements.csv")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Експортувати у CSV")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "ІМПОРТ",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                jsonImportLauncher.launch(
                    "application/json"
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Імпортувати з JSON")
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                csvImportLauncher.launch(
                    "text/*"
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Імпортувати з CSV")
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Назад")
        }
    }
}

private fun exportJson(
    context: Context,
    uri: Uri,
    measurements: List<EnergyMeasurement>
) {
    try {
        val json = Gson().toJson(measurements)

        context.contentResolver.openOutputStream(uri)?.use {
            it.write(json.toByteArray(Charsets.UTF_8))
        }

        Toast.makeText(
            context,
            "JSON-файл успішно збережено",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Помилка експорту JSON: ${e.message}",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun exportCsv(
    context: Context,
    uri: Uri,
    measurements: List<EnergyMeasurement>
) {
    try {
        val csv = buildString {
            appendLine(
                "id,voltage,current,power,hours,energyKwh,timestamp"
            )

            measurements.forEach { item ->
                appendLine(
                    listOf(
                        item.id,
                        item.voltage,
                        item.current,
                        item.power,
                        item.hours,
                        item.energyKwh,
                        item.timestamp
                    ).joinToString(",")
                )
            }
        }

        context.contentResolver.openOutputStream(uri)?.use {
            it.write(csv.toByteArray(Charsets.UTF_8))
        }

        Toast.makeText(
            context,
            "CSV-файл успішно збережено",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Помилка експорту CSV: ${e.message}",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun importJson(
    context: Context,
    uri: Uri,
    onImport: (List<EnergyMeasurement>) -> Unit
) {
    try {
        val json = context.contentResolver
            .openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw IllegalStateException("Не вдалося прочитати файл")

        val type = object : TypeToken<List<EnergyMeasurement>>() {}.type

        val imported: List<EnergyMeasurement> =
            Gson().fromJson(json, type)
                ?: emptyList()

        if (imported.isEmpty()) {
            throw IllegalArgumentException(
                "Файл не містить вимірювань"
            )
        }

        onImport(imported)

        Toast.makeText(
            context,
            "Імпортовано записів: ${imported.size}",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Помилка імпорту JSON: ${e.message}",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun importCsv(
    context: Context,
    uri: Uri,
    onImport: (List<EnergyMeasurement>) -> Unit
) {
    try {
        val content = context.contentResolver
            .openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readLines() }
            ?: throw IllegalStateException("Не вдалося прочитати файл")

        val imported = content
            .drop(1)
            .filter { it.isNotBlank() }
            .map { line ->
                val columns = line.split(",")

                require(columns.size >= 7) {
                    "Некоректний рядок CSV"
                }

                EnergyMeasurement(
                    id = 0,
                    voltage = columns[1].toDouble(),
                    current = columns[2].toDouble(),
                    power = columns[3].toDouble(),
                    hours = columns[4].toDouble(),
                    energyKwh = columns[5].toDouble(),
                    timestamp = columns[6].toLong()
                )
            }

        if (imported.isEmpty()) {
            throw IllegalArgumentException(
                "Файл не містить вимірювань"
            )
        }

        onImport(imported)

        Toast.makeText(
            context,
            "Імпортовано записів: ${imported.size}",
            Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Помилка імпорту CSV: ${e.message}",
            Toast.LENGTH_LONG
        ).show()
    }
}
