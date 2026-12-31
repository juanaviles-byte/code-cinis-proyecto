# Pone Code Cinis 15 completo en un juego nuevo de TLauncher. No borra nada: lo que ya haya queda apartado al lado.
param([string]$Carpeta = '')
$ErrorActionPreference = 'Stop'; $aqui = $PSScriptRoot; $de = Join-Path $aqui 'juego'
if (Get-Process java, javaw, TLauncher -ErrorAction SilentlyContinue) { 'ALTO: cierra Minecraft y TLauncher y repite.'; exit 1 }
$ver = Join-Path $env:APPDATA '.minecraft\versions'
if (-not $Carpeta) { $Carpeta = Join-Path $ver 'CodeCinisPrueba' }
if (-not (Test-Path -LiteralPath $Carpeta)) {
  "NO ENCUENTRO $Carpeta"; 'En TLauncher crea primero el paquete CodeCinisPrueba (Minecraft 1.20.1, Forge 47.4.28), abrelo una vez y cierralo.'
  'Lo que hay ahora:'; Get-ChildItem -LiteralPath $ver -Directory -ErrorAction SilentlyContinue | ForEach-Object { "   $($_.Name)" }
  'Si lo creaste con otro nombre:  .\instalar.ps1 -Carpeta "la carpeta completa"'; exit 1
}
# 1. Que el paquete haya llegado entero.
$mal = 0; foreach ($f in Import-Csv (Join-Path $aqui 'huellas.csv')) { $r = Join-Path $de $f.ruta; if (-not (Test-Path -LiteralPath $r) -or (Get-FileHash -LiteralPath $r -Algorithm SHA256).Hash -ne $f.huella) { "DANADO: $($f.ruta)"; $mal++ } }
if ($mal) { 'ALTO: el paquete no llego entero. Bajalo y descomprimelo de nuevo.'; exit 1 }
# 2. Lo que ya habia en mods se aparta.
$marca = Get-Date -Format 'yyyyMMdd-HHmmss'; $mods = Join-Path $Carpeta 'mods'; $viejos = @(Get-ChildItem -LiteralPath $mods -File -Filter *.jar -ErrorAction SilentlyContinue | Where-Object { $_.Name -notlike 'tl_skin_cape*' })
if ($viejos) { $a = Join-Path $Carpeta "mods-apartados-$marca"; New-Item -ItemType Directory -Force $a | Out-Null; $viejos | Move-Item -Destination $a; "Apartados $($viejos.Count) mods en mods-apartados-$marca" }
$op = Join-Path $Carpeta 'options.txt'; if (Test-Path -LiteralPath $op) { Copy-Item -LiteralPath $op (Join-Path $Carpeta "options-$marca.txt") }
# 3. Mods, ajustes y las dos partidas. Un mundo que ya existe no se toca.
New-Item -ItemType Directory -Force $mods, (Join-Path $Carpeta 'saves') | Out-Null
Copy-Item -Path (Join-Path $de 'mods\*') -Destination $mods -Force
Copy-Item -LiteralPath (Join-Path $de 'config') -Destination $Carpeta -Recurse -Force
Copy-Item -LiteralPath (Join-Path $de 'options.txt') -Destination $op -Force
foreach ($s in Get-ChildItem -LiteralPath (Join-Path $de 'saves') -Directory) { $d = Join-Path $Carpeta "saves\$($s.Name)"; if (Test-Path -LiteralPath $d) { "Ya existe el mundo $($s.Name): no lo toco." } else { Copy-Item -LiteralPath $s.FullName -Destination $d -Recurse } }
# 4. La senal de que este es el equipo del autor.
$n = Join-Path $env:USERPROFILE '.nexoarcano'; New-Item -ItemType Directory -Force $n | Out-Null; $e = Join-Path $n 'edicion-del-autor'; if (-not (Test-Path -LiteralPath $e)) { New-Item -ItemType File $e | Out-Null }
# 5. Comprobar en su lugar.
foreach ($f in Import-Csv (Join-Path $aqui 'huellas.csv') | Where-Object { $_.ruta -notlike 'saves*' }) { $r = Join-Path $Carpeta $f.ruta; if (-not (Test-Path -LiteralPath $r) -or (Get-FileHash -LiteralPath $r -Algorithm SHA256).Hash -ne $f.huella) { "MAL: $($f.ruta)"; $mal++ } }
$c = @(Get-ChildItem -LiteralPath $mods -Filter *.jar).Count
if ($mal) { "NO QUEDO BIEN: $mal archivos."; exit 1 }
"TODO BIEN. Mods: $c. Abre TLauncher, elige el paquete y pon 4096 MB de memoria."; exit 0
