package com.example.project.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.maps.android.PolyUtil
import com.google.maps.android.compose.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.UnknownHostException

@Composable
fun MapScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()


    val startLocation = LatLng(22.4223, 114.2095)
    val fusionShops = listOf(
        LatLng(22.4162, 114.2109),
        LatLng(22.3850, 114.2020),
        LatLng(22.3960, 114.1960)
    )


    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startLocation, 15f)
    }


    var deviceLocation by remember { mutableStateOf<LatLng?>(null) }
    var selectedShop by remember { mutableStateOf<LatLng?>(null) }


    var routePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var isStraightLineFallback by remember { mutableStateOf(false) }
    var debugErrorText by remember { mutableStateOf("") }


    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }


    fun refreshLocation() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            deviceLocation = LatLng(location.latitude, location.longitude)
                            scope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(deviceLocation!!, 17f))
                            }
                            Toast.makeText(context, "GPS Updated!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "GPS Weak. Check Emulator Location settings.", Toast.LENGTH_LONG).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "GPS Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            } catch (e: SecurityException) { /* Ignored */ }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            refreshLocation()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {

            Marker(
                state = MarkerState(position = startLocation),
                title = "Pavilion (Default)",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )


            fusionShops.forEachIndexed { index, pos ->
                Marker(
                    state = MarkerState(position = pos),
                    title = "Shop ${index + 1}",
                    icon = if (selectedShop == pos)
                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET)
                    else
                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                    onClick = {
                        selectedShop = pos
                        routePoints = emptyList()
                        isStraightLineFallback = false
                        debugErrorText = ""
                        false
                    }
                )
            }


            if (deviceLocation != null) {
                Marker(
                    state = MarkerState(position = deviceLocation!!),
                    title = "My Location",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                )
            }


            if (routePoints.isNotEmpty()) {
                Polyline(
                    points = routePoints,
                    color = if (isStraightLineFallback) Color.Red else Color.Blue,
                    width = 15f,
                    pattern = if (isStraightLineFallback) listOf(Dash(20f), Gap(20f)) else null
                )
            }
        }


        if (debugErrorText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
                    .background(Color.White, shape = RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Connection Failed!", color = Color.Red, fontWeight = FontWeight.Bold)
                    Text(text = debugErrorText, color = Color.Black)
                }
            }
        }


        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        ) {

            Button(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        refreshLocation()
                    } else { permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)) }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) { Text(if (deviceLocation == null) "Turn on GPS" else "Update My Location") }

            Spacer(modifier = Modifier.height(8.dp))


            Button(
                onClick = {
                    if (selectedShop == null) {
                        Toast.makeText(context, "Select a Shop first!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val origin = deviceLocation ?: startLocation
                    val dest = selectedShop!!

                    debugErrorText = "Loading Path..."

                    scope.launch {
                        val result = getGoogleMapDirections(origin, dest)

                        if (result.first.isNotEmpty()) {

                            routePoints = result.first
                            isStraightLineFallback = false
                            debugErrorText = ""
                        } else {

                            routePoints = listOf(origin, dest)
                            isStraightLineFallback = true
                            debugErrorText = result.second
                        }


                        val bounds = LatLngBounds.builder().include(origin).include(dest).build()
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 150))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = if (selectedShop != null) Color.Blue else Color.Gray)
            ) { Text("Show Path") }
        }
    }
}


suspend fun getGoogleMapDirections(origin: LatLng, dest: LatLng): Pair<List<LatLng>, String> {
    return withContext(Dispatchers.IO) {
        try {
            val apiKey = "AIzaSyBrcmbe2awMQf8oYMgLcho5QhMcstHFm_U"


            val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                    "origin=${origin.latitude},${origin.longitude}" +
                    "&destination=${dest.latitude},${dest.longitude}" +
                    "&mode=driving" +
                    "&key=$apiKey"

            val response = URL(url).readText()
            val json = JSONObject(response)

            val status = json.getString("status")
            if (status != "OK") {
                val errorMsg = json.optString("error_message", "Unknown Error")
                return@withContext Pair(emptyList(), "API Key Error: $status\n$errorMsg")
            }

            val routes = json.getJSONArray("routes")
            if (routes.length() > 0) {
                val points = routes.getJSONObject(0).getJSONObject("overview_polyline").getString("points")
                return@withContext Pair(PolyUtil.decode(points), "")
            } else {
                return@withContext Pair(emptyList(), "No Roads Found (Try Walking Mode)")
            }
        } catch (e: UnknownHostException) {
            return@withContext Pair(emptyList(), "NO INTERNET.\nPlease 'Cold Boot' the Emulator.")
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext Pair(emptyList(), "Error: ${e.message}")
        }
    }
}
