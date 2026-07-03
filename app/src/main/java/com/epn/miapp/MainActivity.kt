package com.epn.miapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.os.VibrationEffect
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epn.miapp.ui.theme.MiAppTheme
import com.epn.miapp.data.Accidente
import com.epn.miapp.data.AccidenteDatabase
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private lateinit var database: AccidenteDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = AccidenteDatabase.getInstance(this)
        enableEdgeToEdge()
        setContent {
            MiAppTheme {
                MainScreen(database = database)
            }
        }
    }
}

private data class Bubble(
    val x: Float, val y: Float, val radius: Float,
    val color: Color, val speed: Float, val phase: Float
)

@Composable
private fun BubbleBackground() {
    val bubbles = remember {
        val colors = listOf(
            Color(0xFF1565C0).copy(alpha = 0.07f),
            Color(0xFFFF8F00).copy(alpha = 0.06f),
            Color(0xFF00897B).copy(alpha = 0.06f),
            Color(0xFF7B1FA2).copy(alpha = 0.05f),
            Color(0xFF1565C0).copy(alpha = 0.08f),
            Color(0xFFD32F2F).copy(alpha = 0.04f),
        )
        List(8) { i ->
            Bubble(
                x = 0.05f + (i * 0.13f) % 0.9f,
                y = 0.8f + (i * 0.04f),
                radius = 40f + (i * 22f) % 120f,
                color = colors[i % colors.size],
                speed = 0.15f + (i * 0.03f) % 0.2f,
                phase = i * 1.2f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "bubbles")
    val anim by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "bg"
    )

    Canvas(Modifier.fillMaxSize()) {
        bubbles.forEach { b ->
            val t = (anim * b.speed + b.phase) % 1f
            val px = b.x * size.width + sin(t * 6.28f) * 30f
            val py = b.y * size.height - t * size.height * 0.7f
            val r = b.radius * (0.9f + 0.1f * sin(t * 3.14f))
            drawCircle(b.color, r, Offset(px, py))
        }
    }
}

@Composable
private fun MainScreen(database: AccidenteDatabase) {
    var showList by remember { mutableStateOf(false) }
    var selectedAccidente by remember { mutableStateOf<Accidente?>(null) }

    Box(Modifier.fillMaxSize()) {
        BubbleBackground()
        if (showList) {
            AccidenteListScreen(
                database = database,
                onBack = { showList = false },
                onItemClick = { selectedAccidente = it }
            )
        } else {
            AccidenteForm(
                database = database,
                onNavigateToList = { showList = true }
            )
        }
    }

    selectedAccidente?.let { accidente ->
        AccidenteDetailDialog(
            accidente = accidente,
            onDismiss = { selectedAccidente = null }
        )
    }
}

private fun tipoColor(tipo: String): Color = when (tipo.lowercase(Locale.ROOT)) {
    "choque" -> Color(0xFFD32F2F)
    "colision" -> Color(0xFFFF8F00)
    "atropello" -> Color(0xFF7B1FA2)
    else -> Color(0xFF1565C0)
}

private fun tipoBgColor(tipo: String): Color = when (tipo.lowercase(Locale.ROOT)) {
    "choque" -> Color(0xFFFFEBEE)
    "colision" -> Color(0xFFFFF3E0)
    "atropello" -> Color(0xFFF3E5F5)
    else -> Color(0xFFE3F2FD)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccidenteListScreen(
    database: AccidenteDatabase, onBack: () -> Unit, onItemClick: (Accidente) -> Unit
) {
    val accidentes by database.accidenteDao().getAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Accidentes", fontWeight = FontWeight.SemiBold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        if (accidentes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(80.dp), shadowElevation = 8.dp) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.List, null,
                                Modifier.size(36.dp), tint = Color(0xFF1565C0).copy(alpha = 0.6f))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("No hay accidentes registrados",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.7f))
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(accidentes, key = { it.id }) { accidente ->
                    AccidenteListItem(accidente = accidente, onClick = { onItemClick(accidente) })
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AccidenteListItem(accidente: Accidente, onClick: () -> Unit) {
    val visible = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible.value = true }

    AnimatedVisibility(
        visible = visible.value,
        enter = fadeIn(animationSpec = tween(500)) +
                slideInVertically(animationSpec = tween(500)) { it / 2 }
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.92f)
            )
        ) {
            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.width(8.dp).fillMaxHeight().padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(tipoColor(accidente.tipoAccidente))
                )
                Spacer(Modifier.width(14.dp))
                Surface(
                    shape = CircleShape,
                    color = tipoBgColor(accidente.tipoAccidente),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Warning, null,
                            Modifier.size(24.dp), tint = tipoColor(accidente.tipoAccidente))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tipoBgColor(accidente.tipoAccidente),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            accidente.tipoAccidente.ifEmpty { "Sin tipo" },
                            Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tipoColor(accidente.tipoAccidente)
                        )
                    }
                    Text(
                        accidente.nombreConductor.ifEmpty { "Sin conductor" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${accidente.matricula.ifEmpty { "Sin matricula" }}${if (accidente.fecha.isNotEmpty()) " | ${accidente.fecha}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                Icon(Icons.Default.Edit, "Ver",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.padding(end = 12.dp).size(18.dp))
            }
        }
    }
}

@Composable
private fun AccidenteDetailDialog(accidente: Accidente, onDismiss: () -> Unit) {
    val color = tipoColor(accidente.tipoAccidente)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = tipoBgColor(accidente.tipoAccidente),
                    modifier = Modifier.size(40.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Warning, null,
                            Modifier.size(22.dp), tint = color)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Detalle del Accidente", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(accidente.tipoAccidente.ifEmpty { "Sin tipo" },
                        style = MaterialTheme.typography.bodySmall, color = color)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (accidente.fotoUri != null) {
                    val context = LocalContext.current
                    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(accidente.fotoUri) {
                        try {
                            val uri = Uri.parse(accidente.fotoUri)
                            photoBitmap = context.contentResolver
                                .openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        } catch (_: Exception) { }
                    }
                    photoBitmap?.let { bmp ->
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(180.dp)
                                .clip(RoundedCornerShape(16.dp)))
                        Spacer(Modifier.height(4.dp))
                    }
                }
                DRow("Fecha", accidente.fecha)
                DRow("Matricula", accidente.matricula)
                DRow("Conductor", accidente.nombreConductor)
                DRow("Cedula", accidente.cedulaConductor)
                DRow("Observaciones", accidente.observaciones.ifEmpty { "Ninguna" })
                DRow("Ubicacion",
                    if (accidente.latitud != null && accidente.longitud != null)
                        "%.6f, %.6f".format(accidente.latitud, accidente.longitud)
                    else "No disponible")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = color),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp)
            ) { Text("Cerrar", fontWeight = FontWeight.SemiBold) }
        }
    )
}

@Composable
private fun DRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium, fontSize = 11.sp)
        Text(value, style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
private fun AccidenteForm(
    database: AccidenteDatabase, onNavigateToList: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tipoAccidente by remember { mutableStateOf("") }
    var expandedDropdown by remember { mutableStateOf(false) }
    val tiposAccidente = listOf("Choque", "Colision", "Atropello")
    var fecha by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var matricula by remember { mutableStateOf("") }
    var nombreConductor by remember { mutableStateOf("") }
    var cedulaConductor by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) imageUri?.let { uri ->
            capturedBitmap = context.contentResolver.openInputStream(uri)
                ?.use { BitmapFactory.decodeStream(it) }
        }
    }

    fun createImageFile(): Uri {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val f = File.createTempFile("JPEG_${ts}_", ".jpg", context.getExternalFilesDir(null))
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }

    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var isLoadingLocation by remember { mutableStateOf(false) }

    val locationPermissions = rememberMultiplePermissionsState(
        permissions = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    )
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(r: LocationResult) {
                r.lastLocation?.let { currentLocation = it; isLoadingLocation = false }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun requestLocation() {
        if (locationPermissions.allPermissionsGranted) {
            isLoadingLocation = true
            fusedLocationClient.requestLocationUpdates(
                LocationRequest.Builder(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 10000L)
                    .setMinUpdateIntervalMillis(5000L).setMaxUpdates(1).build(),
                locationCallback, Looper.getMainLooper()
            )
        }
    }

    DisposableEffect(Unit) { onDispose { fusedLocationClient.removeLocationUpdates(locationCallback) } }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { ms ->
                        fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ms))
                    }; showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } }
        ) { DatePicker(state = dpState) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Registro", fontWeight = FontWeight.SemiBold, fontSize = 20.sp) },
                actions = {
                    IconButton(onClick = onNavigateToList) {
                        Icon(Icons.AutoMirrored.Filled.List, "Ver registros", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent, titleContentColor = Color.White
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            GlassCard(title = "Accidente", icon = Icons.Default.Warning) {
                ExposedDropdownMenuBox(expanded = expandedDropdown, onExpandedChange = { expandedDropdown = it }) {
                    OutlinedTextField(
                        value = tipoAccidente, onValueChange = {}, readOnly = true,
                        label = { Text("Tipo de Accidente") },
                        leadingIcon = { Icon(Icons.Default.Warning, null, tint = when(tipoAccidente) {
                            "Choque" -> Color(0xFFD32F2F); "Colision" -> Color(0xFFFF8F00); "Atropello" -> Color(0xFF7B1FA2); else -> MaterialTheme.colorScheme.primary }) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(expanded = expandedDropdown, onDismissRequest = { expandedDropdown = false }) {
                        tiposAccidente.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t, fontWeight = if (t == tipoAccidente) FontWeight.Bold else FontWeight.Normal) },
                                onClick = { tipoAccidente = t; expandedDropdown = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = fecha, onValueChange = {}, readOnly = true,
                    label = { Text("Fecha del Siniestro") },
                    leadingIcon = { Icon(Icons.Default.DateRange, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = { IconButton(onClick = { showDatePicker = true }) { Icon(Icons.Default.DateRange, "Seleccionar", tint = MaterialTheme.colorScheme.primary) } },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = matricula, onValueChange = { matricula = it },
                    label = { Text("Matricula del Auto") },
                    leadingIcon = { Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.primary) },
                    shape = RoundedCornerShape(14.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(14.dp))

            GlassCard(title = "Conductor", icon = Icons.Default.Person) {
                OutlinedTextField(value = nombreConductor, onValueChange = { nombreConductor = it },
                    label = { Text("Nombre del Conductor") },
                    leadingIcon = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
                    shape = RoundedCornerShape(14.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = cedulaConductor, onValueChange = { cedulaConductor = it },
                    label = { Text("Cedula del Conductor") },
                    leadingIcon = { Icon(Icons.Default.Face, null, tint = MaterialTheme.colorScheme.primary) },
                    shape = RoundedCornerShape(14.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(14.dp))

            GlassCard(title = "Observaciones", icon = Icons.Default.Edit) {
                OutlinedTextField(value = observaciones, onValueChange = { observaciones = it },
                    label = { Text("Detalles del accidente") },
                    leadingIcon = { Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary) },
                    shape = RoundedCornerShape(14.dp), minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(14.dp))

            GlassCard(title = "Evidencia", icon = Icons.Default.PhotoCamera) {
                Text("Fotografia", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                capturedBitmap?.let { bmp ->
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)))
                } ?: Box(
                    Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PhotoCamera, null, Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        Text("Presiona el boton para tomar foto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        when { cameraPermission.status.isGranted -> { imageUri = createImageFile(); takePictureLauncher.launch(imageUri!!) }
                            else -> cameraPermission.launchPermissionRequest() }
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(14.dp)
                ) { Icon(Icons.Default.PhotoCamera, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Tomar Foto") }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(16.dp))

                Text("Ubicacion GPS", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (isLoadingLocation) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp)); Text("Obteniendo ubicacion...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else currentLocation?.let { loc ->
                                Text("Lat: %.6f".format(loc.latitude), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("Lng: %.6f".format(loc.longitude), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (loc.hasAccuracy()) Text("Precision: %.1f m".format(loc.accuracy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } ?: Text("Presiona el boton para obtener ubicacion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (locationPermissions.allPermissionsGranted) requestLocation()
                        else locationPermissions.launchMultiplePermissionRequest()
                    },
                    enabled = !isLoadingLocation,
                    modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(14.dp)
                ) { Icon(Icons.Default.LocationOn, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Obtener Ubicacion") }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        database.accidenteDao().insert(Accidente(
                            tipoAccidente = tipoAccidente, fecha = fecha, matricula = matricula,
                            nombreConductor = nombreConductor, cedulaConductor = cedulaConductor,
                            observaciones = observaciones, fotoUri = imageUri?.toString(),
                            latitud = currentLocation?.latitude, longitud = currentLocation?.longitude
                        ))
                        withContext(Dispatchers.Main) {
                            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(5000, VibrationEffect.DEFAULT_AMPLITUDE))
                            Toast.makeText(context, "Accidente registrado exitosamente", Toast.LENGTH_LONG).show()
                            tipoAccidente = ""; fecha = ""; matricula = ""; nombreConductor = ""
                            cedulaConductor = ""; observaciones = ""; imageUri = null; capturedBitmap = null; currentLocation = null
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1565C0)
                ),
                elevation = ButtonDefaults.buttonElevation(6.dp, 10.dp)
            ) {
                Icon(Icons.Default.Save, null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Guardar Accidente", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun GlassCard(
    title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.88f)
        )
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1565C0).copy(alpha = 0.1f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(icon, null, Modifier.size(18.dp), tint = Color(0xFF1565C0))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF1565C0).copy(alpha = 0.08f))
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
