package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ChatConnection {
    public interface Listener {
        void onMessage(String message);
        void onDisconnected(String reason);
    }

    private Socket socket;
    private PrintWriter output;

    public String connect(String host, int port, String requestedName, Listener listener) throws IOException {
        socket = new Socket(host, port);
        BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        output = new PrintWriter(socket.getOutputStream(), true);
        if (!"NAME?".equals(input.readLine())) throw new IOException("Некорректный ответ сервера");
        output.println(requestedName);
        String response = input.readLine();
        if (response == null) throw new IOException("Сервер закрыл соединение");
        if (response.startsWith("ERROR|")) throw new IOException(response.substring(6));
        if (!response.startsWith("WELCOME|")) throw new IOException("Не удалось подключиться");

        Thread reader = new Thread(() -> readMessages(input, listener), "chat-reader");
        reader.setDaemon(true);
        reader.start();
        return response.substring(8);
    }

    private void readMessages(BufferedReader input, Listener listener) {
        try {
            String message;
            while ((message = input.readLine()) != null) listener.onMessage(message);
            listener.onDisconnected("Соединение с сервером закрыто.");
        } catch (IOException e) {
            listener.onDisconnected("Связь с сервером потеряна: " + e.getMessage());
        }
    }

    public void sendMessage(String message) {
        if (output != null) output.println("MSG|" + message);
    }

    public boolean isConnected() { return socket != null && !socket.isClosed(); }

    public void disconnect() {
        if (output != null) output.println("BYE");
        closeSocket();
    }

    private void closeSocket() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
        socket = null;
        output = null;
    }
}
