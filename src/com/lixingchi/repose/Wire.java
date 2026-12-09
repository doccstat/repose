package com.lixingchi.repose;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public final class Wire {
    static final String SOCKET = "com.lixingchi.repose.engine.v1";
    static final int LIMIT = 32768;
    public static JSONObject read(InputStream stream) throws Exception {
        DataInputStream input = new DataInputStream(stream);
        int size = input.readInt();
        if (size < 2 || size > LIMIT) throw new IOException("invalid_frame");
        byte[] bytes = new byte[size]; input.readFully(bytes);
        return new JSONObject(new String(bytes, StandardCharsets.UTF_8));
    }
    public static void write(OutputStream stream, JSONObject message) throws Exception {
        byte[] bytes = message.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > LIMIT) throw new IOException("invalid_frame");
        DataOutputStream output = new DataOutputStream(stream);
        output.writeInt(bytes.length); output.write(bytes); output.flush();
    }
    private static void connect(LocalSocket socket) throws IOException {
        socket.connect(new LocalSocketAddress(SOCKET));
        if (socket.getPeerCredentials().getUid() != 0) throw new SecurityException("untrusted_engine");
    }
    private static JSONObject exchange(LocalSocket socket, JSONObject message, int timeoutMillis) throws Exception {
        socket.setSoTimeout(timeoutMillis);
        write(socket.getOutputStream(), message);
        return read(socket.getInputStream());
    }
    private static JSONObject checked(JSONObject reply) throws IOException {
        if (!reply.optBoolean("ok")) throw new IOException(reply.optString("error", "engine_error"));
        return reply;
    }
    public static JSONObject call(JSONObject message) throws Exception {
        try (LocalSocket socket = new LocalSocket()) {
            connect(socket);
            return checked(exchange(socket, message, 5000));
        }
    }
    static boolean powerMenu(String action) throws Exception {
        try (LocalSocket socket = new LocalSocket()) {
            try { connect(socket); } catch (IOException | SecurityException offline) { return true; }
            // QuietMode's worker and AndroidDevice's stop verification can take up to 30 s together.
            return powerMenuReply(exchange(socket, new JSONObject().put("op", "power_menu").put("action", action), 40000));
        }
    }
    static boolean powerMenuReply(JSONObject reply) throws Exception {
        // A pre-power-menu engine can decline the new hook operation during an in-place upgrade.
        String error = reply.optString("error");
        if (!reply.optBoolean("ok") && (error.equals("forbidden") || error.equals("unknown_operation"))) return true;
        return checked(reply).getBoolean("proceed");
    }
    private Wire() { }
}
