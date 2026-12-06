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
# The playing app's own volume, as in Windows' volume mixer (the media controls above have none).
$mixer = $true
try {
Add-Type -TypeDefinition @"
using System; using System.Collections.Generic; using System.Diagnostics; using System.Runtime.InteropServices;
namespace VexAudio {
  [ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class MMDeviceEnumeratorCom {}
  [ComImport, Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface IMMDeviceEnumerator { int EnumAudioEndpoints(int flow, int mask, out IntPtr devices); [PreserveSig] int GetDefaultAudioEndpoint(int flow, int role, out IMMDevice device); }
  [ComImport, Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface IMMDevice { [PreserveSig] int Activate(ref Guid iid, int context, IntPtr parameters, [MarshalAs(UnmanagedType.IUnknown)] out object result); }
  [ComImport, Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface IAudioSessionManager2 { int GetAudioSessionControl(IntPtr a, int b, out IntPtr c); int GetSimpleAudioVolume(IntPtr a, int b, out IntPtr c); [PreserveSig] int GetSessionEnumerator(out IAudioSessionEnumerator sessions); }
  [ComImport, Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface IAudioSessionEnumerator { [PreserveSig] int GetCount(out int count); [PreserveSig] int GetSession(int index, out IAudioSessionControl2 session); }
  [ComImport, Guid("BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface IAudioSessionControl2 {
    int GetState(out int state); int GetDisplayName(out IntPtr name); int SetDisplayName(IntPtr name, ref Guid context); int GetIconPath(out IntPtr path); int SetIconPath(IntPtr path, ref Guid context);
    int GetGroupingParam(out Guid group); int SetGroupingParam(ref Guid group, ref Guid context); int RegisterAudioSessionNotification(IntPtr n); int UnregisterAudioSessionNotification(IntPtr n);
    int GetSessionIdentifier(out IntPtr id); int GetSessionInstanceIdentifier(out IntPtr id); [PreserveSig] int GetProcessId(out uint pid); }
  [ComImport, Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
  interface ISimpleAudioVolume { [PreserveSig] int SetMasterVolume(float level, ref Guid context); [PreserveSig] int GetMasterVolume(out float level); }
  public static class Mixer {
    // "Spotify.exe", "chrome.exe" or a store app's "Publisher.App_id!Spotify": the process name to look for.
    static string ProcessName(string app) {
      string name = app ?? "";
      int bang = name.LastIndexOf('!'); if (bang >= 0) name = name.Substring(bang + 1);
      if (name.EndsWith(".exe", StringComparison.OrdinalIgnoreCase)) name = name.Substring(0, name.Length - 4);
      return name;
    }
    static List<ISimpleAudioVolume> Find(string app) {
      var found = new List<ISimpleAudioVolume>();
      string name = ProcessName(app);
      if (name.Length == 0) return found;
      var devices = (IMMDeviceEnumerator)new MMDeviceEnumeratorCom();
      IMMDevice device; if (devices.GetDefaultAudioEndpoint(0, 1, out device) != 0) return found;
      Guid iid = typeof(IAudioSessionManager2).GUID; object manager;
      if (device.Activate(ref iid, 23, IntPtr.Zero, out manager) != 0) return found;
      IAudioSessionEnumerator sessions; if (((IAudioSessionManager2)manager).GetSessionEnumerator(out sessions) != 0) return found;
      int count; sessions.GetCount(out count);
      for (int i = 0; i < count; i++) {
        IAudioSessionControl2 session; uint pid;
        if (sessions.GetSession(i, out session) != 0 || session.GetProcessId(out pid) != 0 || pid == 0) continue;
        string process; try { process = Process.GetProcessById((int)pid).ProcessName; } catch { continue; }
        if (string.Equals(process, name, StringComparison.OrdinalIgnoreCase)) found.Add((ISimpleAudioVolume)session);
      }
      return found;
    }
    /** The app's volume (0..1), or -1 when it has no sound in the mixer. */
    public static float Get(string app) { foreach (var v in Find(app)) { float level; if (v.GetMasterVolume(out level) == 0) return level; } return -1; }
    public static void Set(string app, float level) { Guid none = Guid.Empty; foreach (var v in Find(app)) v.SetMasterVolume(Math.Max(0f, Math.Min(1f, level)), ref none); }
  }
}
"@
} catch { $mixer = $false }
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
        elseif ($line.StartsWith('volume ') -and $session -and $mixer) {
            [VexAudio.Mixer]::Set($session.SourceAppUserModelId, [float]::Parse($line.Substring(7), [Globalization.CultureInfo]::InvariantCulture))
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
                volume   = $(if ($mixer) { try { [double][VexAudio.Mixer]::Get($session.SourceAppUserModelId) } catch { -1 } } else { -1 })
            }
            [Console]::Out.WriteLine(($out | ConvertTo-Json -Compress))
            [Console]::Out.Flush()
        }
    } catch {
        if ($line -eq 'poll') { [Console]::Out.WriteLine('{"active":false}'); [Console]::Out.Flush() }
    }
}
