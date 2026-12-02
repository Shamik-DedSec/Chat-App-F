package com.chatapp.server;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.regex.*;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class ServerGUI {
    private static final int TCP_PORT = 12346;
    private static final int WS_PORT = 8080;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    private static CopyOnWriteArrayList<ClientSession> clients = new CopyOnWriteArrayList<>();
    private static ServerSocket serverSocket;
    private static WebSocketServer wsServer;
    private static boolean isRunning = false;

    private static JTextArea logArea;
    private static JTextField messageField;
    private static JList<String> clientList;
    private static DefaultListModel<String> clientListModel;
    private static JButton startStopButton;
    private static JLabel statusLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ServerGUI::createAndShowGUI);
    }

    private static void createAndShowGUI() {
        JFrame frame = new JFrame("Chat Server (Desktop + Web)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLayout(new BorderLayout());

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        startStopButton = new JButton("Start Server");
        statusLabel = new JLabel("Server Stopped");
        statusLabel.setForeground(Color.RED);
        controlPanel.add(startStopButton);
        controlPanel.add(statusLabel);
        frame.add(controlPanel, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout());

        logArea = new JTextArea();
        logArea.setEditable(false);
        contentPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        JPanel clientPanel = new JPanel(new BorderLayout());
        clientPanel.setPreferredSize(new Dimension(220, 0));
        clientListModel = new DefaultListModel<>();
        clientList = new JList<>(clientListModel);
        clientPanel.add(new JLabel("Connected Clients:"), BorderLayout.NORTH);
        clientPanel.add(new JScrollPane(clientList), BorderLayout.CENTER);
        contentPanel.add(clientPanel, BorderLayout.EAST);

        frame.add(contentPanel, BorderLayout.CENTER);

        JPanel messagePanel = new JPanel(new BorderLayout());
        messageField = new JTextField("Type server message here...");
        messageField.setForeground(Color.GRAY);

        messageField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (messageField.getText().equals("Type server message here...")) {
                    messageField.setText("");
                    messageField.setForeground(Color.BLACK);
                }
            }
            public void focusLost(FocusEvent e) {
                if (messageField.getText().isEmpty()) {
                    messageField.setForeground(Color.GRAY);
                    messageField.setText("Type server message here...");
                }
            }
        });

        messageField.addActionListener(e -> sendServerMessage());
        JButton sendButton = new JButton("Broadcast");
        sendButton.addActionListener(e -> sendServerMessage());
        messagePanel.add(messageField, BorderLayout.CENTER);
        messagePanel.add(sendButton, BorderLayout.EAST);
        frame.add(messagePanel, BorderLayout.SOUTH);

        startStopButton.addActionListener(e -> {
            if (!isRunning) {
                startServer();
                startStopButton.setText("Stop Server");
                statusLabel.setText("Running (TCP: " + TCP_PORT + " | Web: " + WS_PORT + ")");
                statusLabel.setForeground(new Color(0, 150, 0));
            } else {
                stopServer();
                startStopButton.setText("Start Server");
                statusLabel.setText("Server Stopped");
                statusLabel.setForeground(Color.RED);
            }
        });

        frame.setVisible(true);
    }

    private static void startServer() {
        isRunning = true;

        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(TCP_PORT);
                log("Desktop TCP Server started on port " + TCP_PORT);
                while (isRunning) {
                    Socket socket = serverSocket.accept();
                    TcpClientHandler handler = new TcpClientHandler(socket);
                    clients.add(handler);
                    new Thread(handler).start();
                }
            } catch (IOException e) {
                if (isRunning) log("TCP Server error: " + e.getMessage());
            }
        }).start();

        wsServer = new WebSocketServer(new InetSocketAddress(WS_PORT)) {
            @Override
            public void onOpen(WebSocket conn, ClientHandshake handshake) {
                WebClientHandler handler = new WebClientHandler(conn);
                conn.setAttachment(handler);
                clients.add(handler);
            }

            @Override
            public void onMessage(WebSocket conn, String message) {
                WebClientHandler handler = conn.getAttachment();
                if (handler != null) {
                    handler.handleIncoming(message);
                }
            }

            @Override
            public void onClose(WebSocket conn, int code, String reason, boolean remote) {
                WebClientHandler handler = conn.getAttachment();
                if (handler != null) {
                    if (handler.getUsername() != null) {
                        broadcast(handler.getUsername() + " has left the chat", handler);
                        log(handler.getUsername() + " (Web) disconnected");
                    }
                    clients.remove(handler);
                    updateClientList();
                }
            }

            @Override
            public void onError(WebSocket conn, Exception ex) {
                log("WebSocket error: " + ex.getMessage());
            }

            @Override
            public void onStart() {
                log("WebSocket Server started on port " + WS_PORT);
            }
        };
        wsServer.start();
    }

    private static void stopServer() {
        isRunning = false;
        broadcast("[Server]: Server is shutting down...", null);

        for (ClientSession client : clients) {
            try {
                client.close();
            } catch (Exception ignored) {}
        }
        clients.clear();
        updateClientList();

        try {
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
            if (wsServer != null) wsServer.stop();
        } catch (Exception e) {
            log("Error stopping servers: " + e.getMessage());
        }
        log("Server stopped");
    }

    private static void sendServerMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && !message.equals("Type server message here...")) {
            broadcast("[Server]: " + message, null);
            log("[Server]: " + message);
            messageField.setText("");
        }
    }

    public static void broadcast(String message, ClientSession sender) {
        for (ClientSession client : clients) {
            if (client != sender && client.isAuthenticated()) {
                client.sendMessage(message);
            }
        }
    }

    public static void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public static void updateClientList() {
        SwingUtilities.invokeLater(() -> {
            clientListModel.clear();
            for (ClientSession client : clients) {
                if (client.getUsername() != null) {
                    clientListModel.addElement(client.getUsername() + " [" + client.getPlatform() + "] ✓");
                }
            }
        });
    }

    private interface ClientSession {
        String getUsername();
        String getPlatform();
        boolean isAuthenticated();
        void sendMessage(String message);
        void close() throws Exception;
    }

    private static class TcpClientHandler implements ClientSession, Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;
        private boolean authenticated = false;

        public TcpClientHandler(Socket socket) {
            this.socket = socket;
            try {
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            } catch (IOException e) {
                log("Error creating TCP handler: " + e.getMessage());
            }
        }

        public String getUsername() { return username; }
        public String getPlatform() { return "Desktop"; }
        public boolean isAuthenticated() { return authenticated; }
        public void sendMessage(String message) { out.println(message); }
        public void close() throws IOException {
            out.close();
            in.close();
            socket.close();
        }

        @Override
        public void run() {
            try {
                out.println("Enter your username:");
                String input = in.readLine();
                while (input == null || !USERNAME_PATTERN.matcher(input).matches()) {
                    out.println("Invalid username! Must be 3-20 alphanumeric characters. Try again:");
                    input = in.readLine();
                    if (input == null) break;
                }

                if (input != null) {
                    username = input;
                    authenticated = true;
                    log(username + " (Desktop) connected");
                    out.println("Welcome " + username + "!");
                    updateClientList();
                    broadcast(username + " has joined the chat", this);

                    String message;
                    while ((message = in.readLine()) != null) {
                        if (message.startsWith("/quit")) break;
                        log("[" + username + "]: " + message);
                        broadcast("[" + username + "]: " + message, this);
                    }
                }
            } catch (IOException e) {
                log("Connection error with " + username + ": " + e.getMessage());
            } finally {
                if (username != null) {
                    broadcast(username + " has left the chat", this);
                    log(username + " (Desktop) disconnected");
                }
                clients.remove(this);
                updateClientList();
                try { close(); } catch (IOException ignored) {}
            }
        }
    }

    private static class WebClientHandler implements ClientSession {
        private WebSocket conn;
        private String username;
        private boolean authenticated = false;

        public WebClientHandler(WebSocket conn) {
            this.conn = conn;
        }

        public String getUsername() { return username; }
        public String getPlatform() { return "Web"; }
        public boolean isAuthenticated() { return authenticated; }
        public void sendMessage(String message) {
            if (conn.isOpen()) conn.send(message);
        }
        public void close() {
            if (conn.isOpen()) conn.close();
        }

        public void handleIncoming(String message) {
            if (!authenticated) {
                if (USERNAME_PATTERN.matcher(message).matches()) {
                    username = message;
                    authenticated = true;
                    log(username + " (Web) connected");
                    sendMessage("Welcome " + username + "!");
                    updateClientList();
                    broadcast(username + " has joined the chat", this);
                } else {
                    sendMessage("ERROR: Invalid username! Must be 3-20 alphanumeric characters.");
                }
                return;
            }

            if (message.startsWith("/quit")) {
                close();
                return;
            }

            log("[" + username + "]: " + message);
            broadcast("[" + username + "]: " + message, this);
        }
    }
}