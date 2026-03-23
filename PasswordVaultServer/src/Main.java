import fmi.passwordvault.command.CommandExecutor;
import fmi.passwordvault.server.PasswordVaultServer;
import fmi.passwordvault.server.ServerController;
import fmi.passwordvault.storage.PasswordsRepository;
import fmi.passwordvault.storage.UserVault;
import fmi.passwordvault.storage.UsersRepository;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;

public class Main {
    private static final int SERVER_PORT = 8080;
    private static final String USERS_FILE = "usersData.csv";
    private static final String ERRORS_FILE = "errData.txt";
    private static final String PASSWORDS_DIR = "passwordsPerUser";
    private static final String KEY_FILE = "key.dat";
    private static final String INFO_FILE = "info.txt";

    private static void redirectSystemErr(Path file) throws IOException {
        PrintStream fileStream = new PrintStream((Files.newOutputStream(file)));
        System.setErr(fileStream);
    }

    private static void printInfo() {
        try (var br = Files.newBufferedReader(Path.of(INFO_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            System.out.println("Failed to load instructions.");
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws Exception {
        redirectSystemErr(Path.of(ERRORS_FILE));
        printInfo();

        SecretKey secretKey = null;
        //TODO: KeyStore would be better outside of lab environment
        try {
            if (Files.notExists(Path.of(KEY_FILE))) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
                keyGenerator.init(128);
                secretKey = keyGenerator.generateKey();

                Files.createFile(Path.of(KEY_FILE));
                try (var oout = new ObjectOutputStream(new FileOutputStream(KEY_FILE))) {
                    oout.writeObject(secretKey);
                } catch (IOException e) {
                    System.out.println("Error reading key from file.");
                    e.printStackTrace();
                }

            } else {

                try (var oin = new ObjectInputStream(new FileInputStream(KEY_FILE))) {
                    secretKey = (SecretKey) oin.readObject();
                } catch (IOException e) {
                    System.out.println("Error reading key from file.");
                    e.printStackTrace();
                }
            }
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }

        UserVault.initSecretKey(secretKey);

        UsersRepository usersRepository = new UsersRepository(USERS_FILE);
        PasswordsRepository usersData = new PasswordsRepository(PASSWORDS_DIR);
        CommandExecutor executor = new CommandExecutor(usersRepository, usersData);
        PasswordVaultServer server = new PasswordVaultServer(SERVER_PORT, executor);
        ServerController controller = new ServerController(server);
        controller.run();
    }
}