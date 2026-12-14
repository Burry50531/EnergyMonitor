
package com.example.energymonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.energymonitor.ui.theme.EnergyMonitorTheme
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            EnergyMonitorTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf("login") }

    when (currentScreen) {
        "login" -> LoginScreen(
            onLogin = { currentScreen = "dashboard" },
            onRegister = { currentScreen = "register" }
        )

        "register" -> RegisterScreen(
            onRegisterSuccess = { currentScreen = "dashboard" },
            onBack = { currentScreen = "login" }
        )

        "dashboard" -> EnergyMonitorScreen(
            onLogout = { currentScreen = "login" }
        )
    }
}

@Composable
fun LoginScreen(
    onLogin: () -> Unit,
    onRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_energy),
                contentDescription = "Energy Monitor",
                modifier = Modifier.size(80.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Energy Monitor",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Увійдіть у свій обліковий запис")

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Електронна пошта") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            if (error.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    error = when {
                        !email.contains("@") || !email.contains(".") ->
                            "Введіть коректну електронну пошту"

                        password.length < 6 ->
                            "Пароль повинен містити мінімум 6 символів"

                        else -> ""
                    }

                    if (error.isEmpty()) {
                        onLogin()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Увійти")
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onRegister) {
                Text("Ще не маєте акаунта? Зареєструватися")
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_energy),
                contentDescription = "Energy Monitor",
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Реєстрація",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Ім'я користувача") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Електронна пошта") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Підтвердження пароля") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            if (error.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    error = when {
                        name.isBlank() ->
                            "Введіть ім'я користувача"

                        !email.contains("@") || !email.contains(".") ->
                            "Введіть коректну електронну пошту"

                        password.length < 6 ->
                            "Пароль повинен містити мінімум 6 символів"

                        password != confirmPassword ->
                            "Паролі не збігаються"

                        else -> ""
                    }

                    if (error.isEmpty()) {
                        onRegisterSuccess()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Зареєструватися")
            }

            TextButton(onClick = onBack) {
                Text("Повернутися до входу")
            }
        }
    }
}

@Composable
fun EnergyMonitorScreen(
    onLogout: () -> Unit
) {
    var consumption by remember { mutableFloatStateOf(125.0f) }
    var voltage by remember { mutableFloatStateOf(220.0f) }
    var current by remember { mutableFloatStateOf(5.0f) }
    var power by remember { mutableFloatStateOf(1100.0f) }

    val history = remember {
        mutableStateListOf(125.0f)
    }

    val animatedConsumption by animateFloatAsState(
        targetValue = consumption,
        animationSpec = tween(800),
        label = "consumption"
    )

    val animatedVoltage by animateFloatAsState(
        targetValue = voltage,
        animationSpec = tween(800),
        label = "voltage"
    )

    val animatedCurrent by animateFloatAsState(
        targetValue = current,
        animationSpec = tween(800),
        label = "current"
    )

    val animatedPower by animateFloatAsState(
        targetValue = power,
        animationSpec = tween(800),
        label = "power"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Energy Monitor",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                TextButton(onClick = onLogout) {
                    Text("Вийти")
                }
            }

            Image(
                painter = painterResource(R.drawable.ic_energy),
                contentDescription = "Energy Monitor",
                modifier = Modifier.size(52.dp)
            )

            Text("Система моніторингу енергоспоживання")

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ПОКАЗНИКИ ЕНЕРГОСПОЖИВАННЯ",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            MetricCard(
                "Енергоспоживання",
                "${"%.2f".format(animatedConsumption)} кВт·год",
                "Спожита електроенергія"
            )

            Spacer(modifier = Modifier.height(12.dp))

            MetricCard(
                "Поточна потужність",
                "${animatedPower.roundToInt()} Вт",
                "Активна потужність"
            )

            Spacer(modifier = Modifier.height(12.dp))

            MetricCard(
                "Напруга мережі",
                "${animatedVoltage.roundToInt()} В",
                "Електрична напруга"
            )

            Spacer(modifier = Modifier.height(12.dp))

            MetricCard(
                "Сила струму",
                "${"%.2f".format(animatedCurrent)} А",
                "Струм електричного кола"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    voltage = (215..235).random().toFloat()
                    power = (500..2500).random().toFloat()

                    current = EnergyCalculator.calculateCurrent(
                        power = power.toDouble(),
                        voltage = voltage.toDouble()
                    ).toFloat()

                    power = EnergyCalculator.calculatePower(
                        voltage = voltage.toDouble(),
                        current = current.toDouble()
                    ).toFloat()

                    consumption += EnergyCalculator.calculateEnergy(
                        power = power.toDouble(),
                        hours = 1.0
                    ).toFloat()

                    history.add(consumption)

                    if (history.size > 10) {
                        history.removeAt(0)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Оновити показники")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ІСТОРІЯ ЕНЕРГОСПОЖИВАННЯ",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            history.reversed().forEachIndexed { index, value ->
                HistoryItem(
                    number = history.size - index,
                    value = value
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun HistoryItem(
    number: Int,
    value: Float
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Вимірювання №$number")

            Text(
                text = "${"%.2f".format(value)} кВт·год",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
