package vsas;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PBKDF2PasswordHasher implements PasswordHasher {

    @Override
    public String hash(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }

        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(), salt, 600000, 256
            );

            byte[] hashedPassword;
            try {
                SecretKeyFactory factory =
                        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                hashedPassword = factory.generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }

            return Base64.getEncoder().encodeToString(salt)
                    + ":" + Base64.getEncoder().encodeToString(hashedPassword);

        } catch (Exception e) {
            throw new IllegalStateException("Could not hash password", e);
        }
    }

    @Override
    public boolean matches(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }

        try {
            String[] parts = storedHash.split(":");

            if (parts.length != 2) {
                return false;
            }

            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] originalHash = Base64.getDecoder().decode(parts[1]);

            if (salt.length != 16 || originalHash.length != 32) {
                return false;
            }

            PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(), salt, 600000, 256
            );

            byte[] newHash;
            try {
                SecretKeyFactory factory =
                        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                newHash = factory.generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }

            return MessageDigest.isEqual(originalHash, newHash);

        } catch (IllegalArgumentException e) {
            return false;
        } catch (Exception e) {
            throw new IllegalStateException("Could not verify password", e);
        }
    }
}
