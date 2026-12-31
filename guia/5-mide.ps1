# Mientras juegas, anota cada segundo cuanto trabajan la tarjeta, el procesador y la memoria.   Solo mira.
#   .\5-mide.ps1 -Nombre aldea-alta -Segundos 60
# Los cuadros se leen con F3 y se anotan al final.
param([Parameter(Mandatory)][string]$Nombre, [int]$Segundos = 60)
$smi = (Get-Command nvidia-smi -ErrorAction SilentlyContinue).Source; if (-not $smi) { 'ALTO: no encuentro nvidia-smi. Falta el controlador de NVIDIA.'; exit 1 }
$j = Get-Process javaw, java -ErrorAction SilentlyContinue | Sort-Object WorkingSet64 -Descending | Select-Object -First 1; if (-not $j) { 'ALTO: Minecraft no esta abierto.'; exit 1 }
$hilos = [Environment]::ProcessorCount; $filas = @(); "Midiendo $Segundos segundos. Sigue jugando."
$antes = $j.TotalProcessorTime.TotalSeconds; $reloj = [Diagnostics.Stopwatch]::StartNew(); $ta = 0
for ($i = 0; $i -lt $Segundos; $i++) {
  Start-Sleep -Milliseconds 1000; $j.Refresh(); if ($j.HasExited) { 'El juego se cerro.'; break }
  $v = ((& $smi --query-gpu=utilization.gpu,temperature.gpu,power.draw,clocks.gr,memory.used --format=csv,noheader,nounits) | Select-Object -First 1) -split ',' | ForEach-Object { [double]::Parse($_.Trim(), [Globalization.CultureInfo]::InvariantCulture) }
  $t = $reloj.Elapsed.TotalSeconds; $cpu = $j.TotalProcessorTime.TotalSeconds
  $filas += [pscustomobject]@{ s = [int]$t; gpu = $v[0]; grados = $v[1]; watts = $v[2]; mhz = $v[3]; video_mb = $v[4]; nucleos = [math]::Round(($cpu - $antes) / ($t - $ta), 2); java_mb = [math]::Round($j.WorkingSet64 / 1MB) }
  $antes = $cpu; $ta = $t
}
if (-not $filas) { exit 1 }
$dir = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Medidas'; New-Item -ItemType Directory -Force $dir | Out-Null
$filas | Export-Csv "$dir\$Nombre.csv" -NoTypeInformation -Encoding UTF8
function M($c) { [math]::Round(($filas | Measure-Object $c -Average).Average, 1) }; function X($c) { ($filas | Measure-Object $c -Maximum).Maximum }
$r = "$Nombre | tarjeta $(M gpu) % | maximo $(X grados) grados | $(M watts) W | $(M mhz) MHz | video $(X video_mb) MB | procesador $(M nucleos) de $hilos hilos | memoria $(X java_mb) MB"
$r; $f = Read-Host 'Cuadros que viste en F3, en promedio y lo mas bajo (ejemplo: 180 / 95)'
"$r | cuadros $f" | Add-Content "$dir\RESUMEN.txt" -Encoding UTF8
if ((M gpu) -ge 90) { 'La tarjeta esta al tope: si faltan cuadros, se baja la calidad.' } elseif ((M gpu) -le 60) { 'La tarjeta esta holgada: si faltan cuadros, el freno es el procesador, y se baja la distancia de vista o de simulacion.' } else { 'Tarjeta y procesador van parejos.' }
