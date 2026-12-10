
package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.function.Consumer;

public class ScrollEditService {

    public static final String GUEST_MESSAGE =
            "Guests cannot edit scrolls. Please login or register.";

    public static final String NOT_OWNER_MESSAGE =
            "You can only edit scrolls that you uploaded.";

    private final ScrollManager scrolls;

    // C2: Callback for successful edits.
    private Consumer<Scroll> onEditSuccess = scroll -> {};

    public ScrollEditService(ScrollManager scrolls) {
        this.scrolls = Objects.requireNonNull(scrolls, "scrolls");
    }

    public void setOnEditSuccess(Consumer<Scroll> callback) {
        this.onEditSuccess = Objects.requireNonNull(callback);
    }

    /**
     * Renames a scroll that the editor uploaded.
     *
     * @throws IllegalStateException if editor is a guest
     *         or does not own the scroll
     * @throws IllegalArgumentException if the scroll does not exist
     *         or the name is empty or taken
     */
    public Scroll rename(User editor, String scrollId, String newName) {

        Scroll existing = findOwnedScroll(editor, scrollId);

        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException(
                    "Scroll name cannot be empty"
            );
        }

        // C2: Keep the existing scroll metadata and update its name.
        // B4: Preserve the download count when renaming.
        Scroll updated = new Scroll(
                existing.getId(),
                newName.trim(),
                existing.getUploaderId(),
                existing.getUploadDate(),
                existing.getStoredFile(),
                existing.getDownloadCount()
        );

        scrolls.replaceScroll(updated);
        onEditSuccess.accept(updated);

        return updated;
    }

    /**
     * IMP-10: replaces the file of a scroll that the editor uploaded.
     * the scroll keeps its ID, name, uploader and upload date.
     * @throws IllegalStateException    if editor is a guest or doesn't own the scroll
     * @throws IllegalArgumentException if the scroll or the new file doesn't exist
     * @throws IOException              if the file cannot be copied
     */
    public Scroll replaceFile(User editor, String scrollId, Path newFile) throws IOException {
        Scroll existing = findOwnedScroll(editor, scrollId);

        if (newFile == null || !Files.isRegularFile(newFile)) {
            throw new IllegalArgumentException("File not found: " + newFile);
        }

        Path oldFile = existing.getStoredFile();
        Path target = oldFile.resolveSibling(
            existing.getId() + ScrollUploadService.extensionOf(newFile));

        // copy to a temporary file first, so a failed copy never damages the old scroll
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.copy(newFile, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }

                // same id, name, uploader, date and download count. only the file changes
        // B4: keep the download count so replacing a file doesn't reset statistics
        Scroll updated = new Scroll(
            existing.getId(),
            existing.getName(),
            existing.getUploaderId(),
            existing.getUploadDate(),
            target,
            existing.getDownloadCount()
        );

        try {
            scrolls.replaceScroll(updated);
            onEditSuccess.accept(updated);
        } catch (RuntimeException ex) {
            // if updating or saving fails, put the original scroll back and
            // remove the new file, so the scroll still points to a working file
            scrolls.replaceScroll(existing);
            if (!target.equals(oldFile)) {
                Files.deleteIfExists(target);
            }
            throw ex;
        }

        // only delete the old file after the update has been saved successfully
        // e.g. replacing S1.txt with a PDF stores S1.pdf, so remove the old S1.txt
        if (!target.equals(oldFile)) {
            Files.deleteIfExists(oldFile);
        }

        return updated;
    }

    /**
     * checks the editor is allowed to edit this scroll, before asking for any changes.
     * @throws IllegalStateException    if editor is a guest or doesn't own the scroll
     * @throws IllegalArgumentException if the scroll doesn't exist
     */
    public Scroll checkCanEdit(User editor, String scrollId) {
        return findOwnedScroll(editor, scrollId);
    }

    //find scroll and checks the editor is allowed to change it
    // Find the scroll and check whether the editor owns it.
    private Scroll findOwnedScroll(User editor, String scrollId) {

        if (editor == null || editor.getRole().isGuest()) {
            throw new IllegalStateException(GUEST_MESSAGE);
        }

        if (scrollId == null || scrollId.isBlank()) {
            throw new IllegalArgumentException(
                    "Scroll ID cannot be empty"
            );
        }

        Scroll existing = scrolls.findById(scrollId.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Scroll not found: " + scrollId.trim()
                        )
                );

        if (!existing.getUploaderId()
                .equalsIgnoreCase(editor.getId())) {
            throw new IllegalStateException(NOT_OWNER_MESSAGE);
        }

        return existing;
    }
}