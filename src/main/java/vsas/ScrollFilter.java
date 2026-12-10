package vsas;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

/**
 * Search criteria for scrolls (D3). Every criterion is optional; a blank one
 * is ignored, and all filled-in criteria must match.
 * <ul>
 *   <li>scroll ID: exact, ignoring case</li>
 *   <li>uploader ID: exact</li>
 *   <li>name: contains, ignoring case</li>
 *   <li>upload date: exact</li>
 * </ul>
 */
public final class ScrollFilter {

    public static final String DATE_FORMAT_MESSAGE =
        "Invalid upload date. Please enter a valid date in YYYY-MM-DD format";

    private final String scrollId;      // null means "not used"
    private final String uploaderId;
    private final String nameLower;
    private final LocalDate uploadDate;

    public ScrollFilter(String scrollId, String uploaderId, String name, LocalDate uploadDate) {
        this.scrollId = clean(scrollId);
        this.uploaderId = clean(uploaderId);
        String cleanName = clean(name);
        this.nameLower = cleanName == null ? null : cleanName.toLowerCase(Locale.ROOT);
        this.uploadDate = uploadDate;
    }

    /** A filter that matches every scroll. */
    public static ScrollFilter none() {
        return new ScrollFilter(null, null, null, null);
    }

    /**
     * Builds a filter from text fields, e.g. a search form.
     *
     * @throws IllegalArgumentException if the date isn't blank and isn't YYYY-MM-DD
     */
    public static ScrollFilter fromText(String scrollId, String uploaderId, String name, String dateText) {
        String cleanDate = clean(dateText);
        LocalDate date = null;
        if (cleanDate != null) {
            try {
                date = LocalDate.parse(cleanDate);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(DATE_FORMAT_MESSAGE, e);
            }
        }
        return new ScrollFilter(scrollId, uploaderId, name, date);
    }

    /** @return true if no criteria are set */
    public boolean isEmpty() {
        return scrollId == null && uploaderId == null && nameLower == null && uploadDate == null;
    }

    public boolean matches(Scroll scroll) {
        return (scrollId == null || scroll.getId().equalsIgnoreCase(scrollId))
                && (uploaderId == null || scroll.getUploaderId().equals(uploaderId))
                && (nameLower == null || scroll.getName().toLowerCase(Locale.ROOT).contains(nameLower))
                && (uploadDate == null || scroll.getUploadDate().equals(uploadDate));
    }

    /** @return only the matching scrolls, in their original order */
    public List<Scroll> apply(List<Scroll> scrolls) {
        return scrolls.stream().filter(this::matches).toList();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
