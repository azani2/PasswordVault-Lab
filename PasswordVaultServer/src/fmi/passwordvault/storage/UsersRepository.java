package fmi.passwordvault.storage;

import fmi.passwordvault.user.User;
import fmi.passwordvault.user.UserId;
import fmi.passwordvault.validation.StringValidator;

import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UsersRepository {
    private final Path saveFile;
    private List<User> users;
    private static final String FILE_NAME_ARG = "File name";
    private static final String USERNAME_ARG = "Username";
    private static final String PASSWORD_HASH_ARG = "Password hashcode";
    private static final String READ_FROM_FILE_ERROR_MESSAGE = "Error reading from file.";
    private static final String INIT_FILE_ERROR_MESSAGE = "Error creating save file.";
    private static final String WRITE_TO_FILE_ERROR_MESSAGE = "Error writing to file.";
    private static final String USER_ALREADY_EXISTS_MESSAGE = "User already exists.";
    
    public UsersRepository(String saveDestination) {
        StringValidator.assertNotNullOrEmpty(saveDestination, FILE_NAME_ARG);
        
        this.saveFile = Path.of(saveDestination);
        loadFromSaveFile();
    }

    private void initSaveFile() {
        if (Files.notExists(saveFile)) {
            try {
                Files.createFile(saveFile);
            } catch (IOException e) {
                System.out.println(INIT_FILE_ERROR_MESSAGE);
                e.printStackTrace();
            }
        }
    }
    
    private void loadFromSaveFile() {
        users = new ArrayList<>();
        initSaveFile();
        
        try (var br = Files.newBufferedReader(saveFile)) {
            String line;
            
            while ((line = br.readLine()) != null && !line.isEmpty()) {
                if (line != null && !line.isEmpty()) {
                    users.add(User.fromLine(line));
                }
            }
        } catch (IOException e) {
            System.out.println(READ_FROM_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private void writeUser(Writer wr, User user) throws IOException {
        wr.write(user.toString());
        if (!users.isEmpty()) {
            wr.write(System.lineSeparator());
        }
        wr.flush();
    }
    
    private void saveAll() {
        try (var writer = new FileWriter(saveFile.toFile(), true)) {
            for (User user : users) {
                writeUser(writer, user);
            }
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        }
    }
    
    private void saveUser(User user) {
        try (var writer = new FileWriter(saveFile.toFile(), true)) {
            writeUser(writer, user);
        } catch (IOException e) {
            System.out.println(WRITE_TO_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public boolean userExists(String username) {
        StringValidator.assertNotNullOrEmpty(username, USERNAME_ARG);

        boolean foundUser = false;
        for (User user : users) {
            if (user.userId().username().equals(username)) {
                foundUser = true;
                break;
            }
        }
        return foundUser;
    }

    public boolean hasUserWith(String username, int passwordHash)  {
        StringValidator.assertNotNullOrEmpty(username, USERNAME_ARG);

        boolean foundUser = false;
        for (User user : users) {
            if (user.userId().username().equals(username)) {
                if (user.passwordHash() == passwordHash) {
                    foundUser = true;
                }
                break;
            }
        }
        return foundUser;
    }

    public void addUser(User user) {
        if (userExists(user.userId().username())) {
            System.err.println(USER_ALREADY_EXISTS_MESSAGE);
            throw new IllegalArgumentException(USER_ALREADY_EXISTS_MESSAGE);
        }

        users.add(user);
        saveUser(user);
    }

    public Set<UserId> getUserIds() {
        if (users.isEmpty()) {
            return null;
        }
        return users.stream()
                .map(User::userId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<User> getUsersData() {
        if (users.isEmpty()) {
            return null;
        }
        return users.stream().collect(Collectors.toUnmodifiableSet());
    }
}

