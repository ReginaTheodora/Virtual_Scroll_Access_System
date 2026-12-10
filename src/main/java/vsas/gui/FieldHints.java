package vsas.gui;

import javax.swing.JLabel;

/**
 * Field labels with a small grey hint line underneath (IMP-7), e.g. to explain
 * that the User ID is for logging in and the Username is only a display name.
 * The hint is part of the same JLabel, so form layouts don't change.
 */
final class FieldHints {

    static final String USER_ID_HINT = "Used to log in. Must be unique.";
    static final String USERNAME_HINT = "Display name, shown to other users. Doesn't need to be unique.";
    static final String LOGIN_USER_ID_HINT = "The ID you registered with (not your username).";

    private FieldHints() {
    }

    /**
     * @return a label whose hint is smaller and grey, in the label's own font family
     */
    static JLabel labelWithHint(String label, String hint) {
        JLabel result = new JLabel(
                "<html>" + escape(label)
                        + "<br><font size='-2' color='#808080'>" + escape(hint) + "</font></html>"
        );
        result.setToolTipText(hint);   // also readable on hover
        return result;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
