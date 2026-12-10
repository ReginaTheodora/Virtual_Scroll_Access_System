
package vsas;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A digital scroll: a file uploaded by a user, with a unique name and ID.
 */
public class Scroll {

    private final String id;
    private final String name;
    private final String uploaderId;
    private final LocalDate uploadDate;
    private final Path storedFile;

    // B4: Track the number of successful downloads.
    private int downloadCount;

    // Existing constructor: new scrolls start with zero downloads.
    public Scroll(String id, String name, String uploaderId,
                  LocalDate uploadDate, Path storedFile) {
        this(id, name, uploaderId, uploadDate, storedFile, 0);
    }

    // B4: Restore the download count from persistent storage.
    public Scroll(String id, String name, String uploaderId,
                  LocalDate uploadDate, Path storedFile, int downloadCount) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.uploaderId = Objects.requireNonNull(uploaderId, "uploaderId");
        this.uploadDate = Objects.requireNonNull(uploadDate, "uploadDate");
        this.storedFile = Objects.requireNonNull(storedFile, "storedFile");

        if (downloadCount < 0) {
            throw new IllegalArgumentException(
                    "Download count cannot be negative."
            );
        }

        this.downloadCount = downloadCount;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUploaderId() {
        return uploaderId;
    }

    public LocalDate getUploadDate() {
        return uploadDate;
    }

    public Path getStoredFile() {
        return storedFile;
    }

    // B4: Each registered scroll represents one successful upload.
    public int getUploadCount() {
        return 1;
    }

    // B4: Return the number of successful downloads.
    public int getDownloadCount() {
        return downloadCount;
    }

    // B4: Record a successful download.
    public void incrementDownloadCount() {
        if (downloadCount == Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "Download count has reached its maximum value."
            );
        }

        downloadCount++;
    }
}