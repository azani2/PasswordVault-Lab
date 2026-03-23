package fmi.passwordvault.storage;

import fmi.passwordvault.user.UserId;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class PasswordsRepository {
    private static long userSerialNum = 0;
    private final Path saveDir;
    private Map<UserId, UserVault> allPasswords;
    private static final String SEPARATOR = ",";
    private static final String USER_FILE_NAME_PREFIX = "user";
    private static final String USER_FILE_NAME_SUFFIX = ".csv";
    private static final String DIR_INIT_ERROR_MESSAGE = "Error creating directory.";
    private static final String CREATE_FILE_ERROR_MESSAGE = "Error creating file.";
    private static final String CREATE_DIR_ERROR_MESSAGE = "Error creating directory.";
    private static final String DELETE_FILE_ERROR_MESSAGE = "Error deleting file.";
    private static final String DELETE_DIR_ERROR_MESSAGE = "Error deleting directory.";
    private static final String WRITE_TO_FILE_ERROR_MESSAGE = "Error writing to file.";
    private static final String READ_FROM_FILE_ERROR_MESSAGE = "Error reading from file.";

    public PasswordsRepository(String saveDestination) {
        this.saveDir = Path.of(saveDestination);
        allPasswords = new HashMap<>();
        loadData();
    }

    private void initSaveDir() {
        if (Files.notExists(saveDir)) {
            try {
                Files.createDirectory(saveDir);
            } catch (IOException e) {
                System.out.println(DIR_INIT_ERROR_MESSAGE);
                e.printStackTrace();
            }
        } else if (!Files.isDirectory(saveDir)) {
            try {
                Files.delete(saveDir);
                Files.createDirectory(saveDir);
            } catch (IOException e) {
                System.out.println(DIR_INIT_ERROR_MESSAGE);
                e.printStackTrace();
            }
        }
    }

    private UserId readFileHeader(Path file) {
        try (var br = Files.newBufferedReader(file)) {
            String[] tokens = br.readLine().split(SEPARATOR);
            String username = tokens[0];
            int serNum = Integer.parseInt(tokens[1]);

            if (serNum >= userSerialNum) {
                userSerialNum = serNum + 1;
            }
            if (username == null || username.isEmpty()) {
                return null;
            }
            return new UserId(username);
        } catch (IOException e) {
            System.out.println(e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    private UserVault readUserDataFromFile(Path file) {
        try (var br = Files.newBufferedReader(file)) {
            StringBuilder builder = new StringBuilder();
            String line;
            boolean firstLine = true;
            while ((line = br.readLine()) != null && !line.isEmpty()) {
                if (firstLine) {
                    firstLine = false;
                    continue;
                }
                builder.append(line).append(System.lineSeparator());
            }
            return UserVault.fromCSVData(builder.toString());
        } catch (IOException e) {
            System.out.println(e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    private void loadData() {
        initSaveDir();
        this.allPasswords = new HashMap<>();

        try (var dirStream = Files.newDirectoryStream(saveDir)) {

            for (Path file : dirStream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }

                UserId currUser = readFileHeader(file);
                UserVault currUserData = readUserDataFromFile(file);

                if (currUser != null && currUserData != null) {
                    allPasswords.put(currUser, currUserData);
                }
            }
        } catch (IOException e) {
            System.out.println(READ_FROM_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void deleteUserData(UserId userId) {
        try (var dirStream = Files.newDirectoryStream(saveDir)) {
            for (Path file : dirStream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }

                UserId currUser = readFileHeader(file);
                if (userId.equals(currUser)) {
                    Files.delete(file);
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println(DELETE_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private void saveUserData(UserId userId, UserVault userVault) {
        deleteUserData(userId);
        String filename = USER_FILE_NAME_PREFIX + userSerialNum + USER_FILE_NAME_SUFFIX;
        Path userFile = Path.of(saveDir.toString(), filename);

        try {
            Files.createFile(userFile);
        } catch (IOException e) {
            System.out.println(CREATE_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }

        try (var writer = new FileWriter(userFile.toFile(), true)) {
            writer.write(userId.username() + SEPARATOR + userSerialNum + System.lineSeparator());
            writer.write(userVault.toString());
            userSerialNum++;
        } catch (IOException e) {
            System.out.println(WRITE_TO_FILE_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public boolean addPassword(UserId userId, String site, String userSiteId, String password) {
        boolean success = false;
        if (allPasswords.containsKey(userId)) {
            allPasswords.get(userId).addPassword(site, userSiteId, password);

            saveUserData(userId, allPasswords.get(userId));
            success = true;
        } else {
            UserVault newUserVault = new UserVault(new HashSet<>());
            success = newUserVault.addPassword(site, userSiteId, password);
            allPasswords.put(userId, newUserVault);

            saveUserData(userId, allPasswords.get(userId));
        }
        return success;
    }

    private void saveAllUserData() {
        try {
            if (!Files.notExists(saveDir)) {
                Files.delete(saveDir);
            }
        } catch (IOException e) {
            System.out.println(DELETE_DIR_ERROR_MESSAGE);
            e.printStackTrace();
        }

        try {
            Files.createDirectory(saveDir);
            userSerialNum = 0;
            for (var entry : allPasswords.entrySet()) {
                saveUserData(entry.getKey(), entry.getValue());
            }
        } catch (IOException e) {
            System.out.println(CREATE_DIR_ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public String getPassword(UserId userId, String site, String siteUserId) {
        if (allPasswords.get(userId).getPassword(site, siteUserId) == null) {
            return "No password for this site.";
        }
        return allPasswords.get(userId).getPassword(site, siteUserId);
    }

    public String listPasswords(UserId userId) {
        if (!allPasswords.containsKey(userId)) {
            return null;
        }
        return allPasswords.get(userId).getAllPasswords();
    }

    public String checkPassword(UserId userId, String site, String siteUsername) {
        if (!allPasswords.containsKey(userId)) {
            return null;
        }

        try {
            if (allPasswords.get(userId).checkPassword(site, siteUsername)) {
                return "Password is compromised";
            } else {
                return "Password is not compromised";
            }
        } catch (IOException e) {
            System.out.println("Error checking password.");
            e.printStackTrace();
        }
        return null;
    }

    public String listBadPasswords(UserId userId) {
        if (!allPasswords.containsKey(userId)) {
            return null;
        }

        try {
            return allPasswords.get(userId).listBadPasswords();
        } catch (IOException e) {
            System.out.println("Error checking passwords.");
            e.printStackTrace();
        }
        return  null;
    }

    public String checkPasswordExtended(UserId userId, String site, String siteUserId) {
        if (!allPasswords.containsKey(userId)) {
            return null;
        }

        try {
            String result = allPasswords.get(userId).checkPasswordExtended(site, siteUserId);
            if (result != null && !result.isEmpty()) {
                return result;
            }
        } catch (IOException e) {
            System.out.println("Error checking password.");
            e.printStackTrace();
        }
        return null;
    }
}
