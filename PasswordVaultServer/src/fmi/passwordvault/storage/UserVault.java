package fmi.passwordvault.storage;

import com.enzoic.client.CheckPasswordExResponse;
import com.enzoic.client.Enzoic;
import fmi.passwordvault.algorithm.Rijndael;
import fmi.passwordvault.password.Password;
import fmi.passwordvault.validation.StringValidator;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public class UserVault {
    private Set<Password> passwords;
    private static Rijndael rijndael;
    private Enzoic enzoic;
    private static final String API_KEY = "82f50707808347329db840b178eb4e44";
    private static final String API_SECRET = "PjtBSPRJ&?U?2DBU+!kYs2*Gdg7-Nr#+";
    private static final String SEPARATOR = ",";
    private static final String SITE_ARG = "Site name";
    private static final String SITE_USER_ID = "Site user id";
    private static final String PASSWORD_ARG = "Password";

    public UserVault(Collection<Password> passwords) {
        this.passwords = new HashSet<>();
        enzoic = new Enzoic(API_KEY, API_SECRET);
        enzoic.SetRequestTimeout(500);

        if (passwords != null) {
            try {
                for (Password entry : passwords) {
                    StringValidator.assertNotNullOrEmpty(entry.site(), SITE_ARG);
                    StringValidator.assertNotNullOrEmpty(entry.userId(), SITE_USER_ID);
                    StringValidator.assertNotNullOrEmpty(entry.password(), PASSWORD_ARG);

                    Password toAdd = new Password(entry.site(), entry.userId(), rijndael.encrypt(entry.password()));
                    this.passwords.add(toAdd);
                }
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
                e.printStackTrace();
            }
        }
    }

    public static void initSecretKey(SecretKey secretKey) {
        UserVault.rijndael = new Rijndael(secretKey);
    }

    public static UserVault fromCSVData(String data) {
        String[] entries = data.split(System.lineSeparator());
        Set<Password> passw = new HashSet<>();

        for (String entry : entries) {
            if (entry == null || entry.isEmpty()) {
                continue;
            }
            String[] tokens = entry.split(SEPARATOR);
            boolean goodEntry = true;
            for (int i = 0; i < 3; i++) {
                if (tokens[i] == null || tokens[i].isEmpty()) {
                    goodEntry = false;
                }
            }
            if (goodEntry) {
                String decryptedPassword = rijndael.decrypt(tokens[2].replace(System.lineSeparator(), ""));
                passw.add(new Password(tokens[0], tokens[1], decryptedPassword));
            }
        }
        return new UserVault(passw);
    }

    public boolean addPassword(String site, String userId, String password) {
        return passwords.add(new Password(site, userId, rijndael.encrypt(password)));
    }
    
    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (Password entry : passwords) {
            builder.append(entry.toString())
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    public String getPassword(String site, String siteUserId) {
        for (Password p : passwords) {
            if (p.site().equals(site) && p.userId().equals(siteUserId)) {
                return p.site() + " " + p.userId() + " " + rijndael.decrypt(p.password());
            }
        }
        return null;
    }

    public String getAllPasswords() {
        StringBuilder builder = new StringBuilder();
        for (Password p : passwords) {
            builder.append(p.site())
                    .append(" ")
                    .append(p.userId())
                    .append(" ")
                    .append(rijndael.decrypt(p.password()))
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    public boolean checkPassword(String site, String siteUserId) throws IOException {
        for (Password p : passwords) {
            if (p.site().equals(site) && p.userId().equals(siteUserId)) {
                return enzoic.CheckPassword(rijndael.decrypt(p.password()));
            }
        }
        return false;
    }

    public String listBadPasswords() throws  IOException {
        Set<Password> compromised = new HashSet<>();

        for (Password p : passwords) {
            String toCheck = rijndael.decrypt(p.password());
            if (enzoic.CheckPassword(toCheck)) {
                compromised.add(p);
            }
        }

        if (compromised.isEmpty()) {
            return "No compromised passwords :)." + System.lineSeparator();
        }

        StringBuilder builder = new StringBuilder();
        for (Password p : compromised) {
            builder.append(p.site())
                    .append(" ")
                    .append(p.userId())
                    .append(" ")
                    .append(rijndael.decrypt(p.password()))
                    .append(" is compromised.")
                    .append(System.lineSeparator());
        }
        return builder.toString();
    }

    public String checkPasswordExtended(String site, String siteUserId) throws IOException {
        for (Password p : passwords) {
            if (p.site().equals(site) && p.userId().equals(siteUserId)) {
                CheckPasswordExResponse response = enzoic.CheckPasswordEx(rijndael.decrypt(p.password()));

                if (response != null) {
                    StringBuilder builder = new StringBuilder("Password is compromised.")
                            .append(System.lineSeparator());
                    if (response.isRevealedInExposure()) {
                        builder.append("Password has been revealed in a data breach ")
                                .append(response.exposureCount())
                                .append(" times.")
                                .append(System.lineSeparator())
                                .append("Relative breach frequency: ")
                                .append(response.relativeExposureFrequency())
                                .append(".")
                                .append(System.lineSeparator());
                    } else {
                        builder.append("Password has not been revealed in a data breach, ")
                                .append("but exists publicly in cracking dictionaies.")
                                .append(System.lineSeparator());
                    }
                    return builder.toString();
                } else {
                    return "Password is not compromised." + System.lineSeparator();
                }
            }
        }
        return null;
    }
}
