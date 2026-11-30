package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private final int port;
    private final ClientManager clients = new ClientManager();
    private ServerSocket serverSocket;

    public ChatServer(int port) { this.port = port; }

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        new ChatServer(port).start();
    }

    private void start() {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("Чат-сервер запущен на порту " + port);
            System.out.println("Команды: list, kick <имя>, exit");
            new Thread(new ServerConsole(clients, this), "server-console").start();
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                new Thread(new ClientHandler(socket, clients), "client-handler").start();
            }
        } catch (IOException e) {
            if (serverSocket != null && serverSocket.isClosed()) System.out.println("Сервер остановлен.");
            else System.out.println("Ошибка сервера: " + e.getMessage());
        }
    }

    void stop() {
        try { if (serverSocket != null) serverSocket.close(); }
        catch (IOException e) { System.out.println("Ошибка остановки сервера: " + e.getMessage()); }
    }
}
