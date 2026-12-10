package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Lets a logged-in user delete a scroll they uploaded (C3).
 * Removes both the stored file and the scroll's entry in the list.
 */
public class ScrollDeleteService {

    public static final String GUEST_MESSAGE = "Guests cannot delete scrolls. Please log in.";
    public static final String NOT_OWNER_MESSAGE = "You can only delete scrolls you uploaded.";

    private final ScrollManager scrolls;
    private Consumer<Scroll> onDeleteSuccess = scroll -> {}; // e.g. save scrolls to disk

    public ScrollDeleteService(ScrollManager scrolls) {
        this.scrolls = Objects.requireNonNull(scrolls, "scrolls");
    }

    public void setOnDeleteSuccess(Consumer<Scroll> callback) {
        this.onDeleteSuccess = Objects.requireNonNull(callback, "callback");
    }

    /**
     * Runs every permission check without deleting anything, so the GUI can
     * show the scroll's name in a confirmation first.
     *
     * @throws IllegalStateException if the user is a guest or did not upload the scroll
     * @throws IllegalArgumentException if the ID is blank or no scroll has it
     */
    public Scroll findDeletableScroll(User user, String scrollId) {
        if (user == null || user.getRole().isGuest()) {
            throw new IllegalStateException(GUEST_MESSAGE);
        }
        if (scrollId == null || scrollId.isBlank()) {
            throw new IllegalArgumentException("Scroll ID cannot be empty");
        }
        String cleanId = scrollId.trim();
        Scroll scroll = scrolls.findById(cleanId)
                .orElseThrow(() -> new IllegalArgumentException("No scroll found with ID: " + cleanId));
        if (!scroll.getUploaderId().equals(user.getId())) {
            throw new IllegalStateException(NOT_OWNER_MESSAGE);
        }
        return scroll;
    }

    /**
     * Deletes the stored file first; the scroll is only removed from the list
     * if that worked, so a failure leaves everything as it was.
     *
     * @throws IOException if the stored file cannot be deleted
     */
    public Scroll delete(User user, String scrollId) throws IOException {
        Scroll scroll = findDeletableScroll(user, scrollId);
        Files.deleteIfExists(scroll.getStoredFile());   // already-missing file is fine: still clean up the entry
        scrolls.removeScroll(scroll.getId());
        onDeleteSuccess.accept(scroll);
        return scroll;
    }
}
