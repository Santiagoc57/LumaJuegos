# Luma Juegos

Reúne tus juegos, consolas y sesiones de juego.

**[Cómo empezar](#instalar)** · [English](../README.md) · [Contacto](https://github.com/Santiagoc57/LumaJuegos/issues/new?title=Contacto%20%7C%20Luma%20Juegos) · [![CI](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml/badge.svg)](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml)

**Primera prueba.** Conecta IGDB, busca un juego y elige la consola. Márcalo como juego en curso y revisa la biblioteca antes de importar una colección entera.

<img src="assets/social-preview.png" width="480" alt="Luma Juegos · Android · Game library">

## Instalar

Necesitas Android 8 o posterior, conexión para consultar el catálogo y tus propias credenciales. La interfaz está en español.

1. En [GitHub Actions](https://github.com/Santiagoc57/LumaJuegos/actions/workflows/build.yml) abre una compilación exitosa. Con la sesión iniciada, descarga el artefacto `LumaJuegos-APK` si sigue disponible.
2. Descomprime el archivo e instala el APK en un dispositivo de prueba. Si el artefacto caducó, puedes compilar desde el código.

## Tu primer juego

1. En **Ajustes → Base de juegos (IGDB)** introduce el identificador y el secreto de cliente de Twitch para [IGDB](https://www.igdb.com/). Pulsa **Guardar y probar**.
2. Busca un título, elige la consola y registra el estado. Puedes anotar horas, puntuación, formato y préstamos.
3. Abre la biblioteca y filtra por estado. Si la búsqueda falla, vuelve a probar la conexión con IGDB.

## Datos y copias

La biblioteca se guarda en el teléfono. Usa **Guardar copia** antes de cambiar de equipo y **Restaurar** para recuperarla. Configura las credenciales por separado. La importación por foto envía la imagen seleccionada a OpenAI para identificar juegos. Confirma la lista antes de añadirlos. El análisis y los resúmenes con IA pueden generar costes.

## Compilar y probar

Usa JDK 21, Gradle 8.7 y Android SDK 34 desde la raíz del proyecto.

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

El APK de prueba queda en `app/build/outputs/apk/debug/app-debug.apk`. El flujo de Actions usa una firma de depuración si falta la clave de publicación.

## Contacto y colaboración

¿Te interesa Luma Juegos o quieres colaborar? [No dudes en contactarme por GitHub](https://github.com/Santiagoc57/LumaJuegos/issues/new?title=Contacto%20%7C%20Luma%20Juegos).

[Reporta un error](https://github.com/Santiagoc57/LumaJuegos/issues/new?template=bug.md) o [propón una mejora](https://github.com/Santiagoc57/LumaJuegos/issues/new?template=feature.md). Para empezar, prueba la guía y envía una corrección con el paso que te generó dudas.

Los reportes son públicos. Omite datos personales y credenciales. Si te resultó útil, puedes dejar una estrella o [ver mis otros proyectos](https://github.com/Santiagoc57?tab=repositories).
