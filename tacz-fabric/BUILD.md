# Build Instructions — TACZ Fabric 26.4

## Prerequisites
- **Java 25 JDK** (verified with OpenJDK `25.0.5.1+2`)
- Gradle Wrapper (`./gradlew` / `.\gradlew.bat`, Gradle 9.8.2)

## Build & Test
```powershell
$env:JAVA_HOME = "C:\path\to\jdk-25"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat build --no-daemon
```

## Outputs
- Mod JAR: `build/libs/tacz-fabric-1.2.0+fabric.26.4.jar`
- Sources JAR: `build/libs/tacz-fabric-1.2.0+fabric.26.4-sources.jar`
- JUnit Test Report: `build/reports/tests/test/index.html`
