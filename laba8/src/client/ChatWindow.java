package client;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

public class ChatWindow extends JFrame {
    private final JTextField hostField = new JTextField("localhost", 10);
    private final JTextField portField = new JTextField("5000", 5);
    private final JTextField nameField = new JTextField("Гость", 10);
    private final JButton connectButton = new JButton("Подключиться");
    private final JButton disconnectButton = new JButton("Отключиться");
    private final JButton sendButton = new JButton("Отправить");
    private final JTextField messageField = new JTextField();
    private final JTextArea messages = new JTextArea();
    private final DefaultListModel<String> userModel = new DefaultListModel<>();
    private ChatConnection connection;

    public ChatWindow() {
        super("Простой чат");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);
        messages.setEditable(false);

        JPanel connectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connectionPanel.add(new JLabel("Сервер:")); connectionPanel.add(hostField);
        connectionPanel.add(new JLabel("Порт:")); connectionPanel.add(portField);
        connectionPanel.add(new JLabel("Имя:")); connectionPanel.add(nameField);
        connectionPanel.add(connectButton); connectionPanel.add(disconnectButton);

        JSplitPane chatPanel = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(messages), new JScrollPane(new JList<>(userModel)));
        chatPanel.setResizeWeight(0.75);
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(connectionPanel, BorderLayout.NORTH);
        add(chatPanel, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        connectButton.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> disconnect());
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { disconnect(); dispose(); }
        });
        setConnected(false);
    }

    private void connect() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            connection = new ChatConnection();
            String actualName = connection.connect(hostField.getText().trim(), port,
                    nameField.getText().trim(), new ChatConnection.Listener() {
                        public void onMessage(String message) {
                            SwingUtilities.invokeLater(() -> handleServerMessage(message));
                        }
                        public void onDisconnected(String reason) {
                            SwingUtilities.invokeLater(() -> connectionLost(reason));
                        }
                    });
            nameField.setText(actualName);
            setConnected(true);
            addMessage("Вы подключились как " + actualName);
        } catch (NumberFormatException e) {
            showError("Порт должен быть числом.");
        } catch (IOException e) {
            if (connection != null) connection.disconnect();
            connection = null;
            showError("Не удалось подключиться: " + e.getMessage());
        }
    }

    private void handleServerMessage(String line) {
        if (line.startsWith("USERS|")) {
            userModel.clear();
            String list = line.substring(6);
            if (!list.isEmpty()) for (String user : list.split(",")) userModel.addElement(user);
        } else if (line.startsWith("MSG|")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3) addMessage(parts[1] + ": " + parts[2]);
        } else if (line.startsWith("INFO|")) {
            addMessage("* " + line.substring(5));
        } else if (line.startsWith("KICK|")) {
            showError(line.substring(5));
            disconnect();
        }
    }

    private void sendMessage() {
        String text = messageField.getText().trim();
        if (connection == null || text.isEmpty()) return;
        connection.sendMessage(text);
        messageField.setText("");
    }

    private void disconnect() {
        boolean wasConnected = connection != null;
        if (connection != null) connection.disconnect();
        connection = null;
        setConnected(false);
        userModel.clear();
        if (wasConnected) addMessage("Вы отключились от чата.");
    }

    private void connectionLost(String reason) {
        if (connection == null) return;
        connection.disconnect();
        connection = null;
        setConnected(false);
        userModel.clear();
        showError(reason);
    }

    private void addMessage(String text) { messages.append(text + "\n"); }
    private void showError(String text) {
        JOptionPane.showMessageDialog(this, text, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    private void setConnected(boolean connected) {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        sendButton.setEnabled(connected);
        messageField.setEnabled(connected);
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        nameField.setEnabled(!connected);
    }
}
