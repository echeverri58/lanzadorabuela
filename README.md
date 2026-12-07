# Inicio Fácil – lanzador para personas mayores

Pantalla de inicio de Android con:

- Hora enorme, día de la semana y fecha completa en español.
- Batería con porcentaje, barra de color y aviso: **Cargando**, **Batería llena**, **Batería baja: ponga el cargador** o **Sin cargador**.
- Botones grandes de 2 columnas con el icono real de cada app y el nombre en letra gruesa.
- Linterna con un solo toque.
- Llamada directa a familiares (se configuran en `Config.kt`).
- Botón "Todas las apps" con una lista grande por si hace falta abrir otra cosa.
- **Pantalla de ajustes dentro del celular** para elegir las apps y dejarlo como pantalla de inicio.

Pensado para un Redmi 15C (Android 14 / HyperOS), pero funciona en cualquier Android 8 o superior.

## Cómo obtener el APK con GitHub Actions

1. Sube todo el contenido de esta carpeta a un repositorio de GitHub (incluida la carpeta oculta `.github`).
2. Entra a la pestaña **Actions**. El workflow "Compilar APK" corre solo con cada subida.
3. Cuando termine, descarga **lanzador-abuela-apk** al final de la ejecución. Es un .zip que contiene `app-debug.apk`.
4. Pasa el APK al celular, ábrelo y acepta "Instalar apps desconocidas".

## Configuración desde el celular

1. Abre **Inicio Fácil** desde el menú de apps. La primera vez se abre la pantalla de ajustes.
2. Pulsa **Usar como pantalla de inicio** y acepta el aviso de Android. Desde ese momento, al encender el celular o pulsar el botón Inicio, aparece esta pantalla.
3. Toca las apps que quieres ver: se marcan con ✅ y salen en el orden en que las marques.
4. Pulsa **Quitar el bloqueo de pantalla** y en Ajustes elige Bloqueo de pantalla → Ninguno (Android no deja que una app lo haga sola).
5. Pulsa **Listo**.

Para volver a los ajustes en cualquier momento: **mantén presionado el recuadro de la hora**.

## Personalizar el código

Todo está en `app/src/main/java/com/abuela/lanzador/Config.kt`:

- `TEMA_OSCURO`: `true` fondo oscuro, `false` fondo claro.
- `CONTACTOS`: quita las `//` de los ejemplos y pon nombre y número. La primera vez que se toque, Android pedirá permiso para llamar.
- `APPS`: apps que salen por defecto antes de configurar desde el celular.

## Actualizar

Instala el APK nuevo encima del anterior; no hace falta desinstalar y se conservan las apps elegidas.
