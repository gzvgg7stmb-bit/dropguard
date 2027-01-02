# Spezii Essentials: fragt Windows, welcher Song in Spotify, Amazon Music oder Apple Music laeuft.
param([int]$parent)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    $null = $task.Wait(3000)
    $task.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$culture = [System.Globalization.CultureInfo]::InvariantCulture

# Ende, sobald Minecraft zu ist
while (Get-Process -Id $parent -ErrorAction SilentlyContinue) {
    $line = "NONE"
    try {
        foreach ($session in $manager.GetSessions()) {
            if ($session.SourceAppUserModelId -notmatch 'Spotify|Amazon|AppleMusic') { continue }
            $media = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
            $time = $session.GetTimelineProperties()
            $playing = [int]($session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing')
            $position = $time.Position.TotalSeconds
            # wie alt die Angabe von Windows ist, rechnet die Mod selbst mit ein
            $age = ([DateTimeOffset]::Now - $time.LastUpdatedTime).TotalSeconds
            $duration = ($time.EndTime - $time.StartTime).TotalSeconds
            $title = $media.Title -replace "[`t`r`n]", " "
            $artist = $media.Artist -replace "[`t`r`n]", " "
            # Apple Music meldet "Kuenstler - Album" mit langem Strich: nur den Kuenstler behalten
            if ($session.SourceAppUserModelId -match 'AppleMusic') {
                $artist = ($artist -split (" " + [char]0x2014 + " "))[0]
            }
            if ($title) {
                $line = "SONG`t" + $position.ToString($culture) + "`t" + $playing + "`t" + $artist + "`t" + $title + "`t" + $duration.ToString($culture) + "`t" + $age.ToString($culture)
                if ($playing) { break }
            }
        }
    } catch { }
    [Console]::Out.WriteLine($line)
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 700
}
