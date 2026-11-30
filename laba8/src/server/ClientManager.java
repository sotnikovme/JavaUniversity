package server;

import java.util.ArrayList;
import java.util.List;

public class ClientManager {
    private final List<ClientHandler> clients = new ArrayList<>();

    public synchronized boolean add(ClientHandler client, String name) {
        for (ClientHandler current : clients)
            if (current.getName().equalsIgnoreCase(name)) return false;
        client.setName(name);
        clients.add(client);
        return true;
    }

    public synchronized void remove(ClientHandler client) {
        if (clients.remove(client)) {
            broadcast("INFO|" + client.getName() + " отключился");
            sendUserList();
        }
    }

    public synchronized void broadcast(String message) {
        for (ClientHandler client : new ArrayList<>(clients)) client.send(message);
    }

    public synchronized void sendUserList() {
        StringBuilder names = new StringBuilder("USERS|");
        for (ClientHandler client : clients) {
            if (names.length() > 6) names.append(",");
            names.append(client.getName());
        }
        broadcast(names.toString());
    }

    public synchronized void printUsers() {
        System.out.println("Подключенные клиенты: " + clients.size());
        for (ClientHandler client : clients) System.out.println("- " + client.getName());
    }

    public synchronized boolean disconnect(String name) {
        for (ClientHandler client : clients) {
            if (client.getName().equalsIgnoreCase(name)) {
                client.send("KICK|Вы отключены сервером");
                client.disconnectAfterNotice();
                return true;
            }
        }
        return false;
    }
}
