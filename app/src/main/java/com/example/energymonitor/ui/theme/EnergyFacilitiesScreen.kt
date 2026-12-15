package com.example.energymonitor.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

import androidx.core.content.ContextCompat

import com.example.energymonitor.data.EnergyFacility
import com.example.energymonitor.data.FacilitySort

import kotlinx.coroutines.launch
import android.view.View

import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay

@Composable
fun EnergyFacilitiesScreen(
    facilities: List<EnergyFacility>,
    onQueryChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onSortChange: (FacilitySort) -> Unit,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val locationManager = remember {
        context.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager
    }

    var query by remember {
        mutableStateOf("")
    }

    var selectedType by remember {
        mutableStateOf("Усі типи")
    }

    var selectedSort by remember {
        mutableStateOf(FacilitySort.NAME)
    }

    var selectedFacility by remember {
        mutableStateOf<EnergyFacility?>(null)
    }

    var userLocation by remember {
        mutableStateOf<GeoPoint?>(null)
    }

    var locationError by remember {
        mutableStateOf("")
    }

    var mapView by remember {
        mutableStateOf<MapView?>(null)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationListener = remember {
        object : LocationListener {

            override fun onLocationChanged(location: Location) {

                val point = GeoPoint(
                    location.latitude,
                    location.longitude
                )

                userLocation = point

                mapView?.controller?.animateTo(point)

                mapView?.invalidate()

                locationError = ""
            }

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Deprecated in Android")
            override fun onStatusChanged(
                provider: String?,
                status: Int,
                extras: Bundle?
            ) {}
        }
    }

    fun startLocationUpdates() {

        try {

            val finePermission =
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            val coarsePermission =
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (!finePermission && !coarsePermission) {
                locationError = "Немає дозволу на геолокацію"
                return
            }

            val providers = mutableListOf<String>()

            if (
                finePermission &&
                locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
            ) {
                providers.add(LocationManager.GPS_PROVIDER)
            }

            if (
                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                )
            ) {
                providers.add(LocationManager.NETWORK_PROVIDER)
            }

            if (providers.isEmpty()) {
                locationError =
                    "Увімкніть GPS або служби визначення місця"
                return
            }

            providers.forEach { provider ->

                val lastLocation =
                    locationManager.getLastKnownLocation(provider)

                lastLocation?.let { location ->

                    val point = GeoPoint(
                        location.latitude,
                        location.longitude
                    )

                    userLocation = point

                    mapView?.controller?.animateTo(point)
                }

                locationManager.requestLocationUpdates(
                    provider,
                    2000L,
                    2f,
                    locationListener
                )
            }

            locationError =
                if (userLocation == null) {
                    "Очікування визначення місця..."
                } else {
                    ""
                }

        } catch (_: SecurityException) {

            locationError =
                "Немає дозволу на доступ до геолокації"
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->

            hasLocationPermission =
                result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        result[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (hasLocationPermission) {
                startLocationUpdates()
            } else {
                locationError =
                    "Дозвіл на місцезнаходження не надано"
            }
        }

    DisposableEffect(Unit) {

        onDispose {

            try {
                locationManager.removeUpdates(locationListener)
            } catch (_: SecurityException) {
                // Дозвіл міг бути відкликаний користувачем.
            }

            mapView?.onPause()
            mapView?.onDetach()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                "Енергетичні об’єкти",
                style = MaterialTheme.typography.titleLarge
            )

            TextButton(onClick = onBack) {
                Text("Назад")
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onQueryChange(it)
            },
            label = {
                Text("Пошук за назвою або адресою")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            var typeExpanded by remember {
                mutableStateOf(false)
            }

            Box(Modifier.weight(1f)) {

                OutlinedButton(
                    onClick = {
                        typeExpanded = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedType)
                }

                DropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = {
                        typeExpanded = false
                    }
                ) {

                    listOf(
                        "Усі типи",
                        "Підстанція",
                        "Сонячна станція",
                        "Вітрова станція"
                    ).forEach { type ->

                        DropdownMenuItem(
                            text = {
                                Text(type)
                            },
                            onClick = {
                                selectedType = type
                                typeExpanded = false
                                onTypeChange(type)
                            }
                        )
                    }
                }
            }

            var sortExpanded by remember {
                mutableStateOf(false)
            }

            Box(Modifier.weight(1f)) {

                OutlinedButton(
                    onClick = {
                        sortExpanded = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when (selectedSort) {
                            FacilitySort.NAME -> "За назвою"
                            FacilitySort.POWER -> "За потужністю"
                            FacilitySort.CONSUMPTION -> "За споживанням"
                        }
                    )
                }

                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = {
                        sortExpanded = false
                    }
                ) {

                    FacilitySort.values().forEach { sort ->

                        DropdownMenuItem(
                            text = {
                                Text(
                                    when (sort) {
                                        FacilitySort.NAME -> "За назвою"
                                        FacilitySort.POWER -> "За потужністю"
                                        FacilitySort.CONSUMPTION ->
                                            "За споживанням"
                                    }
                                )
                            },
                            onClick = {
                                selectedSort = sort
                                sortExpanded = false
                                onSortChange(sort)
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Button(
                onClick = {

                    if (hasLocationPermission) {
                        startLocationUpdates()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }
            ) {
                Text("Моє місце")
            }

            Text(
                "Об’єктів: ${facilities.size}",
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        if (locationError.isNotEmpty()) {
            Text(
                locationError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(8.dp))

        // Карта OpenStreetMap
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),

            factory = { ctx ->

                Configuration.getInstance().userAgentValue =
                    "EnergyMonitor/1.0 (Android; com.example.energymonitor)"

                MapView(ctx).apply {

                    setTileSource(
                        TileSourceFactory.MAPNIK
                    )

                    setMultiTouchControls(true)

                    controller.setZoom(10.0)

                    controller.setCenter(
                        GeoPoint(50.4501, 30.5234)
                    )

                    overlays.add(
                        CopyrightOverlay(ctx)
                    )
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    mapView = this
                }
            },

            update = { map ->

                map.overlays.removeAll {
                    it is Marker
                }

                facilities.forEach { facility ->

                    val marker = Marker(map).apply {

                        position = GeoPoint(
                            facility.latitude,
                            facility.longitude
                        )

                        title = facility.name

                        snippet =
                            "${facility.type} • ${facility.powerKw} кВт"

                        setAnchor(
                            Marker.ANCHOR_CENTER,
                            Marker.ANCHOR_BOTTOM
                        )

                        setOnMarkerClickListener { _, _ ->

                            selectedFacility = facility

                            true
                        }
                    }

                    map.overlays.add(marker)
                }

                userLocation?.let { point ->

                    val userMarker = Marker(map).apply {

                        position = point

                        title = "Ваше місцезнаходження"

                        setAnchor(
                            Marker.ANCHOR_CENTER,
                            Marker.ANCHOR_BOTTOM
                        )
                    }

                    map.overlays.add(userMarker)
                }

                map.invalidate()
            }
        )

        Spacer(Modifier.height(8.dp))

        selectedFacility?.let { facility ->

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(12.dp)
                ) {

                    Text(
                        facility.name,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        "${facility.address} • ${facility.type}"
                    )

                    Text(
                        "Потужність: ${facility.powerKw} кВт"
                    )

                    Text(
                        "Споживання за добу: " +
                                "${facility.dailyConsumptionKwh} кВт·год"
                    )

                    Text(
                        if (facility.isActive) {
                            "Стан: активний"
                        } else {
                            "Стан: неактивний"
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "Список об’єктів",
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            items(
                items = facilities,
                key = { it.id }
            ) { facility ->

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        TextButton(
                            onClick = {

                                selectedFacility = facility

                                val point = GeoPoint(
                                    facility.latitude,
                                    facility.longitude
                                )

                                mapView?.controller?.animateTo(point)

                                mapView?.controller?.setZoom(13.0)

                                mapView?.invalidate()
                            }
                        ) {
                            Text(facility.name)
                        }

                        Text(
                            "${facility.type} • ${facility.address}"
                        )

                        Text(
                            "Потужність: ${facility.powerKw} кВт"
                        )

                        Text(
                            "Споживання: " +
                                    "${facility.dailyConsumptionKwh} кВт·год/добу"
                        )

                        Text(
                            if (facility.isActive) {
                                "Активний"
                            } else {
                                "Неактивний"
                            }
                        )
                    }
                }
            }
        }
    }
}