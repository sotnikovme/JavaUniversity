package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class ServerConsole implements Runnable {
    private final ClientManager clients;
    private final ChatServer server;

    public ServerConsole(ClientManager clients, ChatServer server) {
        this.clients = clients;
        this.server = server;
    }

    public void run() {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in));
        try {
            String command;
            while ((command = input.readLine()) != null) {
                if (command.equalsIgnoreCase("list")) clients.printUsers();
                else if (command.toLowerCase().startsWith("kick ")) {
                    String name = command.substring(5).trim();
                    if (!clients.disconnect(name)) System.out.println("Клиент не найден: " + name);
                    else System.out.println("Клиент отключен: " + name);
                } else if (command.equalsIgnoreCase("exit")) {
                    server.stop();
                    return;
                } else if (!command.trim().isEmpty()) {
                    System.out.println("Команды: list, kick <имя>, exit");
                }
            }
        } catch (IOException e) {
            System.out.println("Ошибка чтения команды: " + e.getMessage());
        }
    }
}
