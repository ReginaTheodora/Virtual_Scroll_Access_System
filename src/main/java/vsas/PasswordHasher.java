package vsas;

/**
 * Turns plain-text passwords into hashes and checks them.
 * The real algorithm is provided by A3 (Password Hashing).
 */
public interface PasswordHasher {

    String hash(String raw);

    boolean matches(String raw, String hash);
}
