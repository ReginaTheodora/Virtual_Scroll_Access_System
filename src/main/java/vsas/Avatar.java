package vsas;

/**
 * The small set of profile pictures a user can choose from (IMP-6).
 * Each is a simple coloured shape drawn in code, so there are no image files.
 */
public enum Avatar {
    DEFAULT("Default", Shape.CIRCLE, 0x9E9E9E),
    BLUE_CIRCLE("Blue circle", Shape.CIRCLE, 0x1E88E5),
    GREEN_SQUARE("Green square", Shape.SQUARE, 0x43A047),
    ORANGE_TRIANGLE("Orange triangle", Shape.TRIANGLE, 0xFB8C00),
    PURPLE_DIAMOND("Purple diamond", Shape.DIAMOND, 0x8E24AA);

    public enum Shape { CIRCLE, SQUARE, TRIANGLE, DIAMOND }

    private final String displayName;
    private final Shape shape;
    private final int rgb;

    Avatar(String displayName, Shape shape, int rgb) {
        this.displayName = displayName;
        this.shape = shape;
        this.rgb = rgb;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Shape getShape() {
        return shape;
    }

    /** @return the colour as 0xRRGGBB */
    public int getRgb() {
        return rgb;
    }

    /**
     * Reads an avatar saved in users.txt. Blank or unknown values (e.g. an old
     * file, or an avatar that no longer exists) fall back to DEFAULT.
     */
    public static Avatar fromSaved(String saved) {
        if (saved == null || saved.isBlank()) {
            return DEFAULT;
        }
        for (Avatar avatar : values()) {
            if (avatar.name().equals(saved.trim())) {
                return avatar;
            }
        }
        return DEFAULT;
    }

    /** Shown in drop-down lists. */
    @Override
    public String toString() {
        return displayName;
    }
}
