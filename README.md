# Macropad Maker

<p align="center">
  <img src="docs/images/banner.png" alt="Macropad Maker" width="850">
</p>

<p align="center">
  **Diseña, personaliza y genera tu propio macropad.**
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/JavaScript-F7DF1E?style=for-the-badge&logo=javascript&logoColor=black" alt="JavaScript">
  <img src="https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="SQLite">
  <img src="https://img.shields.io/badge/License-TBD-lightgrey?style=for-the-badge" alt="License">
</p>

---

## Sobre el proyecto

**Macropad Maker** es un proyecto orientado al diseño y personalización de macropads: pequeños teclados programables que permiten ejecutar acciones y automatizar tareas mediante teclas configurables.

El objetivo es ofrecer una herramienta que facilite la creación y personalización de macropads, desde la configuración de sus elementos hasta la generación de archivos para su fabricación.

## Galería

Aquí se mostrarán algunas capturas de la aplicación.

<p align="center">
  <img src="docs/images/main-interface.png" alt="Interfaz principal" width="800">
  <br>
  <em>Interfaz principal de Macropad Maker</em>
</p>

<p align="center">
  <img src="docs/images/editor.png" alt="Editor de macropads" width="800">
  <br>
  <em>Editor y configuración del macropad</em>
</p>

<p align="center">
  <img src="docs/images/preview-3d.png" alt="Vista previa 3D" width="800">
  <br>
  <em>Vista previa del diseño</em>
</p>

> Las imágenes son espacios reservados. Añade las capturas reales en `docs/images/` utilizando esos nombres.

## Funcionalidades

Entre los componentes y capacidades del proyecto se encuentran:

- **Diseño de macropads:** configuración de la estructura y distribución de las teclas.
- **Personalización:** adaptación de los diseños a diferentes necesidades.
- **Generación STL:** servicio dedicado a la generación de modelos STL.
- **Interfaz web:** acceso a las herramientas del proyecto desde el navegador.
- **Persistencia de datos:** almacenamiento mediante SQLite.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java | Lógica principal de la aplicación |
| JavaScript | Interactividad de la interfaz |
| HTML5 | Estructura de la aplicación web |
| CSS3 | Diseño y estilos |
| SQLite | Base de datos |
| Maven | Gestión y construcción del proyecto |

## Estructura del proyecto

```text
Macropad-Maker/
│
├── db/
│   └── schema.sql
│
├── lib/
│   └── sqlite-jdbc-3.53.4.0.jar
│
├── public/
│   ├── css/
│   ├── js/
│   └── index.html
│
├── src/
│   └── com/
│       ├── dao/
│       ├── enums/
│       ├── model/
│       └── service/
│
├── docs/
│   └── images/
│
├── pom.xml
├── .gitignore
└── README.md
```

## Requisitos

Para trabajar con el proyecto necesitarás:

- Java JDK.
- Apache Maven.
- Git.
- Un navegador web moderno.

## Instalación

### 1. Clonar el repositorio

```bash
git clone https://github.com/S007mason/Macropad-Maker.git
```

### 2. Entrar en el directorio

```bash
cd Macropad-Maker
```

### 3. Construir el proyecto

```bash
mvn clean package
```

### 4. Ejecutar la aplicación

Abre el proyecto desde tu IDE compatible con Java y configura la ejecución de la clase principal:

```text
src/com/Main.java
```

La configuración concreta de ejecución y acceso a la interfaz puede depender del entorno local.

## Generación de modelos

El proyecto incorpora `StlGeneratorService`, un servicio destinado a la generación de modelos STL.

Los archivos STL permiten llevar los diseños a herramientas de laminado e impresión 3D para fabricar físicamente las piezas del macropad.

## Estado del proyecto

Macropad Maker se encuentra en desarrollo. Su objetivo es seguir ampliando las posibilidades de diseño, personalización y fabricación de macropads.

## Contribuciones

Las sugerencias, propuestas de mejora y contribuciones son bienvenidas.

Si quieres colaborar:

1. Haz un fork del repositorio.
2. Crea una rama para tu modificación.
3. Realiza los cambios.
4. Abre un Pull Request explicando tu aportación.

## Autor

**S007mason**

GitHub: [@S007mason](https://github.com/S007mason)

---

<p align="center">
  **Macropad Maker**
  <br>
  Diseña. Personaliza. Construye.
</p>