package vsas.gui;

import javax.swing.JPanel;

/**
 * One page of the GUI, e.g. a login or upload screen.
 * Screens only handle input and display; logic belongs in service classes.
 */
public interface Screen {

    /** Unique ID used to show this screen through the {@link Navigator}. */
    String getId();

    /** The panel shown in the main window's content area. */
    JPanel getPanel();

    /** Called every time this screen is shown, e.g. to refresh its data. */
    void onShow();
}
