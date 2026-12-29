# Prints what Windows is playing, once a second: title, artist, position, length (tab separated).
# An empty line means that nothing is playing.
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($operation, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
    $task.Wait() | Out-Null
    $task.Result
}
$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$propertiesType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
$manager = Await ($managerType::RequestAsync()) $managerType
while ($true) {
    $line = ''
    try {
        $session = $manager.GetCurrentSession()
        if ($session -and $session.GetPlaybackInfo().PlaybackStatus -eq 'Playing') {
            $media = Await ($session.TryGetMediaPropertiesAsync()) $propertiesType
            $time = $session.GetTimelineProperties()
            $length = [int]$time.EndTime.TotalSeconds
            $position = [int]($time.Position.TotalSeconds + ([DateTimeOffset]::Now - $time.LastUpdatedTime).TotalSeconds)
            if ($position -gt $length) { $position = $length }
            $line = "$($media.Title)`t$($media.Artist)`t$position`t$length"
        }
    } catch { }
    # Fails when the game is closed and nobody reads the pipe: the script ends then.
    try { [Console]::Out.WriteLine($line); [Console]::Out.Flush() } catch { exit }
    Start-Sleep -Seconds 1
}
