package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Lets a logged-in user upload a file as a new scroll (C1).
 * The file is copied into the storage folder as {@code <id><extension>}.
 */
public class ScrollUploadService {

    public static final Path DEFAULT_STORAGE_DIR = Path.of("data", "scrolls");

    public static final String GUEST_MESSAGE =
            "Guests cannot upload scrolls. Please log in or register.";

    // The ID becomes a file name, so only allow characters that are safe in one
    private static final Pattern VALID_ID =
            Pattern.compile("[A-Za-z0-9_-]+");

    private final ScrollManager scrolls;
    private final Path storageDir;
    private final Clock clock;

    private Consumer<Scroll> onUploadSuccess = scroll -> {};

    public ScrollUploadService(
            ScrollManager scrolls,
            Path storageDir,
            Clock clock) {

        this.scrolls = Objects.requireNonNull(scrolls, "scrolls");
        this.storageDir = Objects.requireNonNull(storageDir, "storageDir");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void setOnUploadSuccess(Consumer<Scroll> callback) {
        this.onUploadSuccess = Objects.requireNonNull(callback);
    }

    /**
     * IMP-13: Validates the scroll ID and name before file selection.
     *
     * @throws IllegalArgumentException if the ID or name is invalid
     *                                  or already exists
     */
    public void validateScrollDetails(String id, String name) {
        String cleanId = requireText(id, "Scroll ID");
        String cleanName = requireText(name, "Scroll name");

        if (!VALID_ID.matcher(cleanId).matches()) {
            throw new IllegalArgumentException(
                    "Scroll ID can only contain letters, numbers, '-' and '_'"
            );
        }

        if (scrolls.isIdTaken(cleanId)) {
            throw new IllegalArgumentException(
                    "Scroll ID already exists: " + cleanId
            );
        }

        if (scrolls.isNameTaken(cleanName)) {
            throw new IllegalArgumentException(
                    "Scroll name already exists: " + cleanName
            );
        }
    }

    /**
     * Checks everything before copying the file.
     * A failed validation does not create a stored file.
     *
     * @throws IllegalStateException if the uploader is a guest
     * @throws IllegalArgumentException if the ID, name or file is invalid
     * @throws IOException if the file cannot be copied
     */
    public Scroll upload(
            User uploader,
            String id,
            String name,
            Path sourceFile) throws IOException {

        if (uploader == null || uploader.getRole().isGuest()) {
            throw new IllegalStateException(GUEST_MESSAGE);
        }

        // Reuse the same validation as the GUI pre-check.
        validateScrollDetails(id, name);

        String cleanId = id.trim();
        String cleanName = name.trim();

        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IllegalArgumentException(
                    "File not found: " + sourceFile
            );
        }

        // IMP-12: any file type can be uploaded
        String extension = extensionOf(sourceFile);

        Files.createDirectories(storageDir);

        Path storedFile = storageDir.resolve(cleanId + extension);

        Files.copy(sourceFile, storedFile);   // throws if a file with this name already exists

        Scroll scroll = new Scroll(
                cleanId,
                cleanName,
                uploader.getId(),
                LocalDate.now(clock),
                storedFile
        );

        scrolls.addScroll(scroll);
        onUploadSuccess.accept(scroll);

        return scroll;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " cannot be empty"
            );
        }

        return value.trim();
    }

    /**
     * Returns the file's extension in lower case (e.g. ".pdf"), or "" if it has none.
     * IMP-12: any file type can be uploaded. Only letters and numbers are kept
     * in the extension so the stored file name stays safe.
     */
    static String extensionOf(Path file) {
        String fileName = file.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        String extension = fileName.substring(dot).toLowerCase(Locale.ROOT);
        return extension.matches("\\.[a-z0-9]+") ? extension : "";
    }
}