# Secure Folder Bridge

[![GitHub stars](https://img.shields.io/github/stars/OneUI-Mods/secure-folder-bridge?style=flat-square&color=e0a500)](https://github.com/OneUI-Mods/secure-folder-bridge/stargazers)
[![GitHub release downloads](https://img.shields.io/github/downloads/OneUI-Mods/secure-folder-bridge/total?style=flat-square&color=007ec6)](https://github.com/OneUI-Mods/secure-folder-bridge/releases)
[![GitHub release](https://img.shields.io/github/v/release/OneUI-Mods/secure-folder-bridge?style=flat-square&color=2da44e)](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest)

[日本語](../README.md) · [English](../README.en.md) · [한국어](README.ko.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Русский](README.ru.md) · [Português (Brasil)](README.pt-BR.md) · [Bahasa Indonesia](README.id.md) · [Türkçe](README.tr.md) · Español

La instalación requiere Android 17 (API 37) o posterior.

Aplicación root para dispositivos Galaxy que expone los archivos compartidos de Carpeta segura (Secure Folder) como carpetas normales en los gestores de archivos del perfil principal y del perfil de trabajo. Conecta **Almacenamiento interno / SecureFolder** con el almacenamiento compartido original sin copiar archivos.

## Interfaz y ajustes

Usa componentes Material 3 y sigue el tema claro u oscuro del dispositivo. En dispositivos compatibles con Material 3 Dynamic Color, el interruptor **Material You** (activado por defecto) adapta los colores al fondo de pantalla; si está desactivado o no es compatible, usa el tema azul estándar.

La tarjeta superior muestra el estado de conexión y el modo de lectura/escritura, y cada tarjeta de perfil permite copiar su ruta. Mientras está conectado, el destino, el modo de acceso y el comportamiento de bloqueo quedan fijados; los detalles de error se muestran en otra tarjeta.

Selecciona **Licencias de código abierto** en el menú superior derecho para buscar, leer y copiar el texto completo de las licencias de la app y sus bibliotecas.

## Idiomas compatibles

La interfaz admite **12 idiomas** (los 10 idiomas habituales más alemán y francés):

- English (`en`), 日本語 (`ja`), 한국어 (`ko`), 简体中文 (`zh-CN`), 繁體中文 (`zh-TW`), Русский (`ru`), Português (Brasil) (`pt-BR`), Bahasa Indonesia (`id`), Türkçe (`tr`), Español (`es`), Deutsch (`de`) y Français (`fr`).

Por defecto sigue el idioma del dispositivo. Elige **Idioma** en el menú superior derecho —o ve a **Ajustes → Aplicaciones → Secure Folder Bridge → Idioma**— para cambiar solo el idioma de esta aplicación.

## Uso

1. Instala la app desde [OneUI Mods Manager](https://github.com/OneUI-Mods/OneUIModsManager) o [GitHub Releases](https://github.com/OneUI-Mods/secure-folder-bridge/releases/latest) y concédele acceso root en KernelSU.
2. Activa **Conectar carpeta**. Si Carpeta segura necesita desbloquearse, el puente espera sin abrir la pantalla de desbloqueo por defecto; toca la notificación de espera o abre Carpeta segura directamente para completar la conexión.
3. Abre **Almacenamiento interno / SecureFolder** en Mis archivos de Samsung u otro gestor de archivos.

Puedes añadir el mosaico **Puente de carpeta** desde el editor de Ajustes rápidos para conectar, cancelar o desconectar con un toque. Pulsa **Permitir notificaciones** para recibir avisos de desbloqueo en conexiones automáticas o desde el mosaico.

## Comportamiento de bloqueo y conexión automática

**Por defecto, las apps con acceso al almacenamiento compartido pueden seguir abriendo los archivos originales después de apagar la pantalla o volver a bloquear el teléfono o Carpeta segura.** Desconecta para detener el acceso compartido.

- **Conexión rápida (activada por defecto)**: tras desbloquear Carpeta segura una vez después de reiniciar, permite reconectar al instante mientras su almacenamiento siga descifrado, incluso si vuelve a bloquearse. Desactívala para desconectar al bloquear Carpeta segura.
- **Mantener conexión con pantalla apagada (activada por defecto)**: mantiene el acceso compartido con la pantalla apagada o bloqueada y reduce la frecuencia de sondeo en segundo plano para ahorrar batería en reposo. Desactiva esta opción y Conexión rápida para recuperar el comportamiento estricto.
- **Confirmar antes de conectar (desactivada por defecto)**: muestra un diálogo de confirmación al conectar desde la app (el mosaico siempre conecta con un toque).
- **Abrir pantalla de desbloqueo automáticamente (desactivada por defecto)**: abre la pantalla de desbloqueo de Carpeta segura solo cuando es necesario para conexiones iniciadas desde la app o el mosaico.
- **Conectar al iniciar (activada por defecto)**: intenta conectar una vez tras el primer desbloqueo del dispositivo y espera con notificación si hace falta.

## Destinos y acceso a archivos

**Mostrar en perfil de trabajo** está activado por defecto y expone `SecureFolder` en el almacenamiento interno del usuario principal (0) y del perfil de trabajo (10), ambos conectados a los mismos archivos originales. Sin perfil de trabajo, solo opera el perfil principal.

El modo predeterminado es **lectura y escritura**; los cambios afectan directamente a los originales dentro de Carpeta segura. Activa **Solo lectura** antes de conectar si deseas impedir modificaciones.

## Alcance compatible

- APK exclusivo para `arm64-v8a`; tanto `minSdk` como `targetSdk` son 37.
- La compilación de lanzamiento aplica reducción de código y recursos con R8 e incluye solo los 12 idiomas anteriores.
- Requiere KernelSU con root y acceso al mount namespace global.
- Orientado a dispositivos Galaxy donde Carpeta segura se ejecuta como usuario 150 (probado en Galaxy S26 Ultra / Android 17).
- Solo se conecta el almacenamiento compartido (fotos, Downloads, etc.), excluyendo datos internos privados de apps. Rutas: `/storage/emulated/0/SecureFolder` y `/storage/emulated/10/SecureFolder`.
- El modo de solo lectura utiliza las API detached-mount de Linux; si faltan, falla explícitamente sin recurrir silenciosamente a lectura/escritura.

Mientras está conectado, las apps con acceso al almacenamiento compartido en los perfiles activos pueden ver estos archivos. Desconectar bloquea nuevos accesos sin borrar archivos ya abiertos, miniaturas ni copias. No modifica credenciales, bloqueo de pantalla, cifrado, propiedad de archivos originales ni políticas SELinux.

## Verificación y licencia

Consulta la [documentación de desarrollo](development.md) y el [entorno de compilación](build-environment.md) para código fuente, compilación y alcance de pruebas.

Distribuido bajo la [MIT License](../LICENSE). Consulta [NOTICE](../NOTICE) para más detalles sobre las dependencias.

## Apoya el desarrollo

Si este proyecto te resulta útil, puedes apoyar mi trabajo a través de [GitHub Sponsors](https://github.com/sponsors/ryuya0124).

[![Apoya el desarrollo](https://img.shields.io/badge/Sponsor-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/ryuya0124)
