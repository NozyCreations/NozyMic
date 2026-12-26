package app.nozymic;

import android.app.Activity;
import android.media.*;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class MainActivity extends Activity {
    TextView text;
    volatile ServerSocket server;
    volatile Socket client;
    String code;

    public void onCreate(Bundle b) {
        super.onCreate(b);
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder c = new StringBuilder();
        for (int i = 0; i < 12; i++) c.append(abc.charAt(r.nextInt(32)));
        code = c.toString();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(50, 120, 50, 50);
        text = new TextView(this);
        text.setTextSize(22);
        Button start = new Button(this), stop = new Button(this);
        start.setText("START SERVER");
        stop.setText("STOP SERVER");
        start.setOnClickListener(v -> start());
        stop.setOnClickListener(v -> stop());
        box.addView(text); box.addView(start); box.addView(stop);
        setContentView(box);
        show("Stopped");
    }

    public void onRequestPermissionsResult(int id, String[] p, int[] result) {
        if (result.length > 0 && result[0] == 0) start();
        else show("Microphone permission is needed");
    }

    void show(String status) {
        String ip = "not found";
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (InetAddress a : Collections.list(n.getInetAddresses()))
                    if (n.getName().startsWith("wlan") && a instanceof Inet4Address) ip = a.getHostAddress();
        } catch (SocketException ignored) {}
        String s = "NozyMic\n\nPhone IP: " + ip + "\nPairing code: " + code + "\n\n" + status;
        runOnUiThread(() -> text.setText(s));
    }

    void start() {
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 1);
            return;
        }
        if (server != null) return;
        try {
            ServerSocket s = new ServerSocket(50505);
            server = s;
            getWindow().addFlags(128); // keep screen on
            show("Waiting for connection\nMicrophone: Inactive");
            new Thread(() -> {
                while (!s.isClosed()) {
                    try (Socket k = s.accept()) {
                        client = k;
                        if (server == s && k.getInetAddress().isSiteLocalAddress()) stream(k);
                    } catch (Exception ignored) {}
                    if (server == s) show("Waiting for connection\nMicrophone: Inactive");
                }
            }).start();
        } catch (IOException e) { show("Error: " + e.getMessage()); }
    }

    byte[] hmac(byte[] key, byte[] data) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(key, "HmacSHA256"));
        return m.doFinal(data);
    }

    void stream(Socket k) throws Exception {
        k.setSoTimeout(5000);
        k.setTcpNoDelay(true);
        byte[] hello = new byte[16], theirs = new byte[16], proof = new byte[32];
        new SecureRandom().nextBytes(hello);
        k.getOutputStream().write(hello);
        DataInputStream in = new DataInputStream(k.getInputStream());
        in.readFully(theirs);
        in.readFully(proof);
        byte[] key = MessageDigest.getInstance("SHA-256").digest(code.getBytes("UTF-8"));
        byte[] both = Arrays.copyOf(hello, 33);
        System.arraycopy(theirs, 0, both, 16, 16);
        both[32] = 1;
        if (!MessageDigest.isEqual(proof, hmac(key, both))) return;
        SecretKeySpec session = new SecretKeySpec(hmac(key, Arrays.copyOf(both, 32)), "AES");
        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        int min = AudioRecord.getMinBufferSize(48000, 16, 2);
        AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 48000, 16, 2, Math.max(min, 3840));
        try {
            mic.startRecording();
            show("Connected PC: " + k.getInetAddress().getHostAddress() + "\nMicrophone: Active");
            byte[] pcm = new byte[1920];
            for (long n = 0; !k.isClosed(); n++) {
                for (int got = 0; got < 1920; ) {
                    int read = mic.read(pcm, got, 1920 - got);
                    if (read <= 0) return;
                    got += read;
                }
                byte[] nonce = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putLong(n).array();
                aes.init(Cipher.ENCRYPT_MODE, session, new GCMParameterSpec(128, nonce));
                k.getOutputStream().write(aes.doFinal(pcm));
            }
        } finally { mic.release(); }
    }

    void stop() {
        ServerSocket s = server;
        server = null;
        try { if (s != null) s.close(); if (client != null) client.close(); } catch (IOException ignored) {}
        getWindow().clearFlags(128);
        show("Stopped\nMicrophone: Inactive");
    }

    protected void onStop() { super.onStop(); stop(); }
}
