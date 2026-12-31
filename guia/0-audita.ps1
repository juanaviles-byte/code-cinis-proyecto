# Mira el computador y deja un informe en el Escritorio: AUDITORIA-LENOVO.txt.   No cambia nada, no instala nada, no manda nada.
# No anota nombres de usuario, numeros de serie, redes ni claves.
$ErrorActionPreference = 'SilentlyContinue'
$sal = New-Object System.Collections.Generic.List[string]; $ojo = New-Object System.Collections.Generic.List[string]
function T($x) { $sal.Add(''); $sal.Add("== $x") }
function D($a, $b) { $sal.Add(('{0,-34} {1}' -f $a, $b)) }
function Ojo($x) { $ojo.Add("- $x") }
function Reg($ruta, $n) { (Get-ItemProperty -Path $ruta -Name $n).$n }
function SiNo($x) { if ($x) { 'si' } else { 'no' } }

T 'Equipo'
$pc = Get-CimInstance Win32_ComputerSystem; $so = Get-CimInstance Win32_OperatingSystem; $bios = Get-CimInstance Win32_BIOS
D 'Modelo' "$($pc.Manufacturer) $($pc.SystemFamily) $($pc.Model)"; D 'BIOS' "$($bios.SMBIOSBIOSVersion), $('{0:yyyy-MM-dd}' -f $bios.ReleaseDate)"
D 'Windows' "$($so.Caption), $($so.BuildNumber)"; D 'Encendido desde' ('{0:yyyy-MM-dd HH:mm}' -f $so.LastBootUpTime)
$parche = Get-HotFix | Where-Object InstalledOn | Sort-Object InstalledOn | Select-Object -Last 1; D 'Ultimo parche' ('{0:yyyy-MM-dd}' -f $parche.InstalledOn)
if ((Test-Path 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Component Based Servicing\RebootPending') -or (Test-Path 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\WindowsUpdate\Auto Update\RebootRequired')) { Ojo 'Windows espera un reinicio: reinicia antes de medir.' }

T 'Procesador'
$cpu = Get-CimInstance Win32_Processor | Select-Object -First 1
D 'Modelo' $cpu.Name; D 'Nucleos / hilos' "$($cpu.NumberOfCores) / $($cpu.NumberOfLogicalProcessors)"

T 'Memoria'
$ram = @(Get-CimInstance Win32_PhysicalMemory); $gb = [math]::Round(($ram | Measure-Object Capacity -Sum).Sum / 1GB)
$ranuras = (Get-CimInstance Win32_PhysicalMemoryArray | Measure-Object MemoryDevices -Sum).Sum
D 'Total' "$gb GB"; D 'Ranuras usadas' "$($ram.Count) de $ranuras"; foreach ($m in $ram) { D "  $($m.DeviceLocator)" "$([math]::Round($m.Capacity / 1GB)) GB a $($m.ConfiguredClockSpeed) MHz" }
$libre = [math]::Round($so.FreePhysicalMemory / 1MB, 1); D 'Libre ahora' "$libre GB"
if ($ram.Count -eq 1) { Ojo 'La memoria viene en UN solo modulo: el procesador rinde menos, y Minecraft lo nota. Otro modulo igual en la ranura libre es la mejora mas barata.' }
if ($gb -and $gb -lt 15) { Ojo "Aparecen $gb GB de memoria y deberian ser 16." }
if ($libre -lt 7) { Ojo "Quedan solo $libre GB libres sin abrir el juego. Mira abajo que programas la usan." }

T 'Tarjetas de video'
$gpus = @(Get-CimInstance Win32_VideoController); foreach ($g in $gpus) { D $g.Name "controlador $($g.DriverVersion), $('{0:yyyy-MM-dd}' -f $g.DriverDate)" }
if (-not ($gpus.Name -match 'NVIDIA')) { Ojo 'Windows no ve la tarjeta NVIDIA: falta su controlador, o esta apagada en Lenovo Vantage.' }
if ($gpus.Name -match 'Microsoft Basic') { Ojo 'Hay una tarjeta con el controlador basico de Windows: falta instalar el suyo.' }
$smi = (Get-Command nvidia-smi).Source; if (-not $smi -and (Test-Path "$env:SystemRoot\System32\nvidia-smi.exe")) { $smi = "$env:SystemRoot\System32\nvidia-smi.exe" }
if ($smi) {
  $v = (& $smi --query-gpu=name,driver_version,memory.total,power.limit,power.max_limit,temperature.gpu,pcie.link.gen.max,pcie.link.width.max --format=csv,noheader) -split ','
  D 'NVIDIA dice' ($v -join ' |'); D '  orden' 'nombre | controlador | memoria | limite W | limite maximo W | grados | PCIe | carriles'
}
$dias = ((Get-Date) - ($gpus | Where-Object Name -match 'NVIDIA' | Select-Object -First 1).DriverDate).Days; if ($dias -gt 180) { Ojo "El controlador NVIDIA tiene $dias dias. Actualizalo con la NVIDIA App." }

T 'Pantalla'
foreach ($g in $gpus | Where-Object CurrentHorizontalResolution) { D $g.Name "$($g.CurrentHorizontalResolution)x$($g.CurrentVerticalResolution) a $($g.CurrentRefreshRate) Hz (tope $($g.MaxRefreshRate))"; if ($g.MaxRefreshRate -gt $g.CurrentRefreshRate + 5) { Ojo "La pantalla esta a $($g.CurrentRefreshRate) Hz y puede dar $($g.MaxRefreshRate): Configuracion, Pantalla, Pantalla avanzada." } }

T 'Disco'
foreach ($d in Get-PhysicalDisk) { D $d.MediaType "$([math]::Round($d.Size / 1GB)) GB, $($d.BusType), salud $($d.HealthStatus)"; if ("$($d.HealthStatus)" -ne 'Healthy') { Ojo 'Un disco no aparece sano: que se revise antes de copiar nada.' } }
$c = Get-Volume -DriveLetter C; D 'C: libre' "$([math]::Round($c.SizeRemaining / 1GB)) de $([math]::Round($c.Size / 1GB)) GB"; if ($c.SizeRemaining -lt 120GB) { Ojo 'Quedan menos de 120 GB libres en C:.' }

T 'Energia'
$bat = Get-CimInstance Win32_Battery; $enchufe = -not $bat -or $bat.BatteryStatus -ne 1; D 'Enchufado' (SiNo $enchufe); if (-not $enchufe) { Ojo 'Esta con bateria: asi rinde mucho menos. Enchufalo para medir.' }
D 'Plan' ((powercfg /getactivescheme) -replace '.*\((.*)\).*', '$1')
$modo = Reg 'HKLM:\SYSTEM\CurrentControlSet\Control\Power\User\PowerSchemes' 'ActiveOverlayAcPowerScheme'
D 'Modo, enchufado' $(switch ("$modo") { 'ded574b5-45a0-4f42-8737-46345c09c238' { 'Maximo rendimiento' } '961cc777-2547-4f9d-8174-7d86181b8a7a' { 'Eficiencia' } default { 'Equilibrado, o lo maneja Lenovo' } })

T 'Ajustes de Windows que pesan en el juego'
D 'Modo de juego' (SiNo ((Reg 'HKCU:\Software\Microsoft\GameBar' 'AutoGameModeEnabled') -ne 0))
D 'Grabacion en segundo plano' (SiNo ((Reg 'HKCU:\Software\Microsoft\Windows\CurrentVersion\GameDVR' 'HistoricalCaptureEnabled') -eq 1)); if ((Reg 'HKCU:\Software\Microsoft\Windows\CurrentVersion\GameDVR' 'HistoricalCaptureEnabled') -eq 1) { Ojo 'Windows graba el juego en segundo plano: se apaga en Configuracion, Juegos, Capturas.' }
D 'Programacion de GPU por hardware' $(switch (Reg 'HKLM:\SYSTEM\CurrentControlSet\Control\GraphicsDrivers' 'HwSchMode') { 2 { 'encendida' } 1 { 'apagada' } default { 'la de fabrica' } })
D 'Integridad de memoria' (SiNo ((Reg 'HKLM:\SYSTEM\CurrentControlSet\Control\DeviceGuard\Scenarios\HypervisorEnforcedCodeIntegrity' 'Enabled') -eq 1))
D 'Rutas largas' (SiNo ((Reg 'HKLM:\SYSTEM\CurrentControlSet\Control\FileSystem' 'LongPathsEnabled') -eq 1)); if ((Reg 'HKLM:\SYSTEM\CurrentControlSet\Control\FileSystem' 'LongPathsEnabled') -ne 1) { Ojo 'Las rutas largas estan apagadas: hacen falta para los proyectos (guia, parte 5).' }
$pref = Get-ItemProperty 'HKCU:\Software\Microsoft\DirectX\UserGpuPreferences'; $javas = @($pref.PSObject.Properties | Where-Object Name -match 'javaw?\.exe$'); D 'Java con tarjeta elegida' "$($javas.Count)"
foreach ($j in $javas) { D ('  ' + (Split-Path $j.Name -Leaf)) $(if ($j.Value -match 'GpuPreference=2') { 'alto rendimiento' } else { "$($j.Value)" }) }
if (-not ($javas | Where-Object Value -match 'GpuPreference=2')) { Ojo 'Ningun Java tiene elegida la tarjeta NVIDIA (guia, parte 3). Es lo que mas cambia los cuadros.' }

T 'Minecraft'
$mc = "$env:APPDATA\.minecraft"; D 'TLauncher' (SiNo ((Test-Path "$env:APPDATA\.tlauncher") -or (Test-Path "$env:APPDATA\.minecraft\TLauncher.exe"))); D '.minecraft' (SiNo (Test-Path $mc))
foreach ($q in Get-ChildItem "$mc\versions" -Directory) { D "  version $($q.Name)" "mods $(@(Get-ChildItem "$($q.FullName)\mods\*.jar").Count), mundos $(@(Get-ChildItem "$($q.FullName)\saves" -Directory).Count)" }
foreach ($q in Get-ChildItem "$mc\runtime", "$env:APPDATA\.tlauncher", "$mc\jre*" -Recurse -Filter javaw.exe -File) { D '  Java del juego' ($q.FullName.Replace($env:APPDATA, '%APPDATA%') + ", $($q.VersionInfo.ProductVersion)") }

T 'Herramientas'
foreach ($n in 'java', 'git', 'claude', 'node', 'python') { $r = Get-Command $n | Select-Object -First 1; D $n $(if ($r) { "si, $($r.Version)" } else { 'no' }) }
$prog = Get-ItemProperty 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\*', 'HKLM:\SOFTWARE\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall\*', 'HKCU:\SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall\*' | Where-Object DisplayName -match 'NVIDIA App|Vantage|OpenJDK|Git|Claude|McAfee|Norton|Steam|DS4|Discord|Chrome' | Sort-Object DisplayName -Unique
foreach ($p in $prog) { D "  $($p.DisplayName)" $p.DisplayVersion }
$docs = [Environment]::GetFolderPath('MyDocuments'); $nube = $docs -match 'OneDrive'; D 'Documentos dentro de OneDrive' (SiNo $nube); if ($nube) { Ojo 'OneDrive tiene tomada la carpeta Documentos: subiria tus respaldos a la nube (guia, parte 1).' }
D 'C:\dev' (SiNo (Test-Path 'C:\dev'))

T 'Lo que corre al fondo'
foreach ($a in Get-CimInstance -Namespace root/SecurityCenter2 -ClassName AntiVirusProduct) { D 'Antivirus' $a.displayName; if ($a.displayName -match 'McAfee|Norton') { Ojo "$($a.displayName) viene de prueba y frena la carga del juego. Windows ya trae el suyo. Tu decides si lo quitas." } }
D 'Parten con Windows' ((Get-CimInstance Win32_StartupCommand | Select-Object -ExpandProperty Name | Sort-Object -Unique) -join ', ')
Get-Process | Group-Object ProcessName | ForEach-Object { [pscustomobject]@{ n = $_.Name; m = ($_.Group | Measure-Object WorkingSet64 -Sum).Sum } } | Sort-Object m -Descending | Select-Object -First 12 | ForEach-Object { D "  $($_.n)" "$([math]::Round($_.m / 1MB)) MB" }

T 'Red'
foreach ($r in Get-NetAdapter -Physical | Where-Object Status -eq 'Up') { D $r.MediaType $r.LinkSpeed }
foreach ($r in Get-NetConnectionProfile) { D 'Tipo de red' "$($r.NetworkCategory)"; if ("$($r.NetworkCategory)" -eq 'Public') { Ojo 'La red esta como publica: la tablet no se podra enlazar en la casa mientras siga asi.' } }

if (-not $ojo.Count) { $ojo.Add('- Nada: esta listo para medir.') }
$cab = @("AUDITORIA DEL PC, $(Get-Date -Format 'yyyy-MM-dd HH:mm')", '', '== PARA MIRAR') + $ojo
$f = Join-Path ([Environment]::GetFolderPath('Desktop')) 'AUDITORIA-LENOVO.txt'
($cab + $sal) | Set-Content $f -Encoding UTF8
$cab; ''; "Informe completo en el Escritorio: AUDITORIA-LENOVO.txt"
