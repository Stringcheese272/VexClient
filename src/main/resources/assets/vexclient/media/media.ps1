# VexClient media bridge: reads commands from stdin, one per line, and answers "poll" with one JSON line.
# Uses Windows' media controls (the same ones the volume flyout shows), so it works with Spotify,
# browsers and most other players.
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, [Type]$type) {
    $task = $asTaskGeneric.MakeGenericMethod($type).Invoke($null, @($op))
    $task.Wait(5000) | Out-Null
    $task.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$asStreamForRead = [System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1 } | Select-Object -First 1
$artDir = $args[0]
$lastKey = ''
$lastArt = ''
$artTries = 0
$artChecked = [DateTime]::MinValue
$keyChanged = [DateTime]::MinValue
$artWrites = 0

function Get-Art($session, $key) {
    try {
        $props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
        if ($null -eq $props.Thumbnail) { return '' }
        $stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
        # PowerShell can't call the stream conversion directly on a WinRT object; reflection can.
        $net = $asStreamForRead.Invoke($null, @($stream))
        $memory = New-Object System.IO.MemoryStream
        $net.CopyTo($memory)
        $net.Dispose()
        $bytes = $memory.ToArray()
        # A new file name each time, so a corrected cover isn't mistaken for the old one.
        $script:artWrites++
        $path = Join-Path $artDir ('art_' + [Math]::Abs($key.GetHashCode()) + '_' + $script:artWrites + '.img')
        [System.IO.File]::WriteAllBytes($path, $bytes)
        return $path
    } catch { return '' }
}

while ($true) {
    $line = [Console]::In.ReadLine()
    if ($null -eq $line -or $line -eq 'quit') { break }
    try {
        $session = $manager.GetCurrentSession()
        if ($line -eq 'toggle' -and $session) { $null = Await ($session.TryTogglePlayPauseAsync()) ([bool]) }
        elseif ($line -eq 'next' -and $session) { $null = Await ($session.TrySkipNextAsync()) ([bool]) }
        elseif ($line -eq 'prev' -and $session) { $null = Await ($session.TrySkipPreviousAsync()) ([bool]) }
        elseif ($line.StartsWith('seek ') -and $session) {
            # Position in 100-nanosecond ticks, as Windows' media controls expect.
            $ticks = [long]$line.Substring(5) * 10000
            $null = Await ($session.TryChangePlaybackPositionAsync($ticks)) ([bool])
        }
        elseif ($line -eq 'poll') {
            if ($null -eq $session) { [Console]::Out.WriteLine('{"active":false}'); [Console]::Out.Flush(); continue }
            $props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
            $timeline = $session.GetTimelineProperties()
            $playback = $session.GetPlaybackInfo()
            $key = $session.SourceAppUserModelId + '|' + $props.Title + '|' + $props.Artist
            $now = [DateTime]::UtcNow
            if ($key -ne $lastKey) {
                $lastKey = $key; $keyChanged = $now; $artTries = 0; $artChecked = $now
                $lastArt = Get-Art $session $key
            } elseif ($lastArt -eq '' -and $artTries -lt 30 -and ($now - $artChecked).TotalSeconds -ge 1.5) {
                # Browsers often report the song before its cover is ready: keep asking for a while.
                $artTries++; $artChecked = $now
                $lastArt = Get-Art $session $key
            } elseif ($keyChanged -ne [DateTime]::MinValue -and ($now - $keyChanged).TotalSeconds -ge 4) {
                # They can also show the previous video's cover for a moment; fetch it once more.
                $keyChanged = [DateTime]::MinValue
                $fresh = Get-Art $session $key
                if ($fresh -ne '') { $lastArt = $fresh }
            }
            $out = [ordered]@{
                active   = $true
                app      = $session.SourceAppUserModelId
                title    = $props.Title
                artist   = $props.Artist
                playing  = ($playback.PlaybackStatus.ToString() -eq 'Playing')
                position = [long]$timeline.Position.TotalMilliseconds
                duration = [long]$timeline.EndTime.TotalMilliseconds
                updated  = [long]$timeline.LastUpdatedTime.ToUnixTimeMilliseconds()
                now      = [long][DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
                art      = $lastArt
            }
            [Console]::Out.WriteLine(($out | ConvertTo-Json -Compress))
            [Console]::Out.Flush()
        }
    } catch {
        if ($line -eq 'poll') { [Console]::Out.WriteLine('{"active":false}'); [Console]::Out.Flush() }
    }
}
