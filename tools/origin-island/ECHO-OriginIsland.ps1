param(
    [ValidateSet('Check', 'Enable', 'Restore')][string]$Action = 'Check',
    [switch]$NoRun
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$script:EchoPackage = 'com.joel.echo'
$script:WidgetPackage = 'com.vivo.musicwidgetmix'
$script:KnownLists = @(
    @{ Table='system'; Key='musicwidget_list_pkg_type_key'; Kind='strings' },
    @{ Table='system'; Key='musicwidget_list_pkg_other_type_key'; Kind='strings' },
    @{ Table='secure'; Key='music_app_white_list'; Kind='objects' }
)

function Quote-Shell([string]$Value) {
    return "'" + $Value.Replace("'", "'\''") + "'"
}

function Invoke-Adb([string]$Arguments, [AllowNull()][string]$InputText = $null) {
    $start = New-Object System.Diagnostics.ProcessStartInfo
    $start.FileName = $script:AdbPath
    $start.Arguments = $Arguments
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.RedirectStandardInput = $true
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    $start.StandardOutputEncoding = $utf8
    $start.StandardErrorEncoding = $utf8
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $start
    try {
        [void]$process.Start()
        $output = $process.StandardOutput.ReadToEndAsync()
        $errors = $process.StandardError.ReadToEndAsync()
        if ($null -ne $InputText) {
            # StandardInputEncoding is unavailable on some .NET Framework builds.
            # Write UTF-8 bytes directly so existing localized app names survive.
            $bytes = $utf8.GetBytes($InputText)
            $process.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
            $process.StandardInput.BaseStream.Flush()
        }
        $process.StandardInput.BaseStream.Close()
        if (-not $process.WaitForExit(30000)) { $process.Kill(); throw 'ADB timed out. Reconnect the unlocked phone and try again.' }
        $text = $output.GetAwaiter().GetResult()
        $err = $errors.GetAwaiter().GetResult()
        if ($process.ExitCode -ne 0) { throw "ADB could not complete the request: $err" }
        return $text.TrimEnd([char[]]"`r`n")
    } finally { $process.Dispose() }
}

function Invoke-Phone([string]$Command) {
    # Send shell text over stdin, not through Windows' native JSON argument quoting.
    return Invoke-Adb ("-s " + $script:DeviceSerial + ' shell sh') ($Command + "`nexit " + '$?' + "`n")
}

function Read-Setting([string]$Table, [string]$Key) {
    $value = Invoke-Phone "settings --user $script:PhoneUser get $Table $Key"
    if ($value -eq 'null' -or $value -eq '') { return $null }
    return $value
}

function Write-Setting([string]$Table, [string]$Key, [AllowNull()]$Value) {
    if ($null -eq $Value) { [void](Invoke-Phone "settings --user $script:PhoneUser delete $Table $Key") }
    else { [void](Invoke-Phone ("settings --user $script:PhoneUser put $Table $Key " + (Quote-Shell $Value))) }
}

function Read-MusicList([string]$Raw, [string]$Kind) {
    if (-not $Raw.Trim().StartsWith('[') -or -not $Raw.Trim().EndsWith(']')) { throw 'This firmware uses an unrecognized music-list format. No settings were changed.' }
    try { $parsed = ConvertFrom-Json -InputObject $Raw; $entries = @($parsed) } catch { throw 'The music list is not valid JSON. No settings were changed.' }
    if ($entries.Count -eq 0) { throw 'The music list is empty. Open Origin Player once, then check again. No replacement defaults will be created.' }
    foreach ($entry in $entries) {
        if ($Kind -eq 'strings') { $name = $entry; if ($entry -isnot [string]) { throw 'Unexpected music-list entry type.' } }
        else {
            if ($null -eq $entry -or $null -eq $entry.PSObject.Properties['packageName']) { throw 'Unexpected music-list object format.' }
            $name = $entry.packageName
        }
        if ($name -isnot [string] -or $name -notmatch '^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$') { throw 'An unrecognized package entry was found. No settings were changed.' }
    }
    return ,$entries
}

function Add-EchoToList([string]$Raw, [string]$Kind) {
    $entries = Read-MusicList $Raw $Kind
    $names = if ($Kind -eq 'strings') { @($entries) } else { @($entries | ForEach-Object { $_.packageName }) }
    if ($names -contains $script:EchoPackage) { return $null }
    $extra = if ($Kind -eq 'strings') { $script:EchoPackage } else {
        [pscustomobject][ordered]@{ packageName=$script:EchoPackage; appName='ECHO'; isCooperate=0; showLockScreen=1; dataStatus=0 }
    }
    return ConvertTo-Json -InputObject @($entries + $extra) -Depth 64 -Compress
}

function New-EnablePlan {
    $found = 0
    foreach ($spec in $script:KnownLists) {
        $before = Read-Setting $spec.Table $spec.Key
        if ($null -eq $before) { continue }
        $found++
        $after = Add-EchoToList $before $spec.Kind
        if ($null -ne $after) { [pscustomobject]@{ Table=$spec.Table; Key=$spec.Key; Before=$before; After=$after } }
    }
    if ($found -eq 0) { throw 'No supported, populated music list was found. Open Origin Player and its Audio sources / All apps page first. This tool will not invent or overwrite firmware defaults.' }
}

function Apply-Plan([object[]]$Plan) {
    # Recheck the entire plan before the first write, then each entry again.
    foreach ($item in $Plan) {
        if ((Read-Setting $item.Table $item.Key) -cne $item.Before) { throw 'The phone changed its music list. Run Check again; nothing was written.' }
    }
    $written = New-Object System.Collections.ArrayList
    try {
        foreach ($item in $Plan) {
            if ((Read-Setting $item.Table $item.Key) -cne $item.Before) { throw 'The music list changed during setup.' }
            Write-Setting $item.Table $item.Key $item.After
            # Track it before verification so a partial write can be rolled back.
            [void]$written.Add($item)
            if ((Read-Setting $item.Table $item.Key) -cne $item.After) { throw 'The phone did not retain the requested list. This firmware may protect or rebuild it.' }
        }
    } catch {
        for ($i=$written.Count-1; $i -ge 0; $i--) {
            $item = $written[$i]
            if ((Read-Setting $item.Table $item.Key) -ceq $item.After) { Write-Setting $item.Table $item.Key $item.Before }
        }
        throw
    }
}

function Restore-Record($Record, [string]$Serial, [string]$UserId) {
    if ($Record.Format -ne 1) { throw 'This backup format is not supported.' }
    if ($Record.Serial -cne $Serial -or [string]$Record.UserId -cne $UserId -or $Record.Package -cne $script:EchoPackage) { throw 'This backup belongs to another phone, user or application.' }
    $plan = @()
    foreach ($item in $Record.Changes) {
        $spec = @($script:KnownLists | Where-Object { $_.Table -ceq $item.Table -and $_.Key -ceq $item.Key })
        if ($spec.Count -ne 1) { throw 'The backup contains an unknown setting.' }
        [void](Read-MusicList $item.Before $spec[0].Kind)
        [void](Read-MusicList $item.After $spec[0].Kind)
        $current = Read-Setting $item.Table $item.Key
        if ($current -ceq $item.Before) { continue }
        if ($current -cne $item.After) { throw 'This music list changed after setup. Restore stopped to preserve your later changes.' }
        $plan += [pscustomobject]@{ Table=$item.Table; Key=$item.Key; Before=$current; After=$item.Before }
    }
    Apply-Plan $plan
}

function Find-Adb {
    $available = Get-Command adb.exe -ErrorAction SilentlyContinue
    if ($null -ne $available) { return $available.Source }
    $cache = Join-Path $env:LOCALAPPDATA 'ECHO\OriginIsland'
    $exe = Join-Path $cache 'platform-tools\adb.exe'
    if (Test-Path -LiteralPath $exe) { return $exe }
    Write-Host 'Downloading Android platform tools from Google (one time)...'
    [void](New-Item -ItemType Directory -Path $cache -Force)
    $archive = Join-Path $cache 'platform-tools.zip'
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -UseBasicParsing -Uri 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $archive
    Expand-Archive -LiteralPath $archive -DestinationPath $cache -Force
    Remove-Item -LiteralPath $archive
    if (-not (Test-Path -LiteralPath $exe)) { throw 'Android platform tools could not be installed.' }
    return $exe
}

function Start-Setup {
    $script:AdbPath = Find-Adb
    $devices = @((Invoke-Adb 'devices') -split "`n" | ForEach-Object { if ($_ -match '^([A-Za-z0-9._:-]+)\s+device\s*$') { $Matches[1] } })
    if ($devices.Count -ne 1) { throw 'Connect exactly one phone by USB. Unlock it, enable USB debugging, approve this PC on the phone, then run this tool again.' }
    $script:DeviceSerial = $devices[0]
    $script:PhoneUser = Invoke-Phone 'am get-current-user'
    if ($script:PhoneUser -notmatch '^\d+$') { throw 'The active Android user could not be identified.' }
    $maker = Invoke-Phone 'getprop ro.product.manufacturer'
    if ($maker -notmatch '(?i)vivo|iqoo') { throw 'This setup is only for vivo/iQOO Origin Player.' }
    if ((Invoke-Phone "pm path $script:WidgetPackage") -notmatch '^package:') { throw 'Vivo Origin Player is not installed. No settings were changed.' }
    Write-Host ('Phone: ' + (Invoke-Phone 'getprop ro.product.model'))
    Write-Host ('Build: ' + (Invoke-Phone 'getprop ro.build.display.id'))
    $installed = (Invoke-Phone "pm path $script:EchoPackage") -match '^package:'
    Write-Host "ECHO installed: $installed"
    $plan = @()
    if ($Action -ne 'Restore') { $plan = @(New-EnablePlan) }
    if ($Action -eq 'Check') {
        Write-Host "Recognized existing lists needing ECHO: $($plan.Count)"
        Write-Host 'Check is read-only. No phone setting was changed.'
        return
    }
    $backupDir = Join-Path $env:LOCALAPPDATA 'ECHO\OriginIsland\backups'
    [void](New-Item -ItemType Directory -Path $backupDir -Force)
    $safeSerial = $script:DeviceSerial -replace '[^A-Za-z0-9_-]', '_'
    $prefix = "$safeSerial-user$script:PhoneUser-"
    if ($Action -eq 'Enable') {
        if (-not $installed) { throw 'Install ECHO on the phone before enabling it.' }
        if ($plan.Count -eq 0) { Write-Host 'ECHO is already in the recognized lists. Select it in Origin Player / Audio sources.'; return }
        $record = [pscustomobject]@{ Format=1; Serial=$script:DeviceSerial; UserId=$script:PhoneUser; Package=$script:EchoPackage; Changes=$plan }
        $backup = Join-Path $backupDir ($prefix + [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssfff') + '.json')
        $stream = [IO.File]::Open($backup, [IO.FileMode]::CreateNew)
        $writer = New-Object IO.StreamWriter($stream, (New-Object Text.UTF8Encoding($false)))
        try { $writer.Write((ConvertTo-Json -InputObject $record -Depth 64)) } finally { $writer.Dispose() }
        Apply-Plan $plan
        Write-Host "ECHO was added and the values were read back successfully. Backup: $backup"
    } else {
        $backups = @(Get-ChildItem -LiteralPath $backupDir -Filter ($prefix + '*.json') | Sort-Object Name -Descending)
        if ($backups.Count -eq 0) { throw 'No matching backup exists for this phone and Android user.' }
        $record = Get-Content -Raw -LiteralPath $backups[0].FullName -Encoding UTF8 | ConvertFrom-Json
        Restore-Record $record $script:DeviceSerial $script:PhoneUser
        Write-Host 'The original values were restored (or were already restored).'
    }
    [void](Invoke-Phone "am force-stop $script:WidgetPackage")
    Write-Host 'Reopen Origin Player on the phone. In Audio sources / All apps, enable and select ECHO.'
    Write-Host 'Play a song in ECHO, return Home, and check the island. Visual display is not verified by this tool.'
    Write-Host 'If firmware later rebuilds its list, run Check again. You can now turn off USB debugging.'
}

if (-not $NoRun) {
    try { Start-Setup }
    catch { Write-Host ("Setup stopped: " + $_.Exception.Message) -ForegroundColor Yellow; exit 1 }
}
