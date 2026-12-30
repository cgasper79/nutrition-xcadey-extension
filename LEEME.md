# Nutrición para XCADEY Alpha 800

## Generar el APK en GitHub
1. Crea un repositorio y sube el contenido de este ZIP (descomprimido) a la raíz.
2. Comprueba que existe `.github/workflows/apk.yml`. Si no se subió (carpeta oculta), créalo con "Add file > Create new file".
3. Pestaña Actions > APK > Run workflow.
4. Al terminar, descarga el artefacto `nutricion-apk` y descomprímelo.

`debug.keystore` es una clave de pruebas, para que las actualizaciones se instalen encima. No la uses para distribuir la app.

## Instalar en el Alpha 800
1. `adb install -r <archivo>.apk`
2. Extensiones > Extensiones de ruta: activa "Nutrición" y concede datos en vivo, avisos y accesos rápidos.
3. Añade el campo "Nutrición" a una página de datos, y "+1 Gel" y "+1 Bidón" a los accesos rápidos.
