
package com.example.energymonitor.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.energymonitor.datasource.SensorDataSource
import java.util.Locale
import kotlin.math.max
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.graphics.Canvas
import androidx.compose.ui.graphics.nativeCanvas

private const val SENSOR_NOTIFICATION_CHANNEL = "energy_sensor_alerts"
private const val SENSOR_NOTIFICATION_ID = 1501

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SensorMonitorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorDataSource = remember {
        SensorDataSource(context)
    }

    val readings by sensorDataSource.readings.collectAsState()

    var notificationsEnabled by rememberSaveable {
        mutableStateOf(false)
    }

    var lightThreshold by rememberSaveable {
        mutableStateOf(500f)
    }

    var alarmAlreadySent by remember {
        mutableStateOf(false)
    }

    var permissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val lightHistory = remember {
        mutableStateListOf<Float>()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        notificationsEnabled = granted
    }

    DisposableEffect(lifecycleOwner, sensorDataSource) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    sensorDataSource.startListening()
                }

                Lifecycle.Event.ON_PAUSE -> {
                    sensorDataSource.stopListening()
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorDataSource.stopListening()
        }
    }

    // Запоминаем последние 30 показаний освещённости.
    LaunchedEffect(readings.lightLux) {
        val value = readings.lightLux

        if (value != null) {
            if (lightHistory.isEmpty() ||
                lightHistory.last() != value
            ) {
                lightHistory.add(value)

                if (lightHistory.size > 30) {
                    lightHistory.removeAt(0)
                }
            }
        }
    }

    // Проверяем порог и отправляем уведомление.
    LaunchedEffect(
        notificationsEnabled,
        permissionGranted,
        readings.lightLux,
        lightThreshold
    ) {
        val lightValue = readings.lightLux

        if (
            notificationsEnabled &&
            permissionGranted &&
            lightValue != null &&
            lightValue > lightThreshold &&
            !alarmAlreadySent
        ) {
            showSensorNotification(
                context,
                "Energy Monitor: перевищення порогу",
                "Освітленість: " +
                        String.format(Locale.US, "%.1f lx", lightValue) +
                        ". Поріг: " +
                        String.format(Locale.US, "%.0f lx", lightThreshold)
            )

            alarmAlreadySent = true
        }

        if (lightValue != null && lightValue <= lightThreshold) {
            alarmAlreadySent = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Моніторинг датчиків")
                },
                navigationIcon = {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("Назад")
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Text(
                text = "Дані датчиків смартфона",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Показання оновлюються автоматично під час роботи екрана."
            )

            // Датчик освітлённости.
            SensorValueCard(
                title = "Датчик освітленості",
                description = "Вимірювання рівня освітлення навколо смартфона",
                value = if (readings.lightAvailable) {
                    readings.lightLux?.let {
                        String.format(Locale.US, "%.2f lx", it)
                    } ?: "Очікування даних..."
                } else {
                    "Датчик недоступний"
                },
                available = readings.lightAvailable
            )

            // Индикатор освещённости.
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Рівень освітленості",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    LightLevelIndicator(
                        value = readings.lightLux
                    )
                }
            }

            // ГРАФИК — отдельная заметная карточка.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Графік освітленості",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Динаміка останніх показань датчика",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Люкс (lx)",
                            style = MaterialTheme.typography.labelMedium
                        )

                        Text(
                            "Точок: ${lightHistory.size}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    LightHistoryChart(
                        values = lightHistory.toList()
                    )

                    Text(
                        text = "Поточне значення: " +
                                (readings.lightLux?.let {
                                    String.format(Locale.US, "%.2f lx", it)
                                } ?: "очікування"),
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        "Графік зберігає до 30 останніх показань " +
                                "під час поточного сеансу моніторингу.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Акселерометр.
            SensorValueCard(
                title = "Акселерометр",
                description = "Вимірювання прискорення по трьох осях",
                value = if (readings.accelerometerAvailable) {
                    readings.accelerationMagnitude?.let {
                        String.format(Locale.US, "%.2f м/с²", it)
                    } ?: "Очікування даних..."
                } else {
                    "Датчик недоступний"
                },
                available = readings.accelerometerAvailable
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Прискорення за осями",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AxisValue("X", readings.accelerationX)
                    AxisValue("Y", readings.accelerationY)
                    AxisValue("Z", readings.accelerationZ)
                }
            }

            // Настройки уведомлений.
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Локальні сповіщення",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Коли освітленість перевищить заданий поріг, " +
                                "з'явиться локальне сповіщення."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Контроль освітленості")

                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (
                                        Build.VERSION.SDK_INT >= 33 &&
                                        !permissionGranted
                                    ) {
                                        permissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        permissionGranted = true
                                        notificationsEnabled = true
                                    }
                                } else {
                                    notificationsEnabled = false
                                    alarmAlreadySent = false
                                }
                            }
                        )
                    }

                    Text(
                        "Поріг сповіщення: " +
                                String.format(
                                    Locale.US,
                                    "%.0f lx",
                                    lightThreshold
                                ),
                        fontWeight = FontWeight.Medium
                    )

                    Slider(
                        value = lightThreshold,
                        onValueChange = {
                            lightThreshold = it
                        },
                        valueRange = 100f..2000f,
                        steps = 18
                    )

                    Text(
                        if (notificationsEnabled) {
                            "Контроль увімкнено"
                        } else {
                            "Контроль вимкнено"
                        }
                    )

                    OutlinedButton(
                        onClick = {
                            showSensorNotification(
                                context,
                                "Energy Monitor",
                                "Тестове локальне сповіщення працює."
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Надіслати тестове сповіщення")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Інформація",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Освітленість вимірюється в люксах (lx). " +
                                "Акселерометр визначає прискорення смартфона " +
                                "за осями X, Y та Z."
                    )

                    Text(
                        "Напруга та сила струму енергетичної системи " +
                                "беруться з вимірювань Energy Monitor, " +
                                "а не з датчиків смартфона."
                    )
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Повернутися до головного екрана")
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

// Индикатор уровня освещённости.
@Composable
private fun LightLevelIndicator(
    value: Float?
) {
    val progress = ((value ?: 0f) / 2000f).coerceIn(0f, 1f)

    val color = when {
        value == null -> MaterialTheme.colorScheme.outline
        value < 300f -> MaterialTheme.colorScheme.primary
        value < 1000f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            drawRoundRect(
                color = color.copy(alpha = 0.18f),
                size = size,
                cornerRadius = CornerRadius(size.height / 2f)
            )

            drawRoundRect(
                color = color,
                size = Size(size.width * progress, size.height),
                cornerRadius = CornerRadius(size.height / 2f)
            )
        }

        Text(
            text = value?.let {
                when {
                    it < 300f -> "Низький рівень освітленості"
                    it < 1000f -> "Середній рівень освітленості"
                    else -> "Високий рівень освітленості"
                }
            } ?: "Очікування показань датчика..."
        )
    }
}

// График истории освещённости.
@Composable
private fun LightHistoryChart(
    values: List<Float>
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val left = 42.dp.toPx()
        val right = 10.dp.toPx()
        val top = 14.dp.toPx()
        val bottom = 25.dp.toPx()

        val chartWidth = size.width - left - right
        val chartHeight = size.height - top - bottom

        // Определяем масштаб графика.
        val maxValue = max(
            100f,
            values.maxOrNull() ?: 100f
        )

        // Сетка и подписи шкалы.
        for (i in 0..4) {
            val fraction = i / 4f
            val y = top + chartHeight * fraction
            val labelValue = maxValue * (1f - fraction)

            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(size.width - right, y),
                strokeWidth = 1.dp.toPx()
            )

            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.US, "%.0f", labelValue),
                0f,
                y + 4.dp.toPx(),
                android.graphics.Paint().apply {
                    color = android.graphics.Color.GRAY
                    textSize = 10.dp.toPx()
                    isAntiAlias = true
                }
            )
        }

        // Если показаний пока нет, показываем базовую линию.
        if (values.isEmpty()) {
            val y = top + chartHeight

            drawLine(
                color = lineColor,
                start = Offset(left, y),
                end = Offset(size.width - right, y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            return@Canvas
        }

        val points = values.mapIndexed { index, value ->
            val x = if (values.size == 1) {
                left + chartWidth / 2f
            } else {
                left + chartWidth *
                        index / (values.size - 1).toFloat()
            }

            val y = top + chartHeight -
                    (value / maxValue).coerceIn(0f, 1f) * chartHeight

            Offset(x, y)
        }

        if (points.size == 1) {
            drawCircle(
                color = lineColor,
                radius = 5.dp.toPx(),
                center = points.first()
            )
        } else {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)

                points.drop(1).forEach {
                    lineTo(it.x, it.y)
                }
            }

            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            points.forEach {
                drawCircle(
                    color = lineColor,
                    radius = 3.dp.toPx(),
                    center = it
                )
            }
        }
    }
}

private fun showSensorNotification(
    context: Context,
    title: String,
    message: String
) {
    createSensorNotificationChannel(context)

    if (
        Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    val notification = NotificationCompat.Builder(
        context,
        SENSOR_NOTIFICATION_CHANNEL
    )
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(
            NotificationCompat.BigTextStyle().bigText(message)
        )
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .build()

    NotificationManagerCompat
        .from(context)
        .notify(SENSOR_NOTIFICATION_ID, notification)
}

private fun createSensorNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            SENSOR_NOTIFICATION_CHANNEL,
            "Сповіщення датчиків Energy Monitor",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description =
                "Сповіщення про перевищення порогових значень датчиків"
        }

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.createNotificationChannel(channel)
    }
}

@Composable
private fun SensorValueCard(
    title: String,
    description: String,
    value: String,
    available: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (available) "Активний" else "Недоступний",
                    color = if (available) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }

            Text(
                description,
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AxisValue(
    axis: String,
    value: Float?
) {
    val formattedValue = value?.let {
        String.format(Locale.US, "%.3f м/с²", it)
    } ?: "Очікування даних..."

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Вісь $axis",
            fontWeight = FontWeight.Medium
        )

        Text(formattedValue)
    }
}
