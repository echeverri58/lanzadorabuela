package com.abuela.lanzador

/** Un familiar al que se llama con un solo toque. */
data class Contacto(val nombre: String, val numero: String)

/**
 * Una app que aparece como botón grande en la pantalla de inicio.
 * [paquetes] son nombres de paquete posibles: se usa el primero que esté instalado.
 */
data class AppConfig(
    val nombre: String,
    val paquetes: List<String>,
    val emoji: String,
    val esTelefono: Boolean = false,
)

/**
 * AQUÍ SE PERSONALIZA TODO.
 * Edita este archivo directamente en GitHub (icono del lápiz) y el APK se recompila solo.
 */
object Config {

    /** true = fondo oscuro con letras blancas. false = fondo claro con letras negras. */
    const val TEMA_OSCURO = true

    /**
     * Familiares con llamada directa. Quita las dos barras // para activar un ejemplo
     * y cambia el nombre y el número. Salen primero en la pantalla.
     */
    val CONTACTOS: List<Contacto> = listOf(
        // Contacto("Hija María", "3001234567"),
        // Contacto("Hijo Pedro", "3109876543"),
    )

    /**
     * Apps que se muestran la primera vez (solo salen las que estén instaladas).
     * Después se pueden cambiar desde el celular: mantén presionado el recuadro de la hora.
     */
    val APPS: List<AppConfig> = listOf(
        AppConfig(
            "Teléfono",
            listOf("com.google.android.dialer", "com.android.dialer", "com.android.contacts", "com.miui.contacts"),
            "📞",
            esTelefono = true,
        ),
        AppConfig("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b"), "💬"),
        AppConfig(
            "Cámara",
            listOf("com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera"),
            "📷",
        ),
        AppConfig(
            "Fotos",
            listOf("com.miui.gallery", "com.google.android.apps.photos", "com.google.android.gallery3d"),
            "🖼️",
        ),
        AppConfig(
            "Mensajes",
            listOf("com.google.android.apps.messaging", "com.android.mms", "com.xiaomi.mms"),
            "✉️",
        ),
        AppConfig("Videollamada", listOf("com.google.android.apps.tachyon"), "🎥"),
        AppConfig("YouTube", listOf("com.google.android.youtube"), "▶️"),
        AppConfig("Reloj", listOf("com.android.deskclock", "com.google.android.deskclock"), "⏰"),
    )
}
