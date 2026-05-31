package project.mobileprogramming.fakefinder;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class SecurityTools {

    public static String hashPassword(String password) {
        try {

            MessageDigest hashFunction = MessageDigest.getInstance("SHA-256");
            byte[] digest = hashFunction.digest(password.getBytes(StandardCharsets.UTF_8));

            return String.format("%064x", new BigInteger(1, digest));

        } catch (Exception e) {
            throw new RuntimeException("Error Storing Password", e);
        }

    }
}