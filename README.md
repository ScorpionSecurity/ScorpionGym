# 🏋️ Scorpion Gym — Control de gimnasio y membresías (Java + MySQL)

Sistema de escritorio para gimnasios: control de acceso de socios con semáforo de membresía, cobro de inscripciones y renovaciones con recibo, planes, venta de productos, corte de caja y reportes de membresías por vencer. Hecho en **Java Swing (NetBeans)** con **MySQL**.

> Desarrollado por **Scorpion Security** — San Juan del Río, Querétaro.
> ¿Tienes un gimnasio? Lo instalamos y adaptamos a tu medida. 👉 [Contáctanos](#-scorpion-security--trabajos-a-la-medida)

<p align="center">
  <img src="docs/capturas/02_acceso_1001.png" alt="Recepción y control de acceso" width="48%">
  <img src="docs/capturas/03_cobrar_membresia.png" alt="Cobrar membresía" width="48%">
</p>
<p align="center">
  <img src="docs/capturas/07_socios.png" alt="Socios" width="48%">
  <img src="docs/capturas/15_rep_porvencer.png" alt="Membresías por vencer" width="48%">
</p>

---

## ✨ Funciones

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

## 🧰 Requisitos

- JDK 17 o superior
- Apache NetBeans (proyecto Ant)
- MySQL 8 o superior
- MySQL Connector/J 9.0.0 (incluido en `lib/`)

## 🚀 Instalación

1. Importa `database/scorpion_gym.sql` en MySQL (crea la base `scorpion_gym` con datos de ejemplo).
2. Edita `db.properties` con tu contraseña de MySQL (déjala vacía si no tienes).
3. Abre la carpeta en NetBeans y ejecuta con **F6**.

**Usuarios de ejemplo:** `admin / admin123` (Administrador) y `recepcion / recepcion123` (Recepcionista). Cámbialos en *Mi perfil*.

Instrucciones completas en [LEEME.txt](LEEME.txt).

---

## 🦂 Scorpion Security — Trabajos a la medida

En **Scorpion Security** desarrollamos soluciones tecnológicas para negocios, escuelas y emprendedores:

- 💻 **Sistemas a la medida**: punto de venta para tiendas, farmacias y gimnasios, inventario, cobranza y más (Java, Python, MySQL).
- 📱 **Aplicaciones Android** para tu negocio.
- 🌐 **Proyectos IoT** con ESP32 y Arduino: monitoreo, sensores, domótica y Home Assistant.
- 🤖 **Inteligencia artificial y visión por computadora** (YOLO, OpenCV, TinyML).
- 🛠️ **Soporte técnico** a computadoras y laptops.
- 🎓 **Cursos y asesorías** de programación, IoT e IA.

📍 San Juan del Río, Querétaro (Zona Oriente)
▶️ YouTube: [@AprendamosconScorpionSecurity](https://www.youtube.com/@AprendamosconScorpionSecurity)
🎵 TikTok / Instagram: **@scorpionmarcosanchez**
📂 Más proyectos: [github.com/ScorpionSecurity](https://github.com/ScorpionSecurity)

**¿Quieres este sistema instalado en tu negocio o uno personalizado? Escríbenos por cualquiera de nuestras redes y cotizamos tu proyecto.**

---

<sub>© Scorpion Security — Marco Sánchez. El código se comparte como muestra de portafolio.</sub>
