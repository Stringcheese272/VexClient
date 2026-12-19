# VexClient clip audio: captures one audio source with Windows' WASAPI and writes it to stdout as
# packets: [8 bytes: QPC time of the first sample, in 100 ns units][4 bytes: frame count][frames *
# 4 bytes: 48 kHz stereo 16-bit PCM]. All little-endian. Status lines go to stderr.
#
#   audio.ps1 game <pid>   only the sound of process <pid> and its children (Windows 10 2004+),
#                          falling back to all desktop audio if that isn't supported
#   audio.ps1 system       everything playing on the default output device
#   audio.ps1 mic          the default microphone
param([string]$mode = 'system', [int]$targetPid = 0)

$source = @"
using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading;

public static class VexClipAudio {
    [ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")]
    class MMDeviceEnumeratorComObject { }

    [ComImport, Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMMDeviceEnumerator {
        [PreserveSig] int EnumAudioEndpoints(int dataFlow, int stateMask, out IntPtr devices);
        [PreserveSig] int GetDefaultAudioEndpoint(int dataFlow, int role, out IMMDevice device);
    }

    [ComImport, Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IMMDevice {
        [PreserveSig] int Activate(ref Guid iid, int clsCtx, IntPtr activationParams, [MarshalAs(UnmanagedType.IUnknown)] out object iface);
    }

    [ComImport, Guid("1CB9AD4C-DBFA-4c32-B178-C2F568A703B2"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IAudioClient {
        [PreserveSig] int Initialize(int shareMode, uint streamFlags, long bufferDuration, long periodicity, IntPtr format, IntPtr sessionGuid);
        [PreserveSig] int GetBufferSize(out uint frames);
        [PreserveSig] int GetStreamLatency(out long latency);
        [PreserveSig] int GetCurrentPadding(out uint padding);
        [PreserveSig] int IsFormatSupported(int shareMode, IntPtr format, out IntPtr closest);
        [PreserveSig] int GetMixFormat(out IntPtr format);
        [PreserveSig] int GetDevicePeriod(out long defaultPeriod, out long minimumPeriod);
        [PreserveSig] int Start();
        [PreserveSig] int Stop();
        [PreserveSig] int Reset();
        [PreserveSig] int SetEventHandle(IntPtr handle);
        [PreserveSig] int GetService(ref Guid iid, [MarshalAs(UnmanagedType.IUnknown)] out object service);
    }

    [ComImport, Guid("C8ADBD64-E71E-48a0-A4DE-185C395CD317"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    interface IAudioCaptureClient {
        [PreserveSig] int GetBuffer(out IntPtr data, out uint frames, out uint flags, out ulong devicePosition, out ulong qpcPosition);
        [PreserveSig] int ReleaseBuffer(uint frames);
        [PreserveSig] int GetNextPacketSize(out uint frames);
    }

    [ComImport, Guid("72A22D78-CDE4-431D-B8CC-843A71199B6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    public interface IActivateAudioInterfaceAsyncOperation {
        void GetActivateResult(out int activateResult, [MarshalAs(UnmanagedType.IUnknown)] out object activatedInterface);
    }

    [ComImport, Guid("41D949AB-9862-444A-80F6-C261334DA5EB"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    public interface IActivateAudioInterfaceCompletionHandler {
        void ActivateCompleted(IActivateAudioInterfaceAsyncOperation operation);
    }

    [ComImport, Guid("94ea2b94-e9cc-49e0-c0ff-ee64ca8f5b90"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    public interface IAgileObject { }

    public class ActivationHandler : IActivateAudioInterfaceCompletionHandler, IAgileObject {
        public readonly ManualResetEvent Done = new ManualResetEvent(false);
        public IActivateAudioInterfaceAsyncOperation Operation;
        public void ActivateCompleted(IActivateAudioInterfaceAsyncOperation operation) {
            Operation = operation;
            Done.Set();
        }
    }

    [DllImport("Mmdevapi.dll", ExactSpelling = true, PreserveSig = false)]
    static extern void ActivateAudioInterfaceAsync([MarshalAs(UnmanagedType.LPWStr)] string deviceInterfacePath, ref Guid riid, IntPtr activationParams, IActivateAudioInterfaceCompletionHandler completionHandler, out IActivateAudioInterfaceAsyncOperation operation);

    [DllImport("kernel32.dll")]
    static extern bool QueryPerformanceCounter(out long count);
    [DllImport("kernel32.dll")]
    static extern bool QueryPerformanceFrequency(out long frequency);

    const int SHARED = 0;
    const uint LOOPBACK = 0x00020000;
    const uint EVENT_CALLBACK = 0x00040000;
    const uint AUTO_CONVERT_PCM = 0x80000000;
    const uint SRC_DEFAULT_QUALITY = 0x08000000;
    const uint SILENT = 0x2;
    const int RATE = 48000;

    static Guid IID_IAudioClient = new Guid("1CB9AD4C-DBFA-4c32-B178-C2F568A703B2");
    static Guid IID_IAudioCaptureClient = new Guid("C8ADBD64-E71E-48a0-A4DE-185C395CD317");

    static IntPtr Format() {
        // WAVEFORMATEX: 48 kHz, stereo, 16-bit PCM.
        IntPtr f = Marshal.AllocHGlobal(18);
        Marshal.WriteInt16(f, 0, 1);
        Marshal.WriteInt16(f, 2, 2);
        Marshal.WriteInt32(f, 4, RATE);
        Marshal.WriteInt32(f, 8, RATE * 4);
        Marshal.WriteInt16(f, 12, 4);
        Marshal.WriteInt16(f, 14, 16);
        Marshal.WriteInt16(f, 16, 0);
        return f;
    }

    static IAudioClient ProcessLoopbackClient(int pid) {
        // AUDIOCLIENT_ACTIVATION_PARAMS: process loopback of pid and everything it started.
        IntPtr parameters = Marshal.AllocHGlobal(12);
        Marshal.WriteInt32(parameters, 0, 1);
        Marshal.WriteInt32(parameters, 4, pid);
        Marshal.WriteInt32(parameters, 8, 0);
        // PROPVARIANT holding it as a VT_BLOB.
        IntPtr variant = Marshal.AllocHGlobal(24);
        for (int i = 0; i < 24; i += 4) Marshal.WriteInt32(variant, i, 0);
        Marshal.WriteInt16(variant, 0, 65);
        Marshal.WriteInt32(variant, 8, 12);
        Marshal.WriteIntPtr(variant, 16, parameters);
        ActivationHandler handler = new ActivationHandler();
        IActivateAudioInterfaceAsyncOperation operation;
        Guid iid = IID_IAudioClient;
        ActivateAudioInterfaceAsync("VAD\\Process_Loopback", ref iid, variant, handler, out operation);
        if (!handler.Done.WaitOne(5000)) throw new Exception("process loopback activation timed out");
        int hr;
        object client;
        handler.Operation.GetActivateResult(out hr, out client);
        if (hr != 0) throw new Exception("process loopback activation failed: 0x" + hr.ToString("X8"));
        return (IAudioClient)client;
    }

    static IAudioClient EndpointClient(int dataFlow) {
        IMMDeviceEnumerator enumerator = (IMMDeviceEnumerator)new MMDeviceEnumeratorComObject();
        IMMDevice device;
        int hr = enumerator.GetDefaultAudioEndpoint(dataFlow, 0, out device);
        if (hr != 0) throw new Exception("no default " + (dataFlow == 0 ? "output" : "microphone") + " device: 0x" + hr.ToString("X8"));
        object client;
        Guid iid = IID_IAudioClient;
        hr = device.Activate(ref iid, 23, IntPtr.Zero, out client);
        if (hr != 0) throw new Exception("couldn't open the audio device: 0x" + hr.ToString("X8"));
        return (IAudioClient)client;
    }

    public static string Mode = "system";
    public static int TargetPid = 0;
    public static string Error = null;

    public static void Run() {
        Thread worker = new Thread(Capture);
        worker.SetApartmentState(ApartmentState.MTA);
        worker.IsBackground = true;
        worker.Start();
        // Stop when VexClient goes away: stdin closes then.
        try { Console.In.ReadToEnd(); } catch { }
    }

    static void Capture() {
        try {
            IAudioClient client = null;
            uint flags = AUTO_CONVERT_PCM | SRC_DEFAULT_QUALITY | EVENT_CALLBACK;
            string used = Mode;
            if (Mode == "game") {
                try {
                    client = ProcessLoopbackClient(TargetPid);
                    flags = AUTO_CONVERT_PCM | EVENT_CALLBACK | LOOPBACK;
                } catch (Exception e) {
                    Console.Error.WriteLine("game audio isn't supported here, recording all desktop audio instead (" + e.Message + ")");
                    client = null;
                    used = "system";
                }
            }
            if (client == null) {
                client = EndpointClient(used == "mic" ? 1 : 0);
                if (used != "mic") flags |= LOOPBACK;
            }
            IntPtr format = Format();
            int hr = client.Initialize(SHARED, flags, 2000000, 0, format, IntPtr.Zero);
            if (hr != 0) throw new Exception("couldn't start capturing: 0x" + hr.ToString("X8"));
            AutoResetEvent ready = new AutoResetEvent(false);
            client.SetEventHandle(ready.SafeWaitHandle.DangerousGetHandle());
            object service;
            Guid iid = IID_IAudioCaptureClient;
            hr = client.GetService(ref iid, out service);
            if (hr != 0) throw new Exception("no capture client: 0x" + hr.ToString("X8"));
            IAudioCaptureClient capture = (IAudioCaptureClient)service;
            long frequency;
            QueryPerformanceFrequency(out frequency);
            Stream output = Console.OpenStandardOutput();
            byte[] header = new byte[12];
            byte[] data = new byte[RATE * 4];
            hr = client.Start();
            if (hr != 0) throw new Exception("couldn't start the audio client: 0x" + hr.ToString("X8"));
            Console.Error.WriteLine("capturing " + used);
            while (true) {
                ready.WaitOne(20);
                uint packet;
                while (capture.GetNextPacketSize(out packet) == 0 && packet > 0) {
                    IntPtr buffer;
                    uint frames, bufferFlags;
                    ulong devicePosition, qpcPosition;
                    if (capture.GetBuffer(out buffer, out frames, out bufferFlags, out devicePosition, out qpcPosition) != 0) break;
                    int bytes = (int)frames * 4;
                    if (bytes > data.Length) data = new byte[bytes];
                    if ((bufferFlags & SILENT) != 0 || buffer == IntPtr.Zero) {
                        Array.Clear(data, 0, bytes);
                    } else {
                        Marshal.Copy(buffer, data, 0, bytes);
                    }
                    capture.ReleaseBuffer(frames);
                    long time = (long)qpcPosition;
                    if (time == 0) {
                        // No device timestamp: use now, minus how long this packet lasts.
                        long counter;
                        QueryPerformanceCounter(out counter);
                        time = (long)(counter * (10000000.0 / frequency)) - (long)frames * 10000000L / RATE;
                    }
                    BitConverter.GetBytes(time).CopyTo(header, 0);
                    BitConverter.GetBytes((int)frames).CopyTo(header, 8);
                    output.Write(header, 0, 12);
                    output.Write(data, 0, bytes);
                    output.Flush();
                }
            }
        } catch (Exception e) {
            Console.Error.WriteLine("error: " + e.Message);
            Environment.Exit(2);
        }
    }
}
"@

Add-Type -TypeDefinition $source -Language CSharp
[VexClipAudio]::Mode = $mode
[VexClipAudio]::TargetPid = $targetPid
[VexClipAudio]::Run()
