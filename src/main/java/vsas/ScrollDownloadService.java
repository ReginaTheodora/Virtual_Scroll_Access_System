
package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.function.Consumer;

public class ScrollDownloadService {

    public static final String GUEST_MESSAGE =
            "Guests cannot download scrolls. Please log in.";

    // B4: Callback for saving statistics after a successful download.
    private Consumer<Scroll> onDownloadSuccess = scroll -> {};

    // B4: Allow GuiLauncher to register a persistence callback.
    public void setOnDownloadSuccess(Consumer<Scroll> callback) {
        this.onDownloadSuccess =
                Objects.requireNonNull(callback, "callback");
    }

    public void download(User user, Scroll scroll, Path destination)
            throws IOException {

        // D2: Only logged-in users can download.
        if (user == null || user.getRole().isGuest()) {
            throw new IllegalStateException(GUEST_MESSAGE);
        }

        // D2: Validate the selected scroll and destination.
        Objects.requireNonNull(scroll, "scroll");

        if (destination == null) {
            throw new IllegalArgumentException(
                    "Download destination cannot be null."
            );
        }

        // D2: Find the file saved by VSAS during upload.
        Path source = scroll.getStoredFile();

        if (!Files.isRegularFile(source)) {
            throw new IOException(
                    "Scroll file is missing: " + source
            );
        }

        // D2: Copy the original content to the chosen location.
        Files.copy(source, destination);

        // B4: Record only successful downloads.
        scroll.incrementDownloadCount();

        // B4: Save updated statistics through GuiLauncher.
        onDownloadSuccess.accept(scroll);
    }

    // IMP-11: Download with Replace or Keep Both option.
    public void downloadWithOption(
            User user,
            Scroll scroll,
            Path destination,
            boolean replace
    ) throws IOException {

        // Only logged-in users can download.
        if (user == null || user.getRole().isGuest()) {
            throw new IllegalStateException(GUEST_MESSAGE);
        }

        Objects.requireNonNull(scroll, "scroll");

        if (destination == null) {
            throw new IllegalArgumentException(
                    "Download destination cannot be null."
            );
        }

        Path source = scroll.getStoredFile();

        if (!Files.isRegularFile(source)) {
            throw new IOException(
                    "Scroll file is missing: " + source
            );
        }

        // Never overwrite or redirect downloads onto the stored source.
        if (Files.exists(destination)
                && Files.isSameFile(source, destination)) {
            throw new IllegalArgumentException(
                    "Cannot download to the original stored scroll."
            );
        }

        if (replace) {
            // Replace only when the user explicitly chooses Replace.
            Files.copy(
                    source,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } else {
            // Keep Both: generate the next available filename.
            Path availableDestination =
                    getAvailableDestination(destination);

            Files.copy(source, availableDestination);
        }

        // B4: Count only successful file copies.
        scroll.incrementDownloadCount();
        onDownloadSuccess.accept(scroll);
    }

    // IMP-11: Generate filename (1), (2), etc.
    private Path getAvailableDestination(Path destination) {
        Objects.requireNonNull(destination, "destination");

        if (!Files.exists(destination)) {
            return destination;
        }

        String filename = destination.getFileName().toString();
        int dotIndex = filename.lastIndexOf('.');

        String base = dotIndex > 0
                ? filename.substring(0, dotIndex)
                : filename;

        String extension = dotIndex > 0
                ? filename.substring(dotIndex)
                : "";

        int counter = 1;
        Path candidate;

        do {
            candidate = destination.resolveSibling(
                    base + "(" + counter + ")" + extension
            );
            counter++;
        } while (Files.exists(candidate));

        return candidate;
    }
}