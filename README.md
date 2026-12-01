# Escáner PDF

Aplicación Android gratuita y sin publicidad para digitalizar documentos, convertirlos en PDF y localizar su contenido mediante OCR. Los documentos se procesan y almacenan en el dispositivo.

## Funciones
- Escaneo multipágina con detección de bordes y corrección de perspectiva.
- Rotación, filtros e importación de imágenes desde la galería.
- Creación, organización y vista previa de documentos PDF con zoom de hasta el 1000 % en escaneos y documentos guardados.
- Unión de varios PDF y división de documentos por bloques de páginas, sin modificar los originales.
- Renombrar, eliminar, compartir e imprimir documentos.
- OCR para reconocer texto y permitir búsquedas por contenido.
- Tema claro y oscuro.

## Requisitos
- Android 10 (API 29) o posterior.
- Algunas funciones utilizan componentes de Google ML Kit/Google Play Services.

## Privacidad
Los documentos y datos OCR se guardan en el almacenamiento privado de la aplicación. No se necesita cuenta ni servidor propio. Al desinstalar, Android elimina los datos locales; exporta los documentos que quieras conservar.

## Descargar
Versión estable: **1.2.3**. [Descargar desde GitHub Releases](https://github.com/rubenseglop/EscanerPDF/releases).

## Actualizaciones
La aplicación comprueba GitHub Releases al abrirse. Si hay una versión posterior, permite descargar el APK y abrir el instalador de Android. La instalación siempre requiere confirmación del usuario.

Los cambios en main activan GitHub Actions para compilar y publicar la APK firmada. Incrementa versionCode y versionName en app/build.gradle.kts para cada lanzamiento.

## Firma de publicación
Las nueve aplicaciones Android utilizan el mismo certificado de publicación estable. La clave privada no se guarda en el repositorio: GitHub Actions la recibe mediante los secretos SIGNING_KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS y KEY_PASSWORD. No publiques estos valores ni el keystore. Conserva una copia privada de seguridad de la clave maestra; cambiarla impediría actualizar las instalaciones actuales.

## Compilar
Con JDK 17, Android SDK y Gradle:

~~~bash
gradle :app:assembleDebug
~~~

APK de depuración: app/build/outputs/apk/debug/app-debug.apk.

## Licencia

Este proyecto se distribuye bajo la **Apache License 2.0**. Consulta el archivo [LICENSE](LICENSE) para ver el texto completo.

Copyright 2026 rubenseglop.
