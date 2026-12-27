package com.example.energymonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import com.example.energymonitor.data.EnergyDatabase
import com.example.energymonitor.data.EnergyMeasurement
import com.example.energymonitor.data.EnergyRepository
import com.example.energymonitor.datasource.EnergyRemoteDataSource
import com.example.energymonitor.network.MockAuthRepository
import com.example.energymonitor.network.NetworkResult
import com.example.energymonitor.network.RetrofitClient
import com.example.energymonitor.network.TokenStorage
import com.example.energymonitor.ui.DataToolsScreen
import com.example.energymonitor.ui.EnergyFacilitiesScreen
import com.example.energymonitor.ui.ProjectToolsScreen
import com.example.energymonitor.ui.SensorMonitorScreen
import com.example.energymonitor.ui.theme.EnergyMonitorTheme
import com.example.energymonitor.viewmodel.EnergyViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            EnergyMonitorTheme {
                val context = LocalContext.current

                val database = remember {
                    EnergyDatabase.getDatabase(context)
                }

                val factory = remember {
                    EnergyViewModelFactory(
                        repository = EnergyRepository(
                            dao = database.energyMeasurementDao(),
                            remoteDataSource = EnergyRemoteDataSource(
                                RetrofitClient.create(context)
                            )
                        ),
                        authRepository = MockAuthRepository(
                            TokenStorage(context)
                        )
                    )
                }

                val energyViewModel: EnergyViewModel = viewModel(
                    factory = factory
                )

                AppNavigation(energyViewModel)
            }
        }
    }
}

class EnergyViewModelFactory(
    private val repository: EnergyRepository,
    private val authRepository: MockAuthRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EnergyViewModel::class.java)) {
            return EnergyViewModel(
                repository,
                authRepository
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@Composable
fun AppNavigation(viewModel: EnergyViewModel) {

    val navController = rememberNavController()

    val measurements by viewModel.measurements.collectAsState()
    val remoteState by viewModel.remoteState.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val facilities by viewModel.facilities.collectAsState()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        composable("login") {
            LoginScreen(
                authError = authError,
                onLogin = { email, password ->
                    if (viewModel.login(email, password)) {
                        navController.navigate("dashboard") {
                            popUpTo("login") {
                                inclusive = true
                            }
                        }
                    }
                },
                onRegister = {
                    navController.navigate("register")
                }
            )
        }

        composable("register") {
            RegisterScreen(
                onBack = {
                    navController.popBackStack()
                },
                onRegisterSuccess = { email, password ->
                    if (viewModel.login(email, password)) {
                        navController.navigate("dashboard") {
                            popUpTo("login") {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }

        composable("dashboard") {
            DashboardScreen(
                measurements = measurements,
                remoteState = remoteState,
                onRefreshRemote = {
                    viewModel.refreshRemoteData()
                },
                onAdd = {
                    navController.navigate("measurement/-1")
                },
                onEdit = { id ->
                    navController.navigate("measurement/$id")
                },
                onDelete = viewModel::deleteMeasurement,
                onOpenFacilities = {
                    navController.navigate("facilities")
                },
                onOpenSensors = {
                    navController.navigate("sensors")
                },
                onOpenDataTools = {
                    navController.navigate("dataTools")
                },
                onOpenProjectTools = {
                    navController.navigate("projectTools")
                },
                onLogout = {
                    viewModel.logout()
                    navController.navigate("login") {
                        popUpTo("dashboard") {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable("facilities") {
            EnergyFacilitiesScreen(
                facilities = facilities,
                onQueryChange = viewModel::setFacilityQuery,
                onTypeChange = viewModel::setFacilityType,
                onSortChange = viewModel::setFacilitySort,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("sensors") {
            SensorMonitorScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("dataTools") {
            DataToolsScreen(
                measurements = measurements,
                onImport = { importedMeasurements ->
                    viewModel.importMeasurements(importedMeasurements)
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("projectTools") {
            ProjectToolsScreen(
                measurements = measurements,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "measurement/{measurementId}",
            arguments = listOf(
                navArgument("measurementId") {
                    type = NavType.IntType
                }
            )
        ) { entry ->

            val id = entry.arguments?.getInt("measurementId") ?: -1

            val existing = measurements.firstOrNull {
                it.id == id
            }

            MeasurementFormScreen(
                measurement = existing,
                onBack = {
                    navController.popBackStack()
                },
                onSave = { voltage, current, hours ->
                    if (existing == null) {
                        viewModel.addMeasurement(
                            voltage,
                            current,
                            hours
                        )
                    } else {
                        viewModel.updateMeasurement(
                            existing.id,
                            voltage,
                            current,
                            hours
                        )
                    }

                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun LoginScreen(
    authError: String?,
    onLogin: (String, String) -> Unit,
    onRegister: () -> Unit
) {

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            "Energy Monitor",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text("Система моніторингу енергоспоживання")

        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Електронна пошта") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            singleLine = true
        )

        val displayedError = error.ifEmpty {
            authError.orEmpty()
        }

        if (displayedError.isNotEmpty()) {
            Text(
                displayedError,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                error = when {
                    !email.contains("@") ->
                        "Введіть коректну електронну пошту"

                    password.length < 6 ->
                        "Пароль повинен містити мінімум 6 символів"

                    else -> ""
                }

                if (error.isEmpty()) {
                    onLogin(email.trim(), password)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Увійти")
        }

        TextButton(onClick = onRegister) {
            Text("Зареєструватися")
        }
    }
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegisterSuccess: (String, String) -> Unit
) {

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            "Реєстрація",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Ім'я користувача") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Електронна пошта") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Підтвердження пароля") },
            modifier = Modifier.fillMaxWidth()
        )

        if (error.isNotEmpty()) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                error = when {
                    name.isBlank() ->
                        "Введіть ім'я"

                    !email.contains("@") ->
                        "Некоректна електронна пошта"

                    password.length < 6 ->
                        "Мінімум 6 символів у паролі"

                    password != confirmPassword ->
                        "Паролі не збігаються"

                    else -> ""
                }

                if (error.isEmpty()) {
                    onRegisterSuccess(email.trim(), password)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Зареєструватися")
        }

        TextButton(onClick = onBack) {
            Text("Повернутися до входу")
        }
    }
}

@Composable
fun DashboardScreen(
    measurements: List<EnergyMeasurement>,
    remoteState: NetworkResult<com.example.energymonitor.network.DemoPostDto>?,
    onRefreshRemote: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (EnergyMeasurement) -> Unit,
    onOpenFacilities: () -> Unit,
    onOpenSensors: () -> Unit,
    onOpenDataTools: () -> Unit,
    onOpenProjectTools: () -> Unit,
    onLogout: () -> Unit
) {

    val totalEnergy = measurements.sumOf {
        it.energyKwh
    }

    val latest = measurements.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Energy Monitor",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            TextButton(onClick = onLogout) {
                Text("Вийти")
            }
        }

        Text("Система моніторингу енергоспоживання")

        Spacer(Modifier.height(20.dp))

        Text(
            "ПОКАЗНИКИ ЕНЕРГОСПОЖИВАННЯ",
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        MetricCard(
            "Загальне споживання",
            "%.3f кВт·год".format(totalEnergy)
        )

        MetricCard(
            "Остання потужність",
            latest?.let {
                "%.2f Вт".format(it.power)
            } ?: "—"
        )

        MetricCard(
            "Напруга мережі",
            latest?.let {
                "%.2f В".format(it.voltage)
            } ?: "—"
        )

        MetricCard(
            "Сила струму",
            latest?.let {
                "%.2f А".format(it.current)
            } ?: "—"
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onOpenFacilities,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Енергетичні об’єкти: мапа, пошук і фільтри")
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onOpenSensors,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Моніторинг датчиків смартфона")
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onOpenDataTools,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Імпорт та експорт CSV / JSON")
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onOpenProjectTools,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Звіти PDF, вкладення та ресурси пристрою")
        }

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    "REST API / JSON",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                when (val state = remoteState) {

                    null -> {
                        Text("Дані ще не запитувалися.")
                    }

                    is NetworkResult.Success -> {
                        Text("REST-запит виконано успішно.")
                        Text("ID запису: ${state.data.id}")
                        Text("Заголовок: ${state.data.title}")
                        Text(
                            "Отримано JSON через Retrofit та Gson. " +
                                    "Це тестові дані, а не показники лічильника."
                        )
                    }

                    is NetworkResult.Error -> {
                        Text(
                            state.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onRefreshRemote,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Перевірити REST API")
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Додати вимірювання")
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "ІСТОРІЯ ВИМІРЮВАНЬ",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        if (measurements.isEmpty()) {
            Text(
                "Поки що немає збережених вимірювань.",
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }

        measurements.forEach { measurement ->
            MeasurementItem(
                measurement = measurement,
                onEdit = {
                    onEdit(measurement.id)
                },
                onDelete = {
                    onDelete(measurement)
                }
            )
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(title)

            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun MeasurementItem(
    measurement: EnergyMeasurement,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                "Вимірювання №${measurement.id}",
                fontWeight = FontWeight.Bold
            )

            Text("Напруга: %.2f В".format(measurement.voltage))
            Text("Струм: %.2f А".format(measurement.current))
            Text("Потужність: %.2f Вт".format(measurement.power))
            Text("Тривалість: %.2f год".format(measurement.hours))
            Text("Енергія: %.3f кВт·год".format(measurement.energyKwh))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {

                TextButton(onClick = onEdit) {
                    Text("Редагувати")
                }

                TextButton(onClick = onDelete) {
                    Text(
                        "Видалити",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun MeasurementFormScreen(
    measurement: EnergyMeasurement?,
    onBack: () -> Unit,
    onSave: (Double, Double, Double) -> Unit
) {

    var voltage by remember(measurement?.id) {
        mutableStateOf(
            measurement?.voltage?.toString() ?: ""
        )
    }

    var current by remember(measurement?.id) {
        mutableStateOf(
            measurement?.current?.toString() ?: ""
        )
    }

    var hours by remember(measurement?.id) {
        mutableStateOf(
            measurement?.hours?.toString() ?: ""
        )
    }

    var error by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            if (measurement == null)
                "Нове вимірювання"
            else
                "Редагування вимірювання",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = voltage,
            onValueChange = { voltage = it },
            label = { Text("Напруга (В)") },
            supportingText = {
                Text("Допустиме значення: від 1 до 1000 В")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = current,
            onValueChange = { current = it },
            label = { Text("Сила струму (А)") },
            supportingText = {
                Text("Допустиме значення: від 0,01 до 100 А")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = hours,
            onValueChange = { hours = it },
            label = { Text("Тривалість (год)") },
            supportingText = {
                Text("Допустиме значення: від 0,01 до 24 год")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (error.isNotEmpty()) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {

                val v = voltage
                    .replace(',', '.')
                    .toDoubleOrNull()

                val c = current
                    .replace(',', '.')
                    .toDoubleOrNull()

                val h = hours
                    .replace(',', '.')
                    .toDoubleOrNull()

                error = when {

                    v == null || v !in 1.0..1000.0 ->
                        "Введіть коректну напругу від 1 до 1000 В"

                    c == null || c !in 0.01..100.0 ->
                        "Введіть коректний струм від 0,01 до 100 А"

                    h == null || h !in 0.01..24.0 ->
                        "Введіть тривалість від 0,01 до 24 год"

                    else -> ""
                }

                if (error.isEmpty()) {
                    onSave(v!!, c!!, h!!)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Зберегти вимірювання")
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Назад")
        }
    }
}