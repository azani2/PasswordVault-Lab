import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class PasswordVaultClient {
    private static final String SERVER_NAME = "localhost";
    private static final int SERVER_PORT = 8080;
    private static final String ERROR_FILE_NAME = "clientErr.txt";
    private static final String SEPARATOR = " ";
    private static final String INFO_FILE = "info.txt";

    private static void redirectSystemErr(Path file) throws IOException {
        PrintStream fileStream = new PrintStream(Files.newOutputStream(file));
        System.setErr(fileStream);
    }

    private static void printInfo() {
        try (var br = Files.newBufferedReader(Path.of(INFO_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            System.out.println("Failed to load instructions. See \"info.txt\" to learn how to use the client.");
            e.printStackTrace();
        }
    }

    private static String constructInitSessionRequest(String username, String password, String requestType) {
        if (username == null || password == null || username.isEmpty() || password.isEmpty()) {
            return "Invalid credentials.";
        }
        return requestType + SEPARATOR + username + SEPARATOR + password;
    }

    private static String addUserNamePrefix(String username, String command) {
        return username + SEPARATOR + command;
    }

    private static String attemptInitSessionWith(String requestType, Scanner scanner,
                                                 PrintWriter writer, BufferedReader reader) throws IOException {
        String username = "";
        String password;
        String reply = "";
        String deniedStatus = "401";
        String responseStatus  = deniedStatus;

        while (responseStatus.equals(deniedStatus)) {
            System.out.printf("To exit %s prompt, type \"exit-prompt\"%n", requestType);
            System.out.println("Enter username:");
            username = scanner.nextLine();
            System.out.println("Enter password:");
            password = scanner.nextLine();

            if (username.equals("exit-prompt") || password.equals("exit-prompt")) {
                return null;
            }
            String request = constructInitSessionRequest(username, password, requestType);

            if (request.equals("Invalid credentials.")) {
                continue;
            }

            writer.println(addUserNamePrefix(username, request));
            reply = reader.readLine();
            responseStatus = reply.split(SEPARATOR)[0];
            if (responseStatus.equals(deniedStatus)) {
                System.out.println(reply.substring(4));
            }
        }
        System.out.println(reply);
        return username;
    }

    public static void main(String[] args) throws IOException {
        redirectSystemErr(Path.of(ERROR_FILE_NAME));
        printInfo();

        try (SocketChannel socketChannel = SocketChannel.open();
             PrintWriter writer = new PrintWriter(Channels.newWriter(socketChannel, StandardCharsets.UTF_8), true);
             BufferedReader reader = new BufferedReader(Channels.newReader(socketChannel, StandardCharsets.UTF_8));
             Scanner scanner = new Scanner(System.in)) {

            socketChannel.connect(new InetSocketAddress(SERVER_NAME, SERVER_PORT));
            String currentWorkingUser = null;

            while (currentWorkingUser == null) {
                System.out.println("Login or register to begin using the client.");
                String command = scanner.nextLine();

                switch(command) {
                    case "login" ->
                            currentWorkingUser = attemptInitSessionWith("login", scanner, writer, reader);
                    case "register" ->
                            currentWorkingUser = attemptInitSessionWith("register", scanner, writer, reader);
                    case "exit-prompt" -> {
                        return;
                    }
                    default -> System.out.println("Invalid command.");
                }
            }

            String command = "";
            while (true) {
                System.out.println("Enter command:");
                command = scanner.nextLine();

                if (command.equals("login") || command.equals("register")) {
                    System.out.println("Invalid command.");
                    continue;
                }

                if (command.equals("exit")) {
                    break;
                }

                writer.println(addUserNamePrefix(currentWorkingUser, command));

                String reply;
                while ((reply = reader.readLine()) != null) {
                    if (reply.isEmpty()) {
                        break;
                    }
                    System.out.println(reply);
                }
                System.out.println(reply);
            }

        } catch (IOException e) {
            System.out.println("There is a problem with network communication. " +
                    "Please contact system administrator and check logs in " +
                    ERROR_FILE_NAME);
            e.printStackTrace();
        }
    }

}