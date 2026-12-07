package com.abuela.lanzador

import android.Manifest
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparente = android.graphics.Color.TRANSPARENT
        if (Config.TEMA_OSCURO) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(transparente),
                navigationBarStyle = SystemBarStyle.dark(transparente),
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(transparente, transparente),
                navigationBarStyle = SystemBarStyle.light(transparente, transparente),
            )
        }
        setContent { LanzadorApp() }
    }
}

// ---------------------------------------------------------------- Colores

private object Paleta {
    private val oscuro = Config.TEMA_OSCURO
    val fondo = if (oscuro) Color(0xFF0B1220) else Color(0xFFF1F4F9)
    val tarjeta = if (oscuro) Color(0xFF16233A) else Color(0xFFFFFFFF)
    val pista = if (oscuro) Color(0xFF2A3B57) else Color(0xFFD5DCE8)
    val texto = if (oscuro) Color(0xFFFFFFFF) else Color(0xFF111827)
    val textoSuave = if (oscuro) Color(0xFFCBD5E1) else Color(0xFF374151)
    val verde = if (oscuro) Color(0xFF4ADE80) else Color(0xFF15803D)
    val rojo = if (oscuro) Color(0xFFF87171) else Color(0xFFB91C1C)

    // Colores de los botones grandes (todos con buen contraste con letras blancas)
    val botones = listOf(
        Color(0xFF1565C0),
        Color(0xFF6A1B9A),
        Color(0xFF00695C),
        Color(0xFFAD1457),
        Color(0xFF4E342E),
        Color(0xFF283593),
    )
    val llamada = Color(0xFF2E7D32)
    val linternaApagada = Color(0xFF455A64)
    val linternaEncendida = Color(0xFF8D5A00)
    val todas = Color(0xFF37474F)
}

// ---------------------------------------------------------------- Modelos

private sealed interface Tile {
    data class App(val etiqueta: String, val paquete: String, val emoji: String) : Tile
    data class Llamar(val etiqueta: String, val numero: String) : Tile
    data object Linterna : Tile
    data object TodasLasApps : Tile
}

private enum class Pantalla { Inicio, Todas, Ajustes }

private data class BateriaInfo(val porcentaje: Int, val cargando: Boolean, val llena: Boolean)

private class AppInstalada(val etiqueta: String, val paquete: String, val actividad: String)

private class ControlLinterna(val gestor: CameraManager, val id: String?) {
    var encendida by mutableStateOf(false)

    fun alternar() {
        val camara = id ?: return
        try {
            gestor.setTorchMode(camara, !encendida)
        } catch (e: Exception) {
            // Si falla, simplemente no hace nada
        }
    }
}

// ---------------------------------------------------------------- Preferencias (apps elegidas)

private object Preferencias {
    private const val ARCHIVO = "lanzador"
    private const val CLAVE_APPS = "apps"

    /** null = nunca se configuró, se usan las apps por defecto de Config.kt */
    fun leer(context: Context): List<String>? {
        val texto = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
            .getString(CLAVE_APPS, null) ?: return null
        return if (texto.isEmpty()) emptyList() else texto.split("\n")
    }

    fun guardar(context: Context, apps: List<String>?) {
        val editor = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit()
        if (apps == null) {
            editor.remove(CLAVE_APPS)
        } else {
            editor.putString(CLAVE_APPS, apps.joinToString("\n"))
        }
        editor.apply()
    }
}

// ---------------------------------------------------------------- Pantalla raíz

@Composable
private fun LanzadorApp() {
    val context = LocalContext.current
    var pantalla by remember {
        mutableStateOf(if (esInicioPredeterminado(context)) Pantalla.Inicio else Pantalla.Ajustes)
    }
    var seleccion by remember { mutableStateOf(Preferencias.leer(context)) }

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize().background(Paleta.fondo)) {
            when (pantalla) {
                Pantalla.Inicio -> Inicio(
                    seleccion = seleccion,
                    onVerTodas = { pantalla = Pantalla.Todas },
                    onAjustes = { pantalla = Pantalla.Ajustes },
                )
                Pantalla.Todas -> TodasLasApps(onVolver = { pantalla = Pantalla.Inicio })
                Pantalla.Ajustes -> Ajustes(
                    seleccion = seleccion,
                    onCambiar = { nueva ->
                        Preferencias.guardar(context, nueva)
                        seleccion = nueva
                    },
                    onListo = { pantalla = Pantalla.Inicio },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Inicio

@Composable
private fun Inicio(
    seleccion: List<String>?,
    onVerTodas: () -> Unit,
    onAjustes: () -> Unit,
) {
    val context = LocalContext.current
    val pm = context.packageManager

    // En la pantalla de inicio el botón "atrás" no debe hacer nada
    BackHandler { }

    val linterna = rememberLinterna(context)

    var numeroPendiente by remember { mutableStateOf<String?>(null) }
    val pedirPermisoLlamada = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        val numero = numeroPendiente
        numeroPendiente = null
        if (numero != null) llamar(context, numero, concedido)
    }

    val tiles = remember(seleccion) {
        val lista = mutableListOf<Tile>()
        Config.CONTACTOS.forEach { lista.add(Tile.Llamar("Llamar a ${it.nombre}", it.numero)) }
        val apps: List<Tile.App> = if (seleccion == null) {
            appsPorDefecto(context)
        } else {
            seleccion.mapNotNull { paquete ->
                if (pm.getLaunchIntentForPackage(paquete) != null) {
                    Tile.App(etiquetaDe(pm, paquete), paquete, "📱")
                } else {
                    null
                }
            }
        }
        lista.addAll(apps)
        if (linterna.id != null) lista.add(Tile.Linterna)
        lista.add(Tile.TodasLasApps)
        lista
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
    ) {
        Encabezado(onMantener = onAjustes)
        Spacer(modifier = Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(tiles) { indice, tile ->
                val color = Paleta.botones[indice % Paleta.botones.size]
                when (tile) {
                    is Tile.App -> TarjetaGrande(
                        etiqueta = tile.etiqueta,
                        color = color,
                        onClick = { abrirApp(context, tile.paquete) },
                    ) { IconoApp(tile.paquete, tile.emoji, 60.dp) }

                    is Tile.Llamar -> TarjetaGrande(
                        etiqueta = tile.etiqueta,
                        color = Paleta.llamada,
                        onClick = {
                            val permitido = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CALL_PHONE,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (permitido) {
                                llamar(context, tile.numero, true)
                            } else {
                                numeroPendiente = tile.numero
                                pedirPermisoLlamada.launch(Manifest.permission.CALL_PHONE)
                            }
                        },
                    ) { Text("📞", fontSize = 44.sp) }

                    is Tile.Linterna -> TarjetaGrande(
                        etiqueta = if (linterna.encendida) "Apagar linterna" else "Linterna",
                        color = if (linterna.encendida) Paleta.linternaEncendida else Paleta.linternaApagada,
                        onClick = { linterna.alternar() },
                    ) { Text("🔦", fontSize = 44.sp) }

                    is Tile.TodasLasApps -> TarjetaGrande(
                        etiqueta = "Todas las apps",
                        color = Paleta.todas,
                        onClick = onVerTodas,
                    ) { Text("📱", fontSize = 44.sp) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Encabezado (hora, fecha, batería)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Encabezado(onMantener: () -> Unit) {
    val ahora = rememberAhora()
    val bateria = rememberBateria()
    val es = remember { Locale.forLanguageTag("es-CO") }

    val hora = remember(ahora) { ahora.format(DateTimeFormatter.ofPattern("h:mm", es)) }
    val ampm = remember(ahora) { ahora.format(DateTimeFormatter.ofPattern("a", es)).uppercase(es) }
    val dia = remember(ahora) {
        ahora.format(DateTimeFormatter.ofPattern("EEEE", es)).replaceFirstChar { it.uppercase() }
    }
    val fecha = remember(ahora) {
        ahora.format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", es))
    }

    val estado: String
    val colorEstado: Color
    when {
        bateria.cargando -> {
            estado = "Cargando"
            colorEstado = Paleta.verde
        }
        bateria.llena -> {
            estado = "Batería llena"
            colorEstado = Paleta.verde
        }
        bateria.porcentaje <= 20 -> {
            estado = "Batería baja: ponga el cargador"
            colorEstado = Paleta.rojo
        }
        else -> {
            estado = "Sin cargador"
            colorEstado = Paleta.textoSuave
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Paleta.tarjeta)
            .combinedClickable(onClick = {}, onLongClick = onMantener)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(hora, fontSize = 72.sp, fontWeight = FontWeight.Bold, color = Paleta.texto)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                ampm,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Paleta.textoSuave,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }
        Text(dia, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Paleta.texto)
        Text(fecha, fontSize = 24.sp, color = Paleta.textoSuave)

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (bateria.cargando) "🔌" else "🔋", fontSize = 34.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "${bateria.porcentaje}%",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = colorEstado,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                estado,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colorEstado,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Paleta.pista),
        ) {
            val fraccion = (bateria.porcentaje / 100f).coerceIn(0.03f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraccion)
                    .fillMaxHeight()
                    .background(colorEstado),
            )
        }
    }
}

@Composable
private fun rememberAhora(): LocalDateTime {
    var ahora by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = LocalDateTime.now().withSecond(0).withNano(0)
            delay(5_000)
        }
    }
    return ahora
}

private fun leerBateria(intent: Intent?): BateriaInfo {
    val nivel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val escala = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val estado = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val porcentaje = if (nivel >= 0 && escala > 0) nivel * 100 / escala else 0
    return BateriaInfo(
        porcentaje = porcentaje,
        cargando = estado == BatteryManager.BATTERY_STATUS_CHARGING,
        llena = estado == BatteryManager.BATTERY_STATUS_FULL,
    )
}

@Composable
private fun rememberBateria(): BateriaInfo {
    val context = LocalContext.current
    var info by remember {
        mutableStateOf(
            leerBateria(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))),
        )
    }
    DisposableEffect(context) {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                info = leerBateria(intent)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receptor,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receptor) }
    }
    return info
}

// ---------------------------------------------------------------- Linterna

@Composable
private fun rememberLinterna(context: Context): ControlLinterna {
    val control = remember {
        val gestor = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = try {
            gestor.cameraIdList.firstOrNull {
                gestor.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        }
        ControlLinterna(gestor, id)
    }
    DisposableEffect(control) {
        val aviso = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == control.id) control.encendida = enabled
            }
        }
        control.gestor.registerTorchCallback(aviso, null)
        onDispose { control.gestor.unregisterTorchCallback(aviso) }
    }
    return control
}

// ---------------------------------------------------------------- Botones e iconos

@Composable
private fun TarjetaGrande(
    etiqueta: String,
    color: Color,
    onClick: () -> Unit,
    icono: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape).background(Color(0xFFFFFFFF)),
            contentAlignment = Alignment.Center,
        ) { icono() }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            etiqueta,
            color = Color(0xFFFFFFFF),
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun BotonGrande(texto: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            color = Color(0xFFFFFFFF),
            fontSize = 22.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun IconoApp(paquete: String, emoji: String, tam: Dp) {
    val context = LocalContext.current
    val bitmap = remember(paquete) {
        try {
            context.packageManager.getApplicationIcon(paquete).toBitmap(160, 160).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(tam))
    } else {
        Text(emoji, fontSize = 40.sp)
    }
}

// ---------------------------------------------------------------- Todas las apps

@Composable
private fun TodasLasApps(onVolver: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onVolver)

    val apps = remember { listarApps(context) }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        BotonGrande("←  Volver al inicio", Paleta.botones[0], onVolver)
        Spacer(modifier = Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(apps, key = { it.paquete + "/" + it.actividad }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Paleta.tarjeta)
                        .clickable { abrirActividad(context, app) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconoApp(app.paquete, "📱", 56.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        app.etiqueta,
                        color = Paleta.texto,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Ajustes (para el familiar)

@Composable
private fun Ajustes(
    seleccion: List<String>?,
    onCambiar: (List<String>?) -> Unit,
    onListo: () -> Unit,
) {
    val context = LocalContext.current
    BackHandler(onBack = onListo)

    var revision by remember { mutableStateOf(0) }
    val esInicio = remember(revision) { esInicioPredeterminado(context) }
    val pedirInicio = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { revision = revision + 1 }

    val porDefecto = remember { appsPorDefecto(context).map { it.paquete } }
    val actuales = seleccion ?: porDefecto
    val todas = remember { listarApps(context).distinctBy { it.paquete } }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        BotonGrande("✔  Listo, volver al inicio", Paleta.llamada, onListo)
        Spacer(modifier = Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Paleta.tarjeta)
                        .padding(16.dp),
                ) {
                    Text(
                        "Pantalla de inicio",
                        color = Paleta.texto,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (esInicio) {
                        Text(
                            "✔ Inicio Fácil ya es la pantalla de inicio. Aparecerá al encender el celular.",
                            color = Paleta.verde,
                            fontSize = 20.sp,
                        )
                    } else {
                        Text(
                            "Todavía no es la pantalla de inicio. Pulse el botón y acepte.",
                            color = Paleta.rojo,
                            fontSize = 20.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BotonGrande("Usar como pantalla de inicio", Paleta.botones[0]) {
                            try {
                                pedirInicio.launch(intentPedirInicio(context))
                            } catch (e: Exception) {
                                // Si no se puede, queda el aviso en pantalla
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    BotonGrande("Quitar el bloqueo de pantalla", Paleta.todas) {
                        abrirAjustesSeguridad(context)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Ahí entre a Bloqueo de pantalla y elija Ninguno.",
                        color = Paleta.textoSuave,
                        fontSize = 18.sp,
                    )
                }
            }
            item {
                Text(
                    "Toque las apps que quiere ver en el inicio. Salen en el orden en que las marque. " +
                        "Para volver a esta pantalla, mantenga presionado el recuadro de la hora.",
                    color = Paleta.textoSuave,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            if (seleccion != null) {
                item {
                    BotonGrande("Volver a las apps por defecto", Paleta.todas) { onCambiar(null) }
                }
            }
            items(todas, key = { it.paquete }) { app ->
                val posicion = actuales.indexOf(app.paquete)
                val marcada = posicion >= 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (marcada) Color(0xFF1B5E20) else Paleta.tarjeta)
                        .clickable {
                            onCambiar(if (marcada) actuales - app.paquete else actuales + app.paquete)
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (marcada) "✅" else "⬜", fontSize = 30.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    IconoApp(app.paquete, "📱", 52.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        app.etiqueta,
                        color = if (marcada) Color(0xFFFFFFFF) else Paleta.texto,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (marcada) {
                        Text(
                            "${posicion + 1}",
                            color = Color(0xFFFFFFFF),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Apoyo

private fun listarApps(context: Context): List<AppInstalada> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            AppInstalada(
                etiqueta = it.loadLabel(pm).toString(),
                paquete = it.activityInfo.packageName,
                actividad = it.activityInfo.name,
            )
        }
        .sortedBy { it.etiqueta.lowercase() }
}

private fun etiquetaDe(pm: PackageManager, paquete: String): String {
    return try {
        pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)).toString()
    } catch (e: Exception) {
        paquete
    }
}

private fun appsPorDefecto(context: Context): List<Tile.App> {
    val pm = context.packageManager
    val marcador = try {
        (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
    } catch (e: Exception) {
        null
    }
    val lista = mutableListOf<Tile.App>()
    Config.APPS.forEach { cfg ->
        val candidatos = if (cfg.esTelefono && marcador != null) {
            listOf(marcador) + cfg.paquetes
        } else {
            cfg.paquetes
        }
        val paquete = candidatos.firstOrNull { pm.getLaunchIntentForPackage(it) != null }
        if (paquete != null) lista.add(Tile.App(cfg.nombre, paquete, cfg.emoji))
    }
    return lista
}

private fun esInicioPredeterminado(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    return info?.activityInfo?.packageName == context.packageName
}

private fun intentPedirInicio(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= 29) {
        val roles = context.getSystemService(RoleManager::class.java)
        if (roles != null &&
            roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roles.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
        }
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
}

private fun abrirAjustesSeguridad(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: Exception) {
        // Si no se puede abrir, no hace nada
    }
}

// ---------------------------------------------------------------- Acciones

private fun abrirApp(context: Context, paquete: String) {
    try {
        context.packageManager.getLaunchIntentForPackage(paquete)?.let { context.startActivity(it) }
    } catch (e: Exception) {
        // Si no se puede abrir, no hace nada
    }
}

private fun abrirActividad(context: Context, app: AppInstalada) {
    try {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.paquete, app.actividad)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(intent)
    } catch (e: Exception) {
        // Si no se puede abrir, no hace nada
    }
}

private fun llamar(context: Context, numero: String, directo: Boolean) {
    try {
        val accion = if (directo) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(accion, Uri.parse("tel:" + Uri.encode(numero)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (e: Exception) {
        // Si no se puede llamar, no hace nada
    }
}
