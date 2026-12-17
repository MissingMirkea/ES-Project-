import java.io.*;
import java.net.*;

/** Run while FoodWise is running: java tools/SocketClient.java [port] [PRODUCTS|PING] */
public class SocketClient {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19090;
        String command = args.length > 1 ? args[1] : "PRODUCTS";
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port);
             var output = new DataOutputStream(socket.getOutputStream());
             var input = new DataInputStream(socket.getInputStream())) {
            socket.setSoTimeout(3000);
            output.writeUTF(command); output.flush();
            System.out.println(input.readUTF());
        }
    }
}
