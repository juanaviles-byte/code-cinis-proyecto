# Pone la edicion de una sola clase en un juego nuevo de Minecraft 1.20.1 con Forge 47.4.28. No borra nada: lo que ya haya queda apartado al lado.
param([string]$Carpeta = '')
$ErrorActionPreference = 'Stop'; $aqui = $PSScriptRoot; $de = Join-Path $aqui 'juego'
if (Get-Process java, javaw -ErrorAction SilentlyContinue) { 'ALTO: cierra Minecraft y su lanzador, y repite.'; exit 1 }
$ver = Join-Path $env:APPDATA '.minecraft\versions'; if (-not $Carpeta) { $Carpeta = Join-Path $ver 'CodeCinis' }
if (-not (Test-Path -LiteralPath $Carpeta)) {
  "NO ENCUENTRO $Carpeta"; 'Crea primero en tu lanzador un juego llamado CodeCinis (Minecraft 1.20.1, Forge 47.4.28), abrelo una vez y cierralo.'
  'Lo que hay ahora:'; Get-ChildItem -LiteralPath $ver -Directory -ErrorAction SilentlyContinue | ForEach-Object { "   $($_.Name)" }
  'Si tiene otro nombre:  INSTALAR.cmd -Carpeta "la carpeta completa"'; exit 1
}
# 1. Que el paquete haya llegado entero.
$mal = 0; $lista = @(Import-Csv (Join-Path $aqui 'huellas.csv')); foreach ($f in $lista) { $r = Join-Path $de $f.ruta; if (-not (Test-Path -LiteralPath $r) -or (Get-FileHash -LiteralPath $r -Algorithm SHA256).Hash -ne $f.huella) { "DANADO: $($f.ruta)"; $mal++ } }
if ($mal -or -not $lista) { 'ALTO: el paquete no llego entero. Bajalo y descomprimelo de nuevo.'; exit 1 }
# 2. Lo que ya habia en mods se aparta, y las opciones se copian al lado.
$marca = Get-Date -Format 'yyyyMMdd-HHmmss'; $mods = Join-Path $Carpeta 'mods'; $viejos = @(Get-ChildItem -LiteralPath $mods -File -Filter *.jar -ErrorAction SilentlyContinue)
if ($viejos) { $a = Join-Path $Carpeta "mods-apartados-$marca"; New-Item -ItemType Directory -Force $a | Out-Null; $viejos | Move-Item -Destination $a; "Apartados $($viejos.Count) mods en mods-apartados-$marca" }
$op = Join-Path $Carpeta 'options.txt'; if (Test-Path -LiteralPath $op) { Copy-Item -LiteralPath $op (Join-Path $Carpeta "options-$marca.txt") }
# 3. A su lugar. Las partidas no se tocan.
foreach ($f in $lista) { $d = Join-Path $Carpeta $f.ruta; New-Item -ItemType Directory -Force (Split-Path $d) | Out-Null; Copy-Item -LiteralPath (Join-Path $de $f.ruta) -Destination $d -Force }
# 4. Comprobar.
foreach ($f in $lista) { $r = Join-Path $Carpeta $f.ruta; if (-not (Test-Path -LiteralPath $r) -or (Get-FileHash -LiteralPath $r -Algorithm SHA256).Hash -ne $f.huella) { "MAL: $($f.ruta)"; $mal++ } }
if ($mal) { "NO QUEDO BIEN: $mal archivos."; exit 1 }
"TODO BIEN. Mods: $(@(Get-ChildItem -LiteralPath $mods -Filter *.jar).Count). En el lanzador pon 3072 MB de memoria y abre CodeCinis."; exit 0
