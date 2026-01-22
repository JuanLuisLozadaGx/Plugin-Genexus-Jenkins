# GeneXus Plugin for Jenkins

[![Jenkins Plugin](https://img.shields.io/badge/Jenkins-2.414.3+-blue.svg)](https://www.jenkins.io)
[![Java](https://img.shields.io/badge/Java-21+-orange.svg)](https://www.oracle.com/java/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE.txt)

Enhanced Jenkins plugin for GeneXus development with comprehensive support for Knowledge Base management, SCM integration, and build automation.

## Features

- **GeneXus Installation Management**: Configure and manage multiple GeneXus installations (GeneXus 18, 17, 16, 15, and Evolution 3, 2, 1)
- **GeneXus Server SCM**: Full integration with GeneXus Server for source control operations
  - Checkout knowledge bases from GeneXus Server
  - Poll for changes
  - Update existing working copies
  - Automatic changelog generation
- **Build Support**: Compile GeneXus Knowledge Bases using MSBuild integration
- **Flexible Configuration**: Support for custom paths and multiple MSBuild installations

## Requirements

- **Jenkins**: Version 2.414.3 or higher
- **Java**: JDK 21 or higher
- **Operating System**: Windows (recommended), Linux, macOS
- **GeneXus**: Version 18 Update 14 or higher (also supports GeneXus 17, 16, 15, Evolution 3, 2, 1)
- **MSBuild**: .NET Framework 4.8+ or .NET Core 3.1+

## Installation

### Method 1: Install from HPI File

1. Download the latest `genexus18.hpi` file from the [Releases](https://github.com/jenkinsci/genexus-plugin/releases) page
2. Go to `Manage Jenkins` → `Manage Plugins`
3. Click on the `Advanced` tab
4. Under `Upload Plugin`, click `Choose file` and select the `genexus18.hpi` file
5. Click `Upload`
6. Restart Jenkins when prompted

### Method 2: Manual Installation

```bash
# Copy the HPI file to the Jenkins plugins directory
cp genexus18.hpi /var/jenkins_home/plugins/

# On Windows
copy genexus18.hpi "C:\Program Files\Jenkins\plugins\"

# Restart Jenkins
sudo systemctl restart jenkins
```

## Configuration

### 1. Configure GeneXus Installations

1. Go to `Manage Jenkins` → `Configure System`
2. Scroll to `GeneXus Installations` section
3. Click `Add GeneXus` for each installation you want to configure
4. Fill in the required fields:

   | Field | Description | Example |
   |-------|-------------|---------|
   | **Name** | Identifier for the installation | `GeneXus 18` |
   | **GeneXus Installation Directory** | Path to GeneXus installation | `C:\Program Files (x86)\GeneXus\GeneXus18` |
   | **Version/Update** | GeneXus update version | `Update 14` |
   | **MSBuild Installation** | MSBuild to use | `MSBUILD 2019` |

5. Click `Save`

**Important**: The plugin does not create any installations automatically. You must configure only the installations you actually need.

### 2. Configure MSBuild (if not already configured)

1. In the same `Configure System` page
2. Find the `MSBuild` section
3. Add your MSBuild installation with the path to `msbuild.exe`

### 3. Configure Credentials for GeneXus Server

1. Go to `Manage Jenkins` → `Manage Credentials`
2. Click `System` → `Global credentials` → `Add Credentials`
3. Select `Username with password`
4. Configure:
   - **Username**: Your GeneXus Server username
   - **Password**: Your GeneXus Server password
   - **ID**: e.g., `gxserver-credentials`
   - **Description**: e.g., `GeneXus Server Credentials`

## Usage

### Freestyle Project with GeneXus Server SCM

1. Create a new Freestyle project
2. Under `Source Code Management`, select `GeneXus Server`
3. Configure the fields:

   | Field | Description | Example |
   |-------|-------------|---------|
   | **Server URL** | GeneXus Server URL | `http://gxserver:8080/GeneXusServer` |
   | **Credentials** | Select configured credentials | `gxserver-credentials` |
   | **Knowledge Base Name** | KB name in server | `MyApplication` |
   | **Version** | Version to checkout | `Trunk` or branch name |
   | **GeneXus Installation** | Installation to use | `GeneXus 18` |

4. Add build steps as needed

### Pipeline Configuration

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
                // Add your build commands here
                bat 'msbuild MyApplication.sln /p:Configuration=Release'
            }
        }
    }
}
```

## Supported GeneXus Versions

The plugin supports the following GeneXus installations:

- **GeneXus 18** (recommended, Update 14+)
- **GeneXus 17**
- **GeneXus 16**
- **GeneXus 15**
- **Evolution 3**
- **Evolution 2**
- **Evolution 1**

## Available Update Versions

When configuring a GeneXus installation, the following update versions are available:

- Update 15
- Update 14 (recommended)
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
- Other (for custom versions)

## Troubleshooting

### Plugin Not Showing After Installation

- Verify Jenkins was restarted after installation
- Check Jenkins logs: `Manage Jenkins` → `System Log`
- Ensure the HPI file is not corrupted

### Error: "GeneXus Installation Not Found"

- Verify the GeneXus installation path is correct
- Confirm the executable exists in the specified path
- Check file system permissions

### Error: "Cannot Connect to GeneXus Server"

- Verify the server URL is correct
- Check credentials are valid
- Ensure network connectivity to the server
- Review GeneXus Server logs

### Enable Debug Logging

1. Go to `Manage Jenkins` → `System Log`
2. Click `Add new log recorder`
3. Add the following loggers with level `FINE`:
   - `org.jenkinsci.plugins.genexus18`
   - `org.jenkinsci.plugins.genexus18.scm`

## Development

### Building the Plugin

```bash
# Clone the repository
git clone https://github.com/jenkinsci/genexus-plugin.git
cd genexus-plugin

# Build the plugin
mvn clean package

# The HPI file will be generated at target/genexus18.hpi
```

### Running Tests

```bash
mvn test
```

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE.txt](LICENSE.txt) file for details.

## Credits

- **Developer**: Juan Luis Lozada Cedillo (jlozada)
- **Updated for**: GeneXus 18 Update 14
- **Based on**: Original GeneXus plugin by GeneXus S.A.

## Support

- **GitHub Issues**: [jenkinsci/genexus-plugin](https://github.com/jenkinsci/genexus-plugin/issues)
- **GeneXus Documentation**: [https://wiki.genexus.com](https://wiki.genexus.com)
- **Jenkins Documentation**: [https://www.jenkins.io/doc/](https://www.jenkins.io/doc/)

## Changelog

### Version 1.0 (January 2026)
- Updated for GeneXus 18 Update 14
- Enhanced support for multiple GeneXus versions (18, 17, 16, 15, Evolution 3, 2, 1)
- Added all Update versions from 1 to 15
- Improved installation management - no automatic installations created
- Developer: Juan Luis Lozada Cedillo (jlozada)
- Compatible with Jenkins 2.414.3+ and JDK 21+
