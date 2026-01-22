# Guía de Instalación - Plugin GeneXus para Jenkins

## Información del Plugin

| Campo | Valor |
|-------|-------|
| **Nombre** | GeneXus Plugin |
| **Versión** | 1.0 |
| **Compatibilidad** | Jenkins 2.414.3+, JDK 21+ |
| **Archivo** | `genexus18.hpi` |
| **Desarrollador** | Juan Luis Lozada Cedillo (jlozada) |
| **Actualizado para** | GeneXus 18 Update 14 |

---

## Requisitos Previos

### Sistema

- **Jenkins**: Versión 2.414.3 o superior
- **Java**: JDK 21 o superior
- **Sistema Operativo**: Windows (recomendado), Linux, macOS
- **GeneXus**: Versión 18 Update 14 o superior (soporta también GeneXus 17, 16, 15, Evolution 3, 2, 1)
- **MSBuild**: .NET Framework 4.8+ o .NET Core 3.1+

### Dependencias de Jenkins

El plugin requiere los siguientes plugins de Jenkins (se instalan automáticamente):

- Credentials Plugin (2.6.1+)
- Workflow SCM Step Plugin (2.13+)
- MSBuild Plugin (1.29+)

---

## Instalación

### Método 1: Instalación desde Archivo HPI

1. **Acceder a Jenkins**
   - Abrir Jenkins en el navegador web
   - Iniciar sesión como administrador

2. **Navegar a la Gestión de Plugins**
   ```
   Jenkins → Administrar Jenkins → Administrar Plugins
   ```

3. **Subir el Plugin**
   - Hacer clic en la pestaña **"Avanzado"**
   - En la sección **"Subir Plugin"**, hacer clic en **"Elegir archivo"**
   - Seleccionar el archivo `genexus18.hpi`
   - Hacer clic en **"Subir"**

4. **Confirmar Instalación**
   - Jenkins mostrará una página de confirmación
   - Hacer clic en **"Instalar plugin"**
   - Esperar a que se complete la instalación

5. **Reiniciar Jenkins**
   - Se recomienda reiniciar Jenkins después de la instalación
   - Hacer clic en **"Reiniciar Jenkins cuando no haya trabajos en ejecución"**

### Método 2: Instalación vía Línea de Comandos

```bash
# Copiar el archivo HPI al directorio de plugins de Jenkins
cp genexus18.hpi /var/jenkins_home/plugins/

# En Windows
copy genexus18.hpi "C:\Program Files\Jenkins\plugins\"

# Reiniciar Jenkins
sudo systemctl restart jenkins

# En Windows (si Jenkins está como servicio)
net stop jenkins
net start jenkins
```

---

## Configuración Inicial

### 1. Configurar Instalaciones de GeneXus

1. **Acceder a la Configuración Global**
   ```
   Jenkins → Administrar Jenkins → Configurar el Sistema
   ```

2. **Configurar Instalaciones de GeneXus**
   - Buscar la sección **"GeneXus Installations"**
   - Hacer clic en **"Añadir GeneXus"** para agregar cada instalación
   - **IMPORTANTE**: El plugin NO crea instalaciones automáticamente. Configure solo las que necesite.

3. **Campos a Configurar**

   | Campo | Descripción | Ejemplo |
   |-------|-------------|---------|
   | **Name** | Nombre identificativo | `GeneXus 18` |
   | **GeneXus Installation Directory** | Ruta de instalación | `C:\Program Files (x86)\GeneXus\GeneXus18` |
   | **Version/Update** | Versión de GeneXus | `Update 14` |
   | **MSBuild Installation** | Instalación de MSBuild | `MSBUILD 2019` |

4. **Ejemplo de Configuración para GeneXus 18**
   - **Name**: `GeneXus 18`
   - **GeneXus Installation Directory**: `C:\Program Files (x86)\GeneXus\GeneXus18`
   - **Version/Update**: `Update 14`
   - **MSBuild Installation**: `MSBUILD 2019` (o el que tenga configurado)

5. **Guardar Configuración**
   - Hacer clic en **"Guardar"** al final de la página

### 2. Configurar MSBuild (si no está configurado)

1. En la misma página **"Configurar el Sistema"**
2. Buscar la sección **"MSBuild"**
3. Hacer clic en **"Añadir MSBuild"**
4. Configurar:
   - **Name**: `MSBUILD 2019`
   - **MSBuild Installation Directory**: `C:\Program Files (x86)\Microsoft Visual Studio\2019\Community\MSBuild\Current\Bin`
5. Hacer clic en **"Guardar"**

### 3. Configurar Credenciales para GeneXus Server

1. **Crear Credenciales**
   ```
   Jenkins → Administrar Jenkins → Administrar Credenciales
   ```

2. **Añadir Credencial**
   - Hacer clic en **"Sistema"** → **"Credenciales globales (sin restricción)"**
   - Hacer clic en **"Añadir Credenciales"**
   - Seleccionar tipo: **"Nombre de usuario con contraseña"**

3. **Configurar Campos**
   - **Usuario**: Usuario de GeneXus Server
   - **Contraseña**: Contraseña de GeneXus Server
   - **ID**: `gxserver-credentials` (recomendado)
   - **Descripción**: `Credenciales GeneXus Server`

---

## Configuración de Proyectos

### Proyecto con SCM de GeneXus Server

1. **Crear Nuevo Proyecto**
   - Hacer clic en **"Nueva Tarea"**
   - Seleccionar **"Proyecto de estilo libre"**
   - Ingresar nombre del proyecto

2. **Configurar SCM**
   - En **"Administración de código fuente"**, seleccionar **"GeneXus Server"**
   - Configurar los campos:

   | Campo | Descripción | Ejemplo |
   |-------|-------------|---------|
   | **Server URL** | URL del servidor | `http://gxserver:8080/GeneXusServer` |
   | **Credentials** | Credenciales | `gxserver-credentials` |
   | **Knowledge Base Name** | Nombre de la KB | `MyApplication` |
   | **Version** | Versión a usar | `Trunk` o rama |
   | **GeneXus Installation** | Instalación a usar | `GeneXus 18` |

3. **Guardar Configuración**
   - Hacer clic en **"Guardar"**

### Pipeline Configuration (Jenkinsfile)

```groovy
pipeline {
    agent any

    stages {
        stage('Checkout') {
            steps {
                checkout scm: [
                    $class: 'GXServerSCM',
                    serverUrl: 'http://gxserver:8080/GeneXusServer',
                    credentialsId: 'gxserver-credentials',
                    kbName: 'MyApplication',
                    kbVersion: 'Trunk'
                ]
            }
        }

        stage('Build') {
            steps {
                bat 'msbuild MyApplication.sln /p:Configuration=Release'
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'build/**/*', fingerprint: true
        }
    }
}
```

---

## Verificación de la Instalación

### 1. Verificar Plugin Instalado

```
Jenkins → Administrar Jenkins → Administrar Plugins → Instalados
```

Buscar **"GeneXus Plugin"** en la lista.

### 2. Verificar Configuración Global

```
Jenkins → Administrar Jenkins → Configurar el Sistema
```

Confirmar que aparece la sección **"GeneXus Installations"**.

### 3. Prueba de Conexión

1. Crear un proyecto de prueba
2. Configurar SCM con GeneXus Server
3. Ejecutar **"Construir ahora"**
4. Revisar la salida de consola para verificar errores

---

## Solución de Problemas

### Problemas Comunes

#### Plugin no aparece después de la instalación

**Solución:**
- Verificar que Jenkins se reinició correctamente
- Revisar logs de Jenkins: `Jenkins → Administrar Jenkins → Log del Sistema`
- Verificar que el archivo HPI no esté corrupto

#### Error "GeneXus installation not found"

**Solución:**
- Verificar la ruta de instalación de GeneXus
- Confirmar que los ejecutables existen en la ruta especificada
- Verificar permisos de lectura en el directorio

#### Error de conexión con GeneXus Server

**Solución:**
- Verificar URL del servidor
- Comprobar credenciales
- Verificar conectividad de red
- Revisar logs del servidor GeneXus

#### Errores de MSBuild

**Solución:**
- Verificar instalación de MSBuild
- Confirmar compatibilidad de versiones
- Revisar argumentos de MSBuild
- Verificar variables de entorno

### Habilitar Logs de Depuración

```
Jenkins → Administrar Jenkins → Log del Sistema → Nuevo Registrador de Log
```

Añadir los siguientes loggers con nivel `FINE`:
- `org.jenkinsci.plugins.genexus18`
- `org.jenkinsci.plugins.genexus18.scm`

---

## Actualización del Plugin

### Actualización Manual

1. Descargar la nueva versión del plugin
2. Desinstalar la versión anterior:
   ```
   Jenkins → Administrar Plugins → Instalados → GeneXus Plugin → Desinstalar
   ```
3. Reiniciar Jenkins
4. Instalar la nueva versión siguiendo los pasos de instalación

### Backup de Configuración

Antes de actualizar, respaldar:
- Configuración global de Jenkins
- Configuración de proyectos
- Credenciales

```bash
# Backup de configuración
tar -czf jenkins-config-backup.tar.gz $JENKINS_HOME/config.xml $JENKINS_HOME/jobs/
```

---

## Soporte y Contacto

### Documentación Adicional

- [Wiki Jenkins GeneXus Plugin](https://wiki.jenkins.io/display/JENKINS/GeneXus+Plugin)
- [Documentación GeneXus](https://wiki.genexus.com)
- [Jenkins Documentation](https://www.jenkins.io/doc/)

### Reporte de Problemas

Para reportar bugs o solicitar funcionalidades:

1. Crear un issue en GitHub
2. Incluir logs relevantes
3. Especificar versiones de Jenkins, GeneXus y plugin

---

## Versiones Soportadas

### Versiones de GeneXus Soportadas

- **GeneXus 18** (recomendado, Update 14+)
- **GeneXus 17**
- **GeneXus 16**
- **GeneXus 15**
- **Evolution 3**
- **Evolution 2**
- **Evolution 1**

### Versiones de Update Disponibles

Al configurar una instalación de GeneXus, las siguientes versiones de Update están disponibles:

- Update 15
- Update 14 (recomendado)
- Update 13
- Update 12
- Update 11
- Update 10
- Update 9
- Update 8
- Update 7
- Update 6
- Update 5
- Update 4
- Update 3
- Update 2
- Update 1
- Other (para versiones personalizadas)

---

## Información de Desarrollo

### Construir el Plugin

```bash
# Clonar el repositorio
git clone https://github.com/jenkinsci/genexus-plugin.git
cd genexus-plugin

# Construir el plugin
mvn clean package

# El archivo HPI se generará en target/genexus18.hpi
```

### Ejecutar Tests

```bash
mvn test
```

---

## Licencia

Este proyecto está licenciado bajo la Licencia MIT - ver el archivo [LICENSE.txt](LICENSE.txt) para detalles.

---

**Versión del documento:** 1.0
**Fecha:** Enero 2026
**Compatible con:** GeneXus 18 Update 14+, GeneXus 17, 16, 15, Evolution 3, 2, 1 | Jenkins 2.414.3+ | JDK 21+
**Desarrollador:** Juan Luis Lozada Cedillo (jlozada)
