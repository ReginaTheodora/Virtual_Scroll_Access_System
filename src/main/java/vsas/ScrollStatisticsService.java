
package vsas;

import java.util.List;
import java.util.Objects;

public class ScrollStatisticsService {

    public static final String ADMIN_ONLY_MESSAGE =
            "Only administrators can view scroll statistics.";

    private final ScrollManager scrollManager;

    public ScrollStatisticsService(ScrollManager scrollManager) {
        this.scrollManager = Objects.requireNonNull(
                scrollManager, "scrollManager"
        );
    }

    /**
     * B4: Return scroll statistics for administrators only.
     *
     * @throws IllegalStateException if the user is not an admin
     */
    public List<Scroll> getStatistics(User user) {

        // B4: Restrict statistics access to administrators.
        if (user == null || !user.getRole().isAdmin()) {
            throw new IllegalStateException(ADMIN_ONLY_MESSAGE);
        }

        // Return a snapshot of the current scroll list.
        return List.copyOf(scrollManager.getScrolls());
    }

    /**
     * B4: Calculate the total number of uploads
     * among the currently stored scrolls.
     */
    public int getTotalUploads(User user) {
        return getStatistics(user).stream()
                .mapToInt(Scroll::getUploadCount)
                .sum();
    }

    /**
     * B4: Calculate the total number of downloads
     * among the currently stored scrolls.
     */
    public int getTotalDownloads(User user) {
        return getStatistics(user).stream()
                .mapToInt(Scroll::getDownloadCount)
                .sum();
    }
}
