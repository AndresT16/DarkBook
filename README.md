# DarkBook

Proyecto Android mínimo para un reproductor local de audiolibros con interfaz oscura.

## Compilar sin Android Studio

1. Crea un repositorio nuevo en GitHub, por ejemplo `DarkBook`.
2. Descomprime este ZIP y sube **el contenido** al repositorio (incluida la carpeta `.github`).
3. Abre la pestaña **Actions** del repositorio.
4. Ejecuta **Build DarkBook APK** con `Run workflow` (o espera a que termine el flujo tras subir los archivos).
5. Abre la ejecución completada, baja hasta **Artifacts** y descarga `DarkBook-debug-apk`.
6. Descomprime el artifact ZIP: dentro estará `app-debug.apk`.
7. Pasa el APK al Galaxy A34, ábrelo e instala.

## Uso

- Pulsa **ABRIR AUDIOLIBRO** y elige un archivo de audio o vídeo local.
- Usa −30 s y +30 s para moverte.
- **REANUDAR ÚLTIMO** abre el último archivo y recupera la posición guardada.
- Pulsa **DETENER** para detener la reproducción.

## Nota importante sobre el cierre desde Recientes

El servicio está configurado para detenerse cuando Android llama a `onTaskRemoved`, que suele ocurrir al quitar la tarea de Recientes. Los fabricantes pueden variar el comportamiento del sistema. Prueba el cierre en tu teléfono antes de depender de él.

## Limitaciones de esta primera versión

- Es un prototipo inicial; debe probarse en el dispositivo real.
- El guardado de posición se actualiza aproximadamente cada 3 segundos mientras la pantalla de la app está abierta. Al detener o cerrar Android puede conservar la última posición registrada.
- La selección de archivos puede variar según el proveedor de archivos de Android.
- Para una distribución estable conviene firmar una versión release y probar compatibilidad, notificaciones y restauración de posición.
