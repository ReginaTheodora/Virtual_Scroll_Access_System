
package vsas;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DataStorage {

    // Save users to a file.
    public static void saveUsers(List<User> users, Path filePath)
            throws IOException {

        StringBuilder data = new StringBuilder();

        for (User user : users) {
            data.append(joinFields(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone(),
                    user.getUsername(),
                    user.getPasswordHash(),
                    user.getRole().name(),
                    user.getAvatar().name()   // IMP-6: 8th field, added at the end
            ));
        }

        writeAtomically(filePath, data.toString());
    }

    // Load users from a file.
    public static List<User> loadUsers(Path filePath) throws IOException {
        List<User> users = new ArrayList<>();

        if (!Files.exists(filePath)) {
            return users;
        }

        List<String> lines = Files.readAllLines(filePath);

        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;

            if (line.isBlank()) {
                continue;
            }

            String[] fields = line.split("\t", -1);

            // IMP-6: 7 fields = older file without an avatar; 8 = with avatar
            if (fields.length != 7 && fields.length != 8) {
                throw new IOException(
                        "Invalid user data format on line " + lineNumber
                                + ": expected 7 or 8 fields but found "
                                + fields.length + "."
                );
            }

            try {
                User user = new User(
                        fields[1],
                        fields[2],
                        fields[3],
                        fields[0],
                        fields[4],
                        fields[5],
                        Role.valueOf(fields[6])
                );

                if (fields.length == 8) {
                    user.updateAvatar(Avatar.fromSaved(fields[7]));
                }

                users.add(user);

            } catch (IllegalArgumentException | NullPointerException ex) {
                throw new IOException(
                        "Invalid user data format on line "
                                + lineNumber + ": " + ex.getMessage(),
                        ex
                );
            }
        }

        return users;
    }

    // B4: Save scroll metadata including download statistics.
    public static void saveScrolls(List<Scroll> scrolls, Path filePath)
            throws IOException {

        StringBuilder data = new StringBuilder();

        for (Scroll scroll : scrolls) {
            data.append(joinFields(
                    scroll.getId(),
                    scroll.getName(),
                    scroll.getUploaderId(),
                    scroll.getUploadDate().toString(),
                    scroll.getStoredFile().toString(),
                    Integer.toString(scroll.getDownloadCount())
            ));
        }

        writeAtomically(filePath, data.toString());
    }

    // B4: Load scroll metadata and restore download statistics.
    public static List<Scroll> loadScrolls(Path filePath)
            throws IOException {

        List<Scroll> scrolls = new ArrayList<>();

        if (!Files.exists(filePath)) {
            return scrolls;
        }

        List<String> lines = Files.readAllLines(filePath);

        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;

            if (line.isBlank()) {
                continue;
            }

            String[] fields = line.split("\t", -1);

            // B4: Accept both old (5 fields) and new (6 fields)
            // storage formats for backward compatibility.
            if (fields.length != 5 && fields.length != 6) {
                throw new IOException(
                        "Invalid scroll data format on line "
                                + lineNumber
                                + ": expected 5 or 6 fields but found "
                                + fields.length + "."
                );
            }

            try {
                // B4: Existing scrolls have zero recorded downloads.
                int downloadCount = 0;

                if (fields.length == 6) {
                    downloadCount = Integer.parseInt(fields[5]);
                }

                Scroll scroll = new Scroll(
                        fields[0],
                        fields[1],
                        fields[2],
                        LocalDate.parse(fields[3]),
                        Path.of(fields[4]),
                        downloadCount
                );

                scrolls.add(scroll);

            } catch (IllegalArgumentException
                     | DateTimeException
                     | NullPointerException ex) {

                throw new IOException(
                        "Invalid scroll data format on line "
                                + lineNumber + ": " + ex.getMessage(),
                        ex
                );
            }
        }

        return scrolls;
    }

    // Join fields into one tab-separated line.
    // Reject tabs and line breaks that would corrupt the file format.
    public static String joinFields(String... fields) {
        for (String field : fields) {
            if (field.contains("\t")
                    || field.contains("\n")
                    || field.contains("\r")) {
                throw new IllegalArgumentException(
                        "Saved values cannot contain tabs or line breaks."
                );
            }
        }

        return String.join("\t", fields) + "\n";
    }

    // Write to a temporary file first, then replace the original.
    private static void writeAtomically(Path filePath, String content)
            throws IOException {

        Path target = filePath.toAbsolutePath();
        Path parent = target.getParent();

        Files.createDirectories(parent);

        Path temp = Files.createTempFile(
                parent,
                target.getFileName().toString(),
                ".tmp"
        );

        try {
            Files.writeString(temp, content);

            try {
                Files.move(
                        temp,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException e) {
                Files.move(
                        temp,
                        target,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } finally {
            Files.deleteIfExists(temp);
        }
    }
}