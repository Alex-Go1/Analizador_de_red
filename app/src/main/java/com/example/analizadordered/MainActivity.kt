package com.example.analizadordered

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.analizadordered.ui.theme.AnalizadorDeRedTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AnalizadorDeRedTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // llamasion de pantalla
                    PantallaPrincipalWifi()
                }
            }
        }
    }
}

//ignora los permisos faltantes porque los estamos manejando manualmente
@SuppressLint("MissingPermission")
@Composable
fun PantallaPrincipalWifi() {
    val context = LocalContext.current
    //usamos wifimanager para poder acceder a los datos de wifi del celular
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    // identificamos si esta encendido el wifi o nel
    var isWifiEnabled by remember { mutableStateOf(wifiManager.isWifiEnabled) }

    // verificacion si el permiso de ubicacion ya fue otorgado
    var tienePermiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // variable para guaradar la losta de redes que encontremos, empieza vacia
    var redesEscaneadas by remember { mutableStateOf<List<ScanResult>>(emptyList()) }

    // variables para los datos de la red actual (necesarias para que la pantalla reaccione)
    var ssid by remember { mutableStateOf("Desconectado") }
    var rssi by remember { mutableStateOf(0) }

    // Bucle para actualizar la información cada 2 segundos sin trabar la app
    LaunchedEffect(tienePermiso, isWifiEnabled) {
        while (true) {
            isWifiEnabled = wifiManager.isWifiEnabled
            if (tienePermiso && isWifiEnabled) {
                val info = wifiManager.connectionInfo
                ssid = info.ssid ?: "Desconectado"
                rssi = info.rssi
            }
            delay(2000)
        }
    }

    // pedir permiso con ventana flotante
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        tienePermiso = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    //abre la app y si no tiene permiso lo manda solicitar
    LaunchedEffect(Unit) {
        if (!tienePermiso) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // INTERFAZ
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Analizador de Red Wi-Fi",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp, top = 16.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Estado del Wi-Fi:", fontWeight = FontWeight.Bold)

                Text(
                    text = if (isWifiEnabled) "Encendido 🟢" else "Apagado 🔴",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Si tenemos permiso de ubicación
        if (tienePermiso) {
            // y tambien el Wi-Fi está encendido
            if (isWifiEnabled) {

                // tarjeta para mostrar la red conectada actuamente
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Red Actual Conectada:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Nombre (SSID): $ssid")
                        Text(text = "Intensidad (RSSI): $rssi dBm")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // boton para regresar redes cercanas
                Button(onClick = {
                    //actualizamos nuestra variable con los nuevos datos
                    redesEscaneadas = wifiManager.scanResults
                }) {
                    Text("Escanear Redes Cercanas")
                }

                Spacer(modifier = Modifier.height(16.dp))

                //renderiza los elemeentos que caben en pantalla
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    // Recorremos la lista de redes que guardamos al presionar el botón
                    items(redesEscaneadas) { red ->
                        // Filtramos las redes ocultas
                        if (red.SSID.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    // Mostramos el nombre de la red
                                    Text(text = red.SSID, fontWeight = FontWeight.Bold)
                                    // Mostramos el nivel de señal y la dirección MAC del router
                                    Text(text = "Señal: ${red.level} dBm | MAC: ${red.BSSID}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // SI NO HAY PERMISO: Se muestra esta tarjeta pidiéndole al usuario que lo otorgue manualmente
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Se requiere permiso de ubicación.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        // Al presionar, vuelve a lanzar el diálogo del sistema
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }) {
                        Text("Otorgar Permiso")
                    }
                }
            }
        }
    }
}