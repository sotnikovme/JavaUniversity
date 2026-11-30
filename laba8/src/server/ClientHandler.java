package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ClientManager clients;
    private PrintWriter output;
    private String name = "";

    public ClientHandler(Socket socket, ClientManager clients) {
        this.socket = socket;
        this.clients = clients;
    }

    public String getName() { return name; }

    void setName(String name) { this.name = name; }
    
    void send(String message) { if (output != null) output.println(message); }

    public void run() {
        try {
            BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            output = new PrintWriter(socket.getOutputStream(), true);
            output.println("NAME?");
            String requestedName = input.readLine();
            if (requestedName == null) return;
            requestedName = requestedName.trim().replace("|", "").replace(",", "");
            if (requestedName.isEmpty()) requestedName = "Гость";
            if (!clients.add(this, requestedName)) {
                output.println("ERROR|Это имя уже занято");
                return;
            }

            output.println("WELCOME|" + name);
            clients.broadcast("INFO|" + name + " подключился");
            clients.sendUserList();
            String line;
            while ((line = input.readLine()) != null) {
                if (line.startsWith("MSG|")) clients.broadcast("MSG|" + name + "|" + line.substring(4));
            }
        } catch (IOException e) {
            if (!name.isEmpty()) System.out.println("Соединение с клиентом " + name + " потеряно.");
        } finally {
            clients.remove(this);
            close();
        }
    }

    void disconnectAfterNotice() {
        try { socket.shutdownOutput(); } catch (IOException ignored) { }
    }

    private void close() {
        try { socket.close(); } catch (IOException ignored) { }
    }
}
