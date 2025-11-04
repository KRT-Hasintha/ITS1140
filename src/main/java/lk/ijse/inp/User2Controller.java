package lk.ijse.inp;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.file.Files;

public class User2Controller {

    @FXML
    private Button btnConnect;

    @FXML
    private Button btnDisconnect;

    @FXML
    private ImageView imageView;

    @FXML
    private TextArea txtArea;

    @FXML
    private TextField txtMessage;

    private Socket socket;
    private DataInputStream dataInputStream;
    private DataOutputStream dataOutputStream;
    private Thread listenerThread;
    private volatile boolean running = false;

    @FXML
    void connectOnAction(ActionEvent event) {
        try {
            socket = new Socket("localhost", 5000);
            dataInputStream = new DataInputStream(socket.getInputStream());
            dataOutputStream = new DataOutputStream(socket.getOutputStream());
            running = true;

            listenerThread = new Thread(this::listenForMessages);
            listenerThread.start();

            txtArea.appendText(" Connected to Server\n");

            btnConnect.setDisable(true);
            btnDisconnect.setDisable(false);

        } catch (IOException e) {
            txtArea.appendText(" Connection failed: " + e.getMessage() + "\n");
        }
    }

    @FXML
    void disconnectOnAction(ActionEvent event) {
        try {
            running = false;
            if (socket != null && !socket.isClosed()) socket.close();

            btnConnect.setDisable(false);
            btnDisconnect.setDisable(true);

            txtArea.appendText(" Disconnected from Server\n");

        } catch (IOException e) {
            txtArea.appendText(" Error while disconnecting: " + e.getMessage() + "\n");
        }
    }

    private void listenForMessages() {
        try {
            while (running && socket != null && !socket.isClosed()) {
                String message = dataInputStream.readUTF();

                Platform.runLater(() -> txtArea.appendText(message + "\n"));
            }
        } catch (IOException e) {
            Platform.runLater(() -> txtArea.appendText(" Connection closed.\n"));
        }
    }

    @FXML
    void sendImageOnAction(ActionEvent event) {
        if (socket == null || socket.isClosed()) {
            txtArea.appendText(" Not connected to server!\n");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        File file = fileChooser.showOpenDialog(new Stage());
        if (file != null) {
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                dataOutputStream.writeUTF("IMAGE");
                dataOutputStream.writeInt(bytes.length);
                dataOutputStream.write(bytes);
                dataOutputStream.flush();

                txtArea.appendText(" Image sent to Server\n");

            } catch (IOException e) {
                txtArea.appendText(" Failed to send image\n");
            }
        }
    }

    @FXML
    void sendOnAction(ActionEvent event) {
        if (socket == null || socket.isClosed()) {
            txtArea.appendText(" Not connected to server!\n");
            return;
        }

        try {
            String msg = txtMessage.getText().trim();
            if (!msg.isEmpty()) {
                dataOutputStream.writeUTF(msg);
                dataOutputStream.flush();
                txtMessage.clear();
            }
        } catch (IOException e) {
            txtArea.appendText(" Failed to send message\n");
        }
    }
}
