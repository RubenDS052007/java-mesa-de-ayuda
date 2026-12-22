# Mesa de ayuda · Media

Registra solicitudes de soporte con un número, fecha, título y prioridad. Permite listar y filtrar tickets por estado. El flujo es **ABIERTO → EN_PROGRESO → RESUELTO**, sin saltos.

**Ejecutar desde la raíz:** `java MesaDeAyuda.java`

**Demo:** usa `1` para crear «Impresora sin conexión» con prioridad `ALTA`. Usa `4`, escribe el número asignado y elige `EN_PROGRESO`. Sal con `0` y vuelve a ejecutar el programa: el ticket debe seguir apareciendo al listar con `2`.

Guarda datos en `tickets.tsv` en el directorio desde donde se ejecuta. Para usar otro archivo, pasa su ruta como argumento. El archivo de datos está excluido de Git. La aplicación está pensada para una sola sesión a la vez y no requiere base de datos.

Proyecto de aprendizaje con asistencia de IA y datos ficticios. Requiere JDK 21 o posterior y no usa dependencias externas.

## Pruebas

```text
javac -encoding UTF-8 -d out MesaDeAyuda.java pruebas/Pruebas.java
java -cp out Pruebas
```
