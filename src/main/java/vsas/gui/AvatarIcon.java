package vsas.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Objects;
import javax.swing.Icon;

import vsas.Avatar;

/**
 * Draws an avatar as a simple coloured shape (IMP-6). No image files needed.
 */
public final class AvatarIcon implements Icon {

    public static final int DEFAULT_SIZE = 18;

    private final Avatar avatar;
    private final int size;

    public AvatarIcon(Avatar avatar) {
        this(avatar, DEFAULT_SIZE);
    }

    public AvatarIcon(Avatar avatar, int size) {
        this.avatar = Objects.requireNonNull(avatar, "avatar");
        if (size <= 0) {
            throw new IllegalArgumentException("Size must be positive");
        }
        this.size = size;
    }

    public Avatar getAvatar() {
        return avatar;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(avatar.getRgb()));
            int half = size / 2;
            switch (avatar.getShape()) {
                case CIRCLE -> g2.fillOval(x, y, size, size);
                case SQUARE -> g2.fillRect(x, y, size, size);
                case TRIANGLE -> g2.fillPolygon(
                        new int[] {x + half, x + size, x},
                        new int[] {y, y + size, y + size}, 3);
                case DIAMOND -> g2.fillPolygon(
                        new int[] {x + half, x + size, x + half, x},
                        new int[] {y, y + half, y + size, y + half}, 4);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
