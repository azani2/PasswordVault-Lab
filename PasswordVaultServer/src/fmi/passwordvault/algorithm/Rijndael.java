package fmi.passwordvault.algorithm;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public class Rijndael {
    private static final String ENCRYPTION_ALGORITHM = "AES";
    private final SecretKey secretKey;

    public Rijndael(SecretKey secretKey) {
        this.secretKey = secretKey;
    }

    /*NOTE : BASE64 doesn't work with special characters
    *           they can be translated to random Base64 strings when encountered
    * */
    private static byte[] decodeAny64(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length%4 == 1) {
            String appended = text + "X";
            bytes = appended.getBytes(StandardCharsets.UTF_8);
        }
        byte[] decoded = Base64.getUrlDecoder().decode(bytes);
        return decoded;
    }

    private static String encodeAny64(byte[] bytes) {
        return Base64.getUrlEncoder().encodeToString(bytes).replace("Q==", "");
    }

    public String encrypt(String message) {

        try {
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] encodedMessage = cipher.doFinal(decodeAny64(message));
            return encodeAny64(encodedMessage);

        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException e) {
            System.out.println("Error encrypting data.");
            e.printStackTrace();
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            System.out.println(e.getMessage());
            e.printStackTrace();
        }
        return "";
    }

    public String decrypt(String encodedMessage) {
        try {
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);

            byte[] decodedMessage = cipher.doFinal(decodeAny64(encodedMessage));
            return encodeAny64(decodedMessage);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException e) {
            System.out.println("Error decrypting data.");
            e.printStackTrace();
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            System.out.println(e.getMessage());
            e.printStackTrace();
        }
        return "";
    }
}

