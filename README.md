# Inicio Fácil – lanzador para personas mayores

Pantalla de inicio de Android con:

- Hora enorme, día de la semana y fecha completa en español.
- Batería con porcentaje, barra de color y aviso: **Cargando**, **Batería llena**, **Batería baja: ponga el cargador** o **Sin cargador**.
- Botones grandes de 2 columnas con el icono real de cada app y el nombre en letra gruesa.
- Linterna con un solo toque.
- Llamada directa a familiares (se configuran en `Config.kt`).
- Botón "Todas las apps" con una lista grande por si hace falta abrir otra cosa.

Pensado para un Redmi 15C (Android 14 / HyperOS), pero funciona en cualquier Android 8 o superior.

## Cómo obtener el APK con GitHub Actions

1. Crea un repositorio nuevo en GitHub y sube **todo el contenido de esta carpeta** (incluida la carpeta oculta `.github`).
2. Entra a la pestaña **Actions**. El workflow "Compilar APK" corre solo con cada subida; también puedes lanzarlo con **Run workflow**.
3. Cuando termine (unos 4–6 minutos), abre la ejecución y descarga **lanzador-abuela-apk** al final de la página. Es un .zip que contiene `app-debug.apk`.
4. Pasa el APK al celular, ábrelo y acepta "Instalar apps desconocidas" para el explorador de archivos.
5. Pulsa el botón **Inicio** del celular, elige **Inicio Fácil** y marca **Siempre**.
   Si no pregunta: Ajustes → Aplicaciones → Aplicaciones predeterminadas → Pantalla de inicio → Inicio Fácil.

## Personalizar

Todo está en `app/src/main/java/com/abuela/lanzador/Config.kt`:

- `TEMA_OSCURO`: `true` fondo oscuro, `false` fondo claro.
- `CONTACTOS`: quita las `//` de los ejemplos y pon nombre y número. La primera vez que se toque, Android pedirá permiso para llamar.
- `APPS`: lista de apps que salen como botones. Solo aparecen las que estén instaladas.

Edita el archivo en GitHub (icono del lápiz), guarda, y el APK se recompila solo.

## Si ya instalaste una versión y quieres actualizar

Instala el APK nuevo encima; no hace falta desinstalar.
