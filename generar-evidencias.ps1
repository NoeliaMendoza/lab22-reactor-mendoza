# Genera las evidencias del Laboratorio 2.2 desde la raíz del proyecto.
# Uso en PowerShell:  .\generar-evidencias.ps1
# Si Windows bloquea el script:  powershell -ExecutionPolicy Bypass -File .\generar-evidencias.ps1

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8
# exec:java corre dentro de la JVM de Maven: así los acentos salen bien en UTF-8
$env:MAVEN_OPTS = '-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8'

# Ruta de Maven incluida en IntelliJ IDEA (cámbiela si su instalación es otra)
$mvn = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'
if (Get-Command mvn -ErrorAction SilentlyContinue) { $mvn = 'mvn' }

$utf8SinBom = New-Object System.Text.UTF8Encoding $false
New-Item -ItemType Directory -Force -Path evidencias | Out-Null

function Ejecutar([string]$titulo, [string]$archivo, [string[]]$argumentos) {
    Write-Host ''
    Write-Host "===== $titulo =====" -ForegroundColor Cyan
    Write-Host ("Proyecto: lab22-reactor-mendoza | Fecha: " + (Get-Date -Format 'dd/MM/yyyy HH:mm:ss'))
    $ErrorActionPreference = 'Continue'
    $salida = & $mvn @argumentos 2>&1 | ForEach-Object { "$_" }
    $ErrorActionPreference = 'Stop'
    $salida | Out-File -FilePath $archivo -Encoding utf8
    $salida | ForEach-Object { Write-Host $_ }
}

function Mutar([string]$titulo, [string]$ruta, [string]$patron, [string]$reemplazo, [string]$archivo) {
    $original = [System.IO.File]::ReadAllText((Resolve-Path $ruta))
    $mutado = [regex]::Replace($original, $patron, $reemplazo)
    if ($mutado -eq $original) { throw "No se encontró el texto a cambiar en $ruta" }
    try {
        [System.IO.File]::WriteAllText((Resolve-Path $ruta), $mutado, $utf8SinBom)
        Ejecutar $titulo $archivo @('test')
    }
    finally {
        [System.IO.File]::WriteAllText((Resolve-Path $ruta), $original, $utf8SinBom)
        Write-Host "Código restaurado: $ruta" -ForegroundColor Green
    }
}

$flujo = 'src\main\java\ec\edu\espe\pa\reactivo\flujo\FlujoResumenes.java'
$servicio = 'src\main\java\ec\edu\espe\pa\reactivo\servicio\ServicioIncidencias.java'

# 1) Demostración y escenarios con concatMap
Ejecutar 'Demostracion' 'evidencias\demostracion.txt' @('-q', 'compile', 'exec:java', '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion')
Ejecutar 'Escenario EXITO' 'evidencias\traza-exito.txt' @('-q', 'compile', 'exec:java', '-Dexec.args=EXITO')
Ejecutar 'Escenario ERROR' 'evidencias\traza-error.txt' @('-q', 'compile', 'exec:java', '-Dexec.args=ERROR')
Ejecutar 'Escenario CANCELACION' 'evidencias\traza-cancelacion.txt' @('-q', 'compile', 'exec:java', '-Dexec.args=CANCELACION')

# 2) Pruebas con el código correcto
Ejecutar 'mvn test' 'evidencias\mvn-test.txt' @('test')

# 3) Cambios intencionales (cada uno se revierte al terminar)
Mutar 'Mutacion: flatMap en lugar de concatMap' $flujo '\.concatMap\(servicio::consultar\)' '.flatMap(servicio::consultar)' 'evidencias\mutacion-flatmap.txt'
Mutar 'Cambio: mensaje del error' $servicio '"Consulta fallida: "' '"Consulta con error: "' 'evidencias\cambio-mensaje.txt'
Mutar 'Cambio: sin doOnCancel' $flujo '\s*\.doOnCancel\(\(\) ->\s*traza\.registrar\("CANCELACION", null\)\)' '' 'evidencias\cambio-sin-doOnCancel.txt'
Mutar 'Cambio: demora de 100 ms' $servicio 'Duration\.ofMillis\(200\)' 'Duration.ofMillis(100)' 'evidencias\cambio-demora-100.txt'

# 4) Comprobación final con el código restaurado
Ejecutar 'mvn test final' 'evidencias\mvn-test.txt' @('test')
Write-Host ''
Write-Host 'Listo. Revise la carpeta evidencias.' -ForegroundColor Green
