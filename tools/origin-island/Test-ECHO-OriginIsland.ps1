. "$PSScriptRoot\ECHO-OriginIsland.ps1" -NoRun
$script:Passed = 0
function Assert-True([bool]$Condition, [string]$Message) {
    if (-not $Condition) { throw "FAILED: $Message" }
    $script:Passed++
}
function Assert-Throws([scriptblock]$Work, [string]$Message) {
    $failed = $false
    try { & $Work } catch { $failed = $true }
    Assert-True $failed $Message
}

$base = '["com.spotify.music","com.android.bbkmusic"]'
$after = Add-EchoToList $base 'strings'
$items = ConvertFrom-Json -InputObject $after
$items = @($items)
Assert-True ($items.Count -eq 3 -and $items[0] -ceq 'com.spotify.music' -and $items[1] -ceq 'com.android.bbkmusic' -and $items[2] -ceq 'com.joel.echo') 'append preserves Spotify, order and existing entries'
Assert-True ($null -eq (Add-EchoToList $after 'strings')) 'repeated setup does not duplicate ECHO'
$objectBefore = '[{"packageName":"com.spotify.music","appName":"User name","isCooperate":1,"custom":{"keep":7}}]'
$objects = ConvertFrom-Json -InputObject (Add-EchoToList $objectBefore 'objects')
$objects = @($objects)
Assert-True ($objects.Count -eq 2 -and $objects[0].custom.keep -eq 7 -and $objects[0].isCooperate -eq 1) 'unknown metadata and dedicated Spotify integration survive'
Assert-True ($objects[1].packageName -ceq 'com.joel.echo' -and $objects[1].showLockScreen -eq 1 -and $objects[1].isCooperate -eq 0) 'new app uses standard media controls'
foreach ($invalid in @('', 'null', '[]', '{}', '[broken]', '["bad; shell"]', '[4]')) {
    Assert-Throws { Add-EchoToList $invalid 'strings' } "reject unsafe or unknown list: $invalid"
}
Assert-Throws { Add-EchoToList '[{"other":"field"}]' 'objects' } 'unknown object schema is rejected'
Assert-True ((Quote-Shell "a'b") -ceq "'a'\''b'") 'remote shell quoting protects apostrophes'

# Exercise the actual process/pipe code on both Windows PowerShell runtimes.
# This child only echoes stdin; no ADB, phone or network is involved.
$script:AdbPath = (Get-Command powershell.exe).Source
$sample = 'json "quotes" ' + [char]0x539F + [char]0x5B50 + ' apostrophe' + "'"
$roundtrip = Invoke-Adb '-NoProfile -Command "[Console]::InputEncoding=[Text.Encoding]::UTF8; [Console]::OutputEncoding=[Text.Encoding]::UTF8; [Console]::Write([Console]::In.ReadToEnd())"' $sample
Assert-True ($roundtrip -ceq $sample) 'process transport preserves localized JSON and quotes without native argument mangling'

$script:Store = @{}
$script:Writes = 0
$script:FailAt = 0
function Read-Setting([string]$Table, [string]$Key) { return $script:Store["$Table/$Key"] }
function Write-Setting([string]$Table, [string]$Key, $Value) {
    $script:Writes++
    if ($script:Writes -eq $script:FailAt) { throw 'simulated write refusal' }
    $script:Store["$Table/$Key"] = $Value
}
$script:Store['system/musicwidget_list_pkg_type_key'] = $base
$plan = @(New-EnablePlan)
Assert-True ($plan.Count -eq 1) 'missing settings are not manufactured'
Apply-Plan $plan
Assert-True ($script:Store['system/musicwidget_list_pkg_type_key'] -ceq $after) 'apply verifies stored value'
$record = [pscustomobject]@{ Format=1; Serial='test-phone'; UserId='10'; Package='com.joel.echo'; Changes=$plan }
Assert-Throws { Restore-Record $record 'other-phone' '10' } 'a backup cannot be restored onto another phone'
Assert-Throws { Restore-Record $record 'test-phone' '0' } 'a backup cannot be restored onto another Android user'
Restore-Record $record 'test-phone' '10'
Assert-True ($script:Store['system/musicwidget_list_pkg_type_key'] -ceq $base) 'restore recovers original list'
Restore-Record $record 'test-phone' '10'
Assert-True ($script:Store['system/musicwidget_list_pkg_type_key'] -ceq $base) 'restore can be repeated safely'
$script:Store['system/musicwidget_list_pkg_type_key'] = '["com.spotify.music","com.other.music"]'
Assert-Throws { Restore-Record $record 'test-phone' '10' } 'restore refuses to overwrite later user changes'
$script:Writes = 0
Assert-Throws { Apply-Plan $plan } 'a stale plan is refused before writing'
Assert-True ($script:Writes -eq 0) 'stale plan writes nothing'

$script:Store = @{
 'system/musicwidget_list_pkg_type_key'=$base
 'system/musicwidget_list_pkg_other_type_key'=$base
}
$plan = @(New-EnablePlan)
$script:Writes = 0; $script:FailAt = 2
Assert-Throws { Apply-Plan $plan } 'second-key refusal is reported'
Assert-True ($script:Store['system/musicwidget_list_pkg_type_key'] -ceq $base -and $script:Store['system/musicwidget_list_pkg_other_type_key'] -ceq $base) 'partial update rolls back completed own writes'
$script:FailAt = 0
$script:Store = @{}
Assert-Throws { New-EnablePlan } 'unknown firmware without existing lists stops without default replacement'
Write-Host "$script:Passed checks passed. No real phone was accessed."
