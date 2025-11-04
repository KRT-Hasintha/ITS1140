package lk.ijse.inp;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class Servercontroller {

    @FXML
    private ImageView imageView;

    @FXML
    private TextArea txtArea;

    @FXML
    private TextField txtMessage;

    private ServerSocket serverSocket;
    private final List<ClientHandler> clients = new ArrayList<>();
    private int clientCount = 0;

    public void initialize() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(5000);
                Platform.runLater(() -> txtArea.appendText(" Server started on port 5000\n"));

                while (true) {
                    Socket socket = serverSocket.accept();
                    clientCount++;
                    String clientName = "Client " + clientCount;

                    Platform.runLater(() ->
                            txtArea.appendText( clientName + " connected.\n")
                    );

                    ClientHandler handler = new ClientHandler(socket, clientName);
                    clients.add(handler);
                    handler.start();
                }
            } catch (IOException e) {
                Platform.runLater(() ->
                        txtArea.appendText("Server stopped: " + e.getMessage() + "\n"));
            }
        }).start();
    }

    @FXML
    void sendOnAction() {
        try {
            String msg = txtMessage.getText().trim();
            if (!msg.isEmpty()) {
                broadcastMessage("Server: " + msg);
                txtArea.appendText("Server: " + msg + "\n");
                txtMessage.clear();
            }
        } catch (Exception e) {
            txtArea.appendText(" Error sending server message\n");
        }
    }

    private void broadcastMessage(String message) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    class ClientHandler extends Thread {
        private final Socket socket;
        private final String clientName;
        private DataInputStream input;
        private DataOutputStream output;

        public ClientHandler(Socket socket, String clientName) {
            this.socket = socket;
            this.clientName = clientName;
        }

        @Override
        public void run() {
            try {
                input = new DataInputStream(socket.getInputStream());
                output = new DataOutputStream(socket.getOutputStream());

                while (true) {
                    String msg = input.readUTF();

                    if (msg.equalsIgnoreCase("IMAGE")) {
                        int length = input.readInt();
                        byte[] data = new byte[length];
                        input.readFully(data);
                        Platform.runLater(() -> {
                            ByteArrayInputStream bais = new ByteArrayInputStream(data);
                            Image image = new Image(bais);
                            imageView.setImage(image);
                            txtArea.appendText( clientName + " send a image\n");
                        });


                        for (ClientHandler c : clients) {
                            if (c != this) c.sendImage(data);
                        }

                    } else {
                        String finalMsg = clientName + ": " + msg;
                        Platform.runLater(() -> txtArea.appendText(finalMsg + "\n"));
                        broadcastMessage(finalMsg);
                    }
                }

            } catch (IOException e) {
                Platform.runLater(() -> txtArea.appendText(  clientName + " disconnected.\n"));
                clients.remove(this);
            }
        }

        public void sendMessage(String msg) {
            try {
                if (output != null) {
                    output.writeUTF(msg);
                    output.flush();
                }
            } catch (IOException ignored) {
            }
        }

        public void sendImage(byte[] data) {
            try {
                output.writeUTF("IMAGE");
                output.writeInt(data.length);
                output.write(data);
                output.flush();
            } catch (IOException ignored) {
            }
        }
    }
}
