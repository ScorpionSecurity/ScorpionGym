# Scorpion Gym · Control de gimnasio y membresías

Sistema de escritorio para gimnasios: control de acceso de socios con semáforo de membresía, cobro de inscripciones y renovaciones con recibo, planes, venta de productos, corte de caja y reportes de membresías por vencer. Hecho en **Java Swing (NetBeans)** con **MySQL**.

<img alt="Java: 17+" src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white"> <img alt="MySQL: 8" src="https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white"> <img alt="NetBeans: Ant" src="https://img.shields.io/badge/NetBeans-Ant-1B6AC6?style=flat-square&logo=apachenetbeanside&logoColor=white"> <img alt="Plataforma: Escritorio" src="https://img.shields.io/badge/Plataforma-Escritorio-555555?style=flat-square">

**Contenido:** [Capturas](#capturas) · [Funciones](#funciones) · [Requisitos](#requisitos) · [Instalación](#instalación) · [Estructura](#estructura) · [Contacto](#scorpion-security)

## Capturas

<table>
<tr><td align="center"><img src="docs/capturas/02_acceso_1001.png" alt="Recepción y control de acceso" width="400"><br>Recepción y control de acceso</td><td align="center"><img src="docs/capturas/07_socios.png" alt="Socios" width="400"><br>Socios</td></tr>
<tr><td align="center"><img src="docs/capturas/03_cobrar_membresia.png" alt="Cobro de membresía" width="400"><br>Cobro de membresía</td><td align="center"><img src="docs/capturas/10_corte.png" alt="Corte de caja" width="400"><br>Corte de caja</td></tr>
<tr><td align="center"><img src="docs/capturas/15_rep_porvencer.png" alt="Membresías por vencer" width="400"><br>Membresías por vencer</td><td align="center"><img src="docs/capturas/04_recibo.png" alt="Recibo" width="180"><br>Recibo</td></tr>
</table>

## Funciones

| Módulo | Qué hace |
|---|---|
| **Recepción** | Número de socio o teléfono + Enter: valida la membresía (🟢 vigente, 🟡 por vencer, 🔴 vencida) y registra la asistencia. |
| **Socios** | Datos de contacto, contacto de emergencia y notas; filtro por estado. |
| **Cobrar membresía** | Inscripción o renovación (si está vigente, empieza al día siguiente del vencimiento), precio editable, recibo impreso e historial. |
| **Planes** | Visita, semana, mes, trimestre, anualidad… con días y precio. |
| **Venta de productos** | Agua, suplementos, etc., con ticket y control de existencias. |
| **Corte de caja** | Membresías y productos por forma de pago. |
| **Reportes** | Pagos, por vencer, vencidas, asistencias, ventas y stock bajo; exportación a CSV (Excel). |
| **Usuarios** | Roles *Administrador* y *Recepcionista*, contraseñas cifradas (PBKDF2). |

Todas las pantallas se editan de forma **visual** en el diseñador de NetBeans (pestaña *Design*), sin tocar código.

## Requisitos

- JDK 17 o superior
- Apache NetBeans (proyecto Ant)
- MySQL 8 o superior
- MySQL Connector/J 9.0.0 (incluido en `lib/`)

## Instalación

1. Importa `database/scorpion_gym.sql` en MySQL (crea la base `scorpion_gym` con datos de ejemplo).
2. Edita `db.properties` con tu contraseña de MySQL (déjala vacía si no tienes).
3. Abre la carpeta en NetBeans y ejecuta con **F6**.

**Usuarios de ejemplo:** `admin / admin123` (Administrador) y `recepcion / recepcion123` (Recepcionista). Cámbialos en *Mi perfil*.

Instrucciones completas en [LEEME.txt](LEEME.txt).

## Estructura

```
src/
├── Main/          Punto de entrada
├── Controllers/   Lógica de cada pantalla
├── Models/        Acceso a datos y transacciones
├── Views/         Pantallas (.form editables en NetBeans)
├── Utils/         Tema visual, validaciones, dinero y configuración
└── Images/        Logotipos e íconos
database/          scorpion_gym.sql: estructura y datos de ejemplo
docs/capturas/     Imágenes de este README
lib/               MySQL Connector/J
db.properties      Conexión a MySQL
```

> Las cuentas y los datos incluidos son de ejemplo. Cambia las contraseñas antes de usar el sistema en un negocio real.

## Scorpion Security

Desarrollamos sistemas a la medida, apps Android, proyectos IoT e inteligencia artificial, y damos soporte técnico, cursos y asesorías. San Juan del Río, Querétaro (Zona Oriente).

**¿Quieres este sistema en tu negocio, o uno personalizado?** Escríbenos y lo cotizamos.

[WhatsApp](https://wa.me/524271221183) · [YouTube](https://www.youtube.com/@AprendamosconScorpionSecurity) · [TikTok](https://www.tiktok.com/@scorpionmarcosanchez) · [Instagram](https://www.instagram.com/scorpion_marco_sanchez)

Más proyectos en [github.com/ScorpionSecurity](https://github.com/ScorpionSecurity).

---

<sub>© Scorpion Security, Marco Sánchez. El código se comparte como muestra de portafolio.</sub>
