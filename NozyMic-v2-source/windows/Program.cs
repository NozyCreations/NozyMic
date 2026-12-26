using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using NAudio.CoreAudioApi;
using NAudio.Wave;

// WinForms needs a single-threaded apartment
Thread.CurrentThread.SetApartmentState(ApartmentState.Unknown);
Thread.CurrentThread.SetApartmentState(ApartmentState.STA);
ApplicationConfiguration.Initialize();
var form = new Form { Text = "NozyMic", ClientSize = new(320, 300), BackColor = Color.Black, ForeColor = Color.White };
var ip = new TextBox { PlaceholderText = "Phone IP, e.g. 192.168.1.100" };
var code = new TextBox { PlaceholderText = "Pairing code from phone" };
var button = new Button { Text = "CONNECT", BackColor = Color.BlueViolet, FlatStyle = FlatStyle.Flat };
var status = new Label { Text = "Disconnected" };
var level = new ProgressBar { Maximum = 32768 };
var mute = new CheckBox { Text = "Mute" };
int y = 15;
foreach (Control c in new Control[] { ip, code, button, status, level, mute }) {
    c.SetBounds(20, y, 280, 32); y += 45; form.Controls.Add(c);
}
CancellationTokenSource? cts = null;

button.Click += async (_, _) => {
    if (cts != null) { cts.Cancel(); return; }
    cts = new(); button.Text = "DISCONNECT";
    var token = cts.Token;
    try {
        var cable = new MMDeviceEnumerator().EnumerateAudioEndPoints(DataFlow.Render, DeviceState.Active)
            .FirstOrDefault(d => d.FriendlyName.StartsWith("CABLE Input"))
            ?? throw new Exception("VB-CABLE is not installed (see README).");
        var buffer = new BufferedWaveProvider(new WaveFormat(48000, 16, 1)) { DiscardOnBufferOverflow = true };
        using var output = new WasapiOut(cable, AudioClientShareMode.Shared, true, 60);
        output.Init(buffer); output.Play();
        var key = SHA256.HashData(Encoding.UTF8.GetBytes(code.Text.Trim().ToUpperInvariant()));
        while (!token.IsCancellationRequested) {
            try {
                status.Text = "Connecting...";
                using var tcp = new TcpClient();
                await tcp.ConnectAsync(ip.Text.Trim(), 50505, token);
                var s = tcp.GetStream();
                var hello = new byte[16];
                await s.ReadExactlyAsync(hello, token);
                var mine = RandomNumberGenerator.GetBytes(16);
                var both = hello.Concat(mine).ToArray();
                await s.WriteAsync(mine, token);
                await s.WriteAsync(HMACSHA256.HashData(key, both.Append((byte)1).ToArray()), token);
                using var aes = new AesGcm(HMACSHA256.HashData(key, both), 16);
                var packet = new byte[1936]; var pcm = new byte[1920]; var nonce = new byte[12];
                for (long n = 0; ; n++) {
                    using var limit = CancellationTokenSource.CreateLinkedTokenSource(token);
                    limit.CancelAfter(4000);
                    await s.ReadExactlyAsync(packet, limit.Token);
                    BitConverter.TryWriteBytes(nonce, n);
                    aes.Decrypt(nonce, packet.AsSpan(0, 1920), packet.AsSpan(1920), pcm);
                    int peak = 0;
                    for (int i = 0; i < 1920; i += 2) peak = Math.Max(peak, Math.Abs((int)BitConverter.ToInt16(pcm, i)));
                    if (mute.Checked) { Array.Clear(pcm); peak = 0; }
                    if (buffer.BufferedDuration.TotalMilliseconds > 150) buffer.ClearBuffer();
                    buffer.AddSamples(pcm, 0, 1920);
                    level.Value = Math.Min(peak, 32768); status.Text = "Connected";
                }
            } catch (Exception e) when (!token.IsCancellationRequested) {
                status.Text = "Connection failed: check IP, code, Wi-Fi. Retrying...";
                System.Diagnostics.Debug.WriteLine(e);
                await Task.Delay(2000, token);
            }
        }
    } catch (OperationCanceledException) { status.Text = "Disconnected"; }
    catch (Exception e) { status.Text = "Disconnected"; if (!token.IsCancellationRequested) MessageBox.Show(e.Message, "NozyMic"); }
    if (token.IsCancellationRequested) status.Text = "Disconnected";
    cts = null; button.Text = "CONNECT"; level.Value = 0;
};
form.Icon = Icon.ExtractAssociatedIcon(Environment.ProcessPath!);
Application.Run(form);
