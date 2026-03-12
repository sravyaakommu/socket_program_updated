import java.io.*;
import java.net.*;
import java.util.*;

public class MessengerServer {

    private static final int PORT = 6031;

    // Store connected clients
    private static Map<String, ClientHandler> clients =
            Collections.synchronizedMap(new HashMap<>());

    public static void main(String[] args) {

        System.out.println("Messenger Server started on port " + PORT);

        try {

            ServerSocket server = new ServerSocket(PORT);

            while (true) {

                Socket socket = server.accept();

                ClientHandler handler = new ClientHandler(socket);
                handler.start();
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e);
        }
    }

    // Broadcast message to all clients
    public static void broadcast(String message) {

        synchronized (clients) {

            for (ClientHandler client : clients.values()) {
                client.sendMessage(message);
            }
        }
    }

    // Send private message
    public static void privateMessage(String sender, String target, String text) {

        ClientHandler client = clients.get(target);

        if (client != null) {
            client.sendMessage("(Private) " + sender + ": " + text);
        }
    }

    // Force close a client
    public static void forceClose(String name) {

        ClientHandler client = clients.get(name);

        if (client != null) {

            client.sendMessage("You have been removed by the server.");

            try {
                client.socket.close();
            } catch (IOException e) {}

            clients.remove(name);

            broadcast(name + " was removed from the chat.");
        }
    }

    // Client Thread
    static class ClientHandler extends Thread {

        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String name;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {

            try {

                in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                out = new PrintWriter(socket.getOutputStream(), true);

                out.println("Enter your name:");
                name = in.readLine();

                clients.put(name, this);

                System.out.println(name + " joined from " +
                        socket.getInetAddress());

                broadcast(name + " joined the chat");

                String msg;

                while ((msg = in.readLine()) != null) {

                    // Broadcast message
                    if (msg.startsWith("BROADCAST:")) {

                        String text = msg.substring(10);
                        broadcast(name + ": " + text);
                    }

                    // Private message
                    else if (msg.startsWith("MSG:")) {

                        String[] parts = msg.split(":", 3);

                        String target = parts[1];
                        String text = parts[2];

                        privateMessage(name, target, text);
                    }

                    // Force close client
                    else if (msg.startsWith("KICK:")) {

                        String target = msg.substring(5);
                        forceClose(target);
                    }

                    // Exit
                    else if (msg.equals("EXIT")) {
                        break;
                    }
                }

            } catch (IOException e) {
                System.out.println("Connection error");
            }

            finally {

                try {
                    socket.close();
                } catch (IOException e) {}

                clients.remove(name);

                broadcast(name + " left the chat");

                System.out.println(name + " disconnected");
            }
        }

        public void sendMessage(String msg) {
            out.println(msg);
        }
    }
}