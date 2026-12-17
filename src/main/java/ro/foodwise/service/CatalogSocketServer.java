package ro.foodwise.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

/** A separate Java client reads the public database catalogue over TCP. */
@Service
public class CatalogSocketServer {
    private final DatabaseDemoService database;
    private final ObjectMapper json;
    private final int configuredPort;
    private final ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor();
    private ServerSocket server;

    public CatalogSocketServer(DatabaseDemoService database, ObjectMapper json,
                               @Value("${foodwise.socket.port:19090}") int configuredPort) {
        this.database = database; this.json = json; this.configuredPort = configuredPort;
    }

    @PostConstruct public void start() throws IOException {
        server = new ServerSocket(configuredPort, 50, InetAddress.getLoopbackAddress());
        Thread.ofPlatform().daemon().name("foodwise-tcp-accept").start(() -> {
            while (!server.isClosed()) {
                try {
                    Socket socket = server.accept();
                    clients.submit(() -> serve(socket));
                } catch (IOException e) {
                    if (!server.isClosed()) org.slf4j.LoggerFactory.getLogger(getClass()).warn("TCP accept failed", e);
                }
            }
        });
    }

    private void serve(Socket socket) {
        try (socket;
             var input = new DataInputStream(socket.getInputStream());
             var output = new DataOutputStream(socket.getOutputStream())) {
            socket.setSoTimeout(3000);
            String command = input.readUTF();
            output.writeUTF(switch (command) {
                case "PRODUCTS" -> json.writeValueAsString(database.snapshot());
                case "PING" -> "PONG";
                default -> "ERROR: use PRODUCTS or PING";
            });
            output.flush();
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).debug("TCP client disconnected", e);
        }
    }

    public int port() { return server.getLocalPort(); }

    public String requestProducts() throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port());
             var output = new DataOutputStream(socket.getOutputStream());
             var input = new DataInputStream(socket.getInputStream())) {
            socket.setSoTimeout(3000);
            output.writeUTF("PRODUCTS"); output.flush();
            return input.readUTF();
        }
    }

    @PreDestroy public void shutdown() throws IOException {
        if (server != null) server.close();
        clients.shutdownNow();
    }
}
