
package com.example.energymonitor.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas as PdfCanvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.TrafficStats
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.energymonitor.data.EnergyMeasurement
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private data class DeviceStats(
    val cpuPercent: Float = 0f,
    val memoryPercent: Float = 0f,
    val batteryPercent: Int = 0,
    val networkKbps: Float = 0f
)

@Composable
fun ProjectToolsScreen(
    measurements: List<EnergyMeasurement>,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var objectName by remember {
        mutableStateOf("Підстанція Центральна")
    }

    var stats by remember {
        mutableStateOf(DeviceStats())
    }

    val energyHistory = remember {
        mutableStateListOf<Float>()
    }

    val attachments = remember {
        mutableStateListOf<String>().apply {
            addAll(loadAttachments(context))
        }
    }

    val attachmentPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {
                runCatching {
                    val name =
                        "${System.currentTimeMillis()}_" +
                                objectName.trim().replace(' ', '_')

                    val destination = File(
                        context.filesDir,
                        "energy_attachments"
                    ).apply {
                        mkdirs()
                    }

                    val file = File(destination, name)

                    context.contentResolver
                        .openInputStream(uri)
                        .use { input ->
                            requireNotNull(input) {
                                "Не вдалося відкрити файл"
                            }

                            file.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }

                    val record =
                        "${objectName.trim()}|${file.name}"

                    attachments.add(record)
                    saveAttachments(context, attachments)

                    Toast.makeText(
                        context,
                        "Файл додано до об'єкта",
                        Toast.LENGTH_LONG
                    ).show()

                }.onFailure {
                    Toast.makeText(
                        context,
                        "Помилка: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

    val pdfPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                "application/pdf"
            )
        ) { uri ->

            if (uri != null) {
                runCatching {
                    val pdf = createEnergyPdf(measurements)

                    context.contentResolver
                        .openOutputStream(uri)
                        .use { output ->
                            requireNotNull(output) {
                                "Не вдалося створити PDF"
                            }

                            pdf.writeTo(output)
                        }

                    pdf.close()

                    Toast.makeText(
                        context,
                        "PDF-звіт успішно створено",
                        Toast.LENGTH_LONG
                    ).show()

                }.onFailure {
                    Toast.makeText(
                        context,
                        "Помилка PDF: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

    LaunchedEffect(Unit) {
        var previousRx = TrafficStats.getTotalRxBytes()
        var previousTx = TrafficStats.getTotalTxBytes()
        var previousCpu = readCpuTimes()

        while (true) {
            val manager =
                context.getSystemService(
                    Context.ACTIVITY_SERVICE
                ) as ActivityManager

            val memory = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(memory)

            val usedMemory =
                memory.totalMem - memory.availMem

            val memoryPercent =
                if (memory.totalMem > 0) {
                    usedMemory.toFloat() / memory.totalMem
                } else {
                    0f
                }

            val batteryIntent = context.registerReceiver(
                null,
                android.content.IntentFilter(
                    Intent.ACTION_BATTERY_CHANGED
                )
            )

            val level = batteryIntent?.getIntExtra(
                BatteryManager.EXTRA_LEVEL,
                0
            ) ?: 0

            val scale = batteryIntent?.getIntExtra(
                BatteryManager.EXTRA_SCALE,
                100
            ) ?: 100

            val battery =
                if (scale > 0) level * 100 / scale else 0

            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()

            val network =
                if (
                    previousRx >= 0 &&
                    previousTx >= 0 &&
                    rx >= 0 &&
                    tx >= 0
                ) {
                    (
                            (
                                    rx - previousRx +
                                            tx - previousTx
                                    ).coerceAtLeast(0L) / 1024f
                            ) / 2f
                } else {
                    0f
                }

            val currentCpu = readCpuTimes()
            val cpu = calculateCpuPercent(
                previousCpu,
                currentCpu
            )

            previousRx = rx
            previousTx = tx
            previousCpu = currentCpu

            stats = DeviceStats(
                cpu,
                memoryPercent.coerceIn(0f, 1f),
                battery,
                network
            )

            delay(2000)
        }
    }

    LaunchedEffect(measurements) {
        val total = measurements
            .sumOf { it.energyKwh }
            .toFloat()

        energyHistory.add(total)

        while (energyHistory.size > 12) {
            energyHistory.removeAt(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "Інструменти проєкту",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Анімація, файли енергетичних об'єктів, " +
                    "PDF та моніторинг ресурсів пристрою."
        )

        // Анімація та графік

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    "Динамічна візуалізація енергоспоживання",
                    style = MaterialTheme.typography.titleMedium
                )

                val totalEnergy = measurements
                    .sumOf { it.energyKwh }
                    .toFloat()

                val maxEnergy = max(
                    1f,
                    measurements.maxOfOrNull {
                        it.energyKwh
                    }?.toFloat() ?: 1f
                )

                val animatedProgress by animateFloatAsState(
                    targetValue = (
                            totalEnergy /
                                    maxEnergy /
                                    max(1, measurements.size)
                            ).coerceIn(0f, 1f),
                    label = "energy_progress"
                )

                Text(
                    "Загальне споживання: " +
                            "${"%.3f".format(totalEnergy)} кВт·год"
                )

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Історія сумарного споживання")

                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    if (energyHistory.isNotEmpty()) {
                        val maxValue = max(
                            1f,
                            energyHistory.maxOrNull() ?: 1f
                        )

                        val step =
                            size.width /
                                    max(1, energyHistory.size - 1)

                        val points =
                            energyHistory.mapIndexed { index, value ->

                                androidx.compose.ui.geometry.Offset(
                                    x = if (energyHistory.size == 1) {
                                        size.width / 2
                                    } else {
                                        index * step
                                    },
                                    y = size.height -
                                            (value / maxValue) *
                                            (size.height - 12.dp.toPx())
                                )
                            }

                        if (points.size > 1) {
                            for (i in 0 until points.lastIndex) {
                                drawLine(
                                    Color(0xFF536895),
                                    points[i],
                                    points[i + 1],
                                    strokeWidth = 5f
                                )
                            }
                        }

                        points.forEach {
                            drawCircle(
                                Color(0xFF263B67),
                                radius = 6f,
                                center = it
                            )
                        }
                    }

                    drawRect(
                        Color.LightGray,
                        style = Stroke(width = 1f)
                    )
                }
            }
        }

        // Фото и документы

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    "Фотографії та документи енергетичних об'єктів",
                    style = MaterialTheme.typography.titleMedium
                )

                OutlinedTextField(
                    value = objectName,
                    onValueChange = { objectName = it },
                    label = {
                        Text("Назва енергетичного об'єкта")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        attachmentPicker.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Додати фотографію")
                }

                OutlinedButton(
                    onClick = {
                        attachmentPicker.launch("*/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Додати документ")
                }

                val objectFiles = attachments.filter {
                    it.substringBefore('|') == objectName.trim()
                }

                Text(
                    "Прикріплені файли: ${objectFiles.size}",
                    fontWeight = FontWeight.SemiBold
                )

                objectFiles.forEach { record ->

                    val filename = record.substringAfter('|')

                    val file = File(
                        File(
                            context.filesDir,
                            "energy_attachments"
                        ),
                        filename
                    )

                    val bitmap = remember(filename) {
                        if (file.exists()) {
                            BitmapFactory.decodeFile(
                                file.absolutePath
                            )
                        } else {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap.asImageBitmap(),
                            contentDescription = filename,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }

                    Text(
                        "• $filename",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // PDF

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    "PDF-звіт",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    "Звіт містить кількість вимірювань, " +
                            "сумарне споживання та таблицю показників."
                )

                Button(
                    onClick = {
                        pdfPicker.launch("energy_monitor_report.pdf")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Створити PDF-звіт")
                }
            }
        }

        // Ресурсы устройства

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Text(
                    "Моніторинг ресурсів пристрою",
                    style = MaterialTheme.typography.titleMedium
                )

                ResourceMetric(
                    "CPU (системне навантаження)",
                    stats.cpuPercent / 100f,
                    "${"%.1f".format(stats.cpuPercent)}%"
                )

                ResourceMetric(
                    "Оперативна пам'ять",
                    stats.memoryPercent,
                    "${"%.1f".format(stats.memoryPercent * 100)}%"
                )

                ResourceMetric(
                    "Батарея",
                    stats.batteryPercent / 100f,
                    "${stats.batteryPercent}%"
                )

                Text(
                    "Мережева активність (RX + TX): " +
                            "${"%.1f".format(stats.networkKbps)} КБ/с"
                )

                Text(
                    "Оновлення показників кожні 2 секунди",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Назад")
        }
    }
}

@Composable
private fun ResourceMetric(
    title: String,
    value: Float,
    valueText: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title)
            Text(
                valueText,
                fontWeight = FontWeight.SemiBold
            )
        }

        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun loadAttachments(
    context: Context
): List<String> {

    return context.getSharedPreferences(
        "project_tools",
        Context.MODE_PRIVATE
    ).getStringSet(
        "attachments",
        emptySet()
    )?.toList() ?: emptyList()
}

private fun saveAttachments(
    context: Context,
    values: List<String>
) {
    context.getSharedPreferences(
        "project_tools",
        Context.MODE_PRIVATE
    ).edit()
        .putStringSet("attachments", values.toSet())
        .apply()
}

private fun readCpuTimes(): Pair<Long, Long> {

    return runCatching {
        val parts = File("/proc/stat")
            .readLines()
            .first()
            .trim()
            .split(Regex("\\s+"))

        val values = parts.drop(1).map { it.toLong() }

        val idle = values[3] +
                (values.getOrNull(4) ?: 0L)

        idle to values.sum()

    }.getOrDefault(0L to 0L)
}

private fun calculateCpuPercent(
    previous: Pair<Long, Long>,
    current: Pair<Long, Long>
): Float {

    val totalDelta = current.second - previous.second
    val idleDelta = current.first - previous.first

    if (totalDelta <= 0) return 0f

    return (
            (totalDelta - idleDelta).toFloat() /
                    totalDelta * 100f
            ).coerceIn(0f, 100f)
}

private fun createEnergyPdf(
    measurements: List<EnergyMeasurement>
): PdfDocument {

    val document = PdfDocument()

    val pageInfo = PdfDocument.PageInfo
        .Builder(595, 842, 1)
        .create()

    val page = document.startPage(pageInfo)
    val canvas: PdfCanvas = page.canvas

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f
        color = android.graphics.Color.BLACK
    }

    val titlePaint = Paint(paint).apply {
        textSize = 20f
        typeface = android.graphics.Typeface.create(
            "sans-serif",
            android.graphics.Typeface.BOLD
        )
    }

    var y = 52f

    canvas.drawText(
        "ENERGY MONITOR — ЗВІТ",
        40f,
        y,
        titlePaint
    )

    y += 28f

    canvas.drawText(
        "Дата: ${
            SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                Locale.getDefault()
            ).format(Date())
        }",
        40f,
        y,
        paint
    )

    y += 24f

    canvas.drawText(
        "Кількість вимірювань: ${measurements.size}",
        40f,
        y,
        paint
    )

    y += 20f

    canvas.drawText(
        "Загальне споживання: ${
            "%.3f".format(
                measurements.sumOf { it.energyKwh }
            )
        } кВт·год",
        40f,
        y,
        paint
    )

    y += 32f

    canvas.drawText(
        "ID     Напруга, В     Струм, А     Потужність, Вт     Час, год     Енергія, кВт·год",
        40f,
        y,
        paint
    )

    y += 18f

    measurements.take(28).forEach { item ->

        canvas.drawText(
            "${item.id}          " +
                    "${"%.1f".format(item.voltage)}              " +
                    "${"%.2f".format(item.current)}              " +
                    "${"%.1f".format(item.power)}                  " +
                    "${"%.2f".format(item.hours)}              " +
                    "${"%.3f".format(item.energyKwh)}",
            40f,
            y,
            paint
        )

        y += 20f
    }

    if (measurements.size > 28) {
        canvas.drawText(
            "... інші записи доступні в застосунку",
            40f,
            y + 8f,
            paint
        )
    }

    y += 38f

    canvas.drawText(
        "Примітка: звіт сформовано застосунком Energy Monitor.",
        40f,
        y,
        paint
    )

    document.finishPage(page)

    return document
}
