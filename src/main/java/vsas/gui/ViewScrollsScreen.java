
package vsas.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.Locale;
import javax.swing.ImageIcon;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import vsas.Scroll;
import vsas.ScrollDeleteService;
import vsas.ScrollDownloadService;
import vsas.ScrollEditService;
import vsas.ScrollFilter;
import vsas.ScrollManager;
import vsas.ScrollUploadService;
import vsas.User;
import vsas.ScrollPreviewService;

public class ViewScrollsScreen implements Screen {

    public static final String ID = "view-scrolls";

    private final JPanel panel = new JPanel(new BorderLayout());
    private final JTextArea scrollList = new JTextArea();
    // D3: Filter bar (replaces the A6 single search box)
    private final JTextField scrollIdField = new JTextField(8);
    private final JTextField uploaderIdField = new JTextField(8);
    private final JTextField nameField = new JTextField(12);
    private final JTextField dateField = new JTextField(10);
    private final JButton uploadButton = new JButton("Upload Scroll");
    private final JButton deleteButton = new JButton("Delete Scroll");   // C3
    private final JButton profileButton = new JButton("My Profile");
    private final JButton logoutButton = new JButton("Logout");
    private final JButton backButton = new JButton("Back");
    private final JButton adminButton = new JButton("Admin Panel");   // B1: admins only
    private Runnable onLogout = () -> {};
    private final JButton downloadButton = new JButton("Download Scroll");
    // D4: Preview scroll content before downloading.
    private final JButton previewButton = new JButton("Preview Scroll");
    private ScrollPreviewService previewService = new ScrollPreviewService();
    // B4: Admin-only statistics button
    private final JButton statisticsButton = new JButton("View Statistics");

    // IMP-9: tells guests why they cannot download
    static final String GUEST_DOWNLOAD_NOTICE =
            "Guests can view and search scrolls. Please log in or register to download.";
    private final JLabel guestNoticeLabel = new JLabel(GUEST_DOWNLOAD_NOTICE);

    private final JButton editButton =
            new JButton("Edit Scroll");

    private ScrollEditService editService;

    private final Navigator navigator;
    private final ScrollManager scrollManager;

    private ScrollDownloadService downloadService;
    private ScrollUploadService uploadService;
    private Supplier<User> currentUserSupplier = () -> null;

    // IMP-7: Turns an uploader's user ID into their username (null if unknown)
    private Function<String, String> uploaderNames = id -> null;

    // C3: Delete support; dialogs are swappable so tests never block
    private ScrollDeleteService deleteService;
    private Dialogs dialogs = Dialogs.SWING;

    public ViewScrollsScreen(
            Navigator navigator,
            ScrollManager scrollManager) {

        this.navigator = navigator;
        this.scrollManager = scrollManager;

        scrollList.setEditable(false);

        // D3: Filter bar on two rows (guests can search too, as in A6)
        JPanel searchPanel = new JPanel(new GridLayout(2, 1));
        JPanel firstRow = new JPanel(new FlowLayout());
        JPanel secondRow = new JPanel(new FlowLayout());

        JButton applyButton = new JButton("Apply");
        JButton clearButton = new JButton("Clear");

        firstRow.add(new JLabel("Scroll ID:"));
        firstRow.add(scrollIdField);
        firstRow.add(new JLabel("Uploader ID:"));
        firstRow.add(uploaderIdField);
        firstRow.add(new JLabel("Name:"));
        firstRow.add(nameField);

        secondRow.add(new JLabel("Upload date (YYYY-MM-DD):"));
        secondRow.add(dateField);
        secondRow.add(applyButton);
        secondRow.add(clearButton);

        searchPanel.add(firstRow);
        searchPanel.add(secondRow);

        JPanel topPanel = new JPanel(new BorderLayout());

        // B1: Title row, with the admin-only Admin Panel button on the right
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.add(new JLabel("Available Scrolls"), BorderLayout.WEST);
        titleRow.add(adminButton, BorderLayout.EAST);

        topPanel.add(
                titleRow,
                BorderLayout.NORTH
        );

        topPanel.add(
                searchPanel,
                BorderLayout.SOUTH
        );

        // IMP-9: guest notice between the title and the search bar
        guestNoticeLabel.setHorizontalAlignment(JLabel.CENTER);
        topPanel.add(guestNoticeLabel, BorderLayout.CENTER);

        panel.add(topPanel, BorderLayout.NORTH);

        panel.add(
                new JScrollPane(scrollList),
                BorderLayout.CENTER
        );

        // A4 + A6: Navigation and permissions
        JPanel buttonPanel = new JPanel(new GridLayout(3, 3, 8, 8));

        buttonPanel.add(uploadButton);
        buttonPanel.add(profileButton);
        buttonPanel.add(backButton);
        buttonPanel.add(logoutButton);

        // D2: Download Scroll
        buttonPanel.add(downloadButton);

       // D4: Preview Scroll
        buttonPanel.add(previewButton);

        // C2: Edit Scroll
        buttonPanel.add(editButton);

        buttonPanel.add(deleteButton);   // C3: added last so existing button positions stay the same
        // B4: Add statistics button without removing existing buttons.
        buttonPanel.add(statisticsButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        // D3: Filter actions (pressing Enter in any box also applies)
        applyButton.addActionListener(e -> refreshScrollList());

        for (JTextField field : filterFields()) {
            field.addActionListener(e -> refreshScrollList());
        }

        clearButton.addActionListener(e -> clearFilters());

        // Existing upload functionality
        uploadButton.addActionListener(e -> uploadScroll());

        // C3: Delete functionality
        deleteButton.addActionListener(e -> deleteScroll());

        // A4: Profile management
        profileButton.addActionListener(e -> {
            User user = currentUserSupplier.get();

            if (user == null || user.getRole().isGuest()) {
                JOptionPane.showMessageDialog(
                        panel,
                        "Please log in to manage your profile."
                );
                return;
            }

            navigator.showScreen(ProfileScreen.ID);
        });

        editButton.addActionListener(e ->
                editScroll()
        );

        // A7: Only guests can return directly to Welcome
        backButton.addActionListener(e -> {
            if (isGuest()) {
                navigator.showScreen(WelcomeScreen.ID);
            }
        });

        // A7: Logout action
        logoutButton.addActionListener(e -> {
            if (!isGuest()) {
                onLogout.run();
            }
        });

        downloadButton.addActionListener(e -> downloadScroll());

        // D4: Open preview without downloading.
        previewButton.addActionListener(e -> previewScroll());

        // B4: Only an administrator can open the statistics screen.
        // B1: Admin Panel
        adminButton.addActionListener(e -> openAdminPanel());

        statisticsButton.addActionListener(e -> {
            User user = currentUserSupplier.get();

            if (user == null || !user.getRole().isAdmin()) {
                JOptionPane.showMessageDialog(
                        panel,
                        "Only administrators can view scroll statistics."
                );
                return;
            }

            navigator.showScreen(AdminStatisticsScreen.ID);
        });

        updateGuestPermissions();
    }

    public void setUploadService(
            ScrollUploadService uploadService,
            Supplier<User> currentUserSupplier) {

        this.uploadService = uploadService;

        this.currentUserSupplier =
                currentUserSupplier != null
                        ? currentUserSupplier
                        : () -> null;

        updateGuestPermissions();
    }

    // C3: Connect the delete service (uses the same current user as upload)
    public void setDeleteService(ScrollDeleteService deleteService) {
        this.deleteService = deleteService;
    }

    void setDialogs(Dialogs dialogs) {
        this.dialogs = dialogs;
    }

    // A6: Guest permissions
    private boolean isGuest() {
        User currentUser = currentUserSupplier.get();

        return currentUser == null
                || currentUser.getRole().isGuest();
    }

    // A6 + B4: Guest permissions and admin-only statistics
    private void updateGuestPermissions() {
        User currentUser = currentUserSupplier.get();

        boolean guest = currentUser == null
                || currentUser.getRole().isGuest();

        boolean admin = currentUser != null
                && currentUser.getRole().isAdmin();

        uploadButton.setEnabled(!guest);
        deleteButton.setEnabled(!guest);
        downloadButton.setEnabled(!guest);

        // D4: Guests can preview, but cannot download.
        previewButton.setEnabled(true);

        guestNoticeLabel.setVisible(guest);
        downloadButton.setToolTipText(guest ? GUEST_DOWNLOAD_NOTICE : null);

        profileButton.setEnabled(!guest);
        editButton.setEnabled(!guest);

        backButton.setVisible(guest);
        logoutButton.setVisible(!guest);

        // B4: Only administrators can see the statistics button.
        statisticsButton.setVisible(admin);
        statisticsButton.setEnabled(admin);

        // B1: Only administrators can see the Admin Panel button.
        adminButton.setVisible(admin);
    }

    // B1: Open the Admin Panel (re-checks the role in case the button is ever shown wrongly)
    void openAdminPanel() {
        User user = currentUserSupplier.get();

        if (user == null || !user.getRole().isAdmin()) {
            return;
        }

        if (navigator.hasScreen(AdminScreen.ID)) {
            navigator.showScreen(AdminScreen.ID);
        }
    }

    // D3: Search and filtering (the matching rules live in ScrollFilter)
    private List<JTextField> filterFields() {
        return List.of(scrollIdField, uploaderIdField, nameField, dateField);
    }

    void clearFilters() {
        for (JTextField field : filterFields()) {
            field.setText("");
        }

        refreshScrollList();
    }

    private void refreshScrollList() {
        ScrollFilter filter;

        try {
            filter = ScrollFilter.fromText(
                    scrollIdField.getText(),
                    uploaderIdField.getText(),
                    nameField.getText(),
                    dateField.getText()
            );
        } catch (IllegalArgumentException ex) {
            scrollList.setText(ex.getMessage() + ".");   // e.g. a badly typed date
            return;
        }

        StringBuilder text = new StringBuilder();

        for (Scroll scroll : filter.apply(scrollManager.getScrolls())) {
            text.append("ID: ")
                    .append(scroll.getId())
                    .append(" | Name: ")
                    .append(scroll.getName())
                    .append(" | Uploaded by: ")
                    .append(uploaderLabel(scroll.getUploaderId()))
                    .append(" | Date: ")
                    .append(scroll.getUploadDate())
                    .append("\n");
        }

        if (text.length() == 0) {
            scrollList.setText(
                    filter.isEmpty()
                            ? "No scrolls available."
                            : "No matching scrolls found. "
                            + "Please check your search criteria and try again."
            );
        } else {
            scrollList.setText(text.toString());
        }
    }

    // Existing upload functionality
    private void uploadScroll() {
        User currentUser = currentUserSupplier.get();

        if (currentUser == null
                || currentUser.getRole().isGuest()) {

            JOptionPane.showMessageDialog(
                    panel,
                    ScrollUploadService.GUEST_MESSAGE
            );
            return;
        }

        if (uploadService == null) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Upload service is not available."
            );
            return;
        }

        String id = JOptionPane.showInputDialog(
                panel,
                "Enter Scroll ID:"
        );

        if (id == null) {
            return;
        }
        try {
            validateScrollId(id);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Failed to upload scroll: " + ex.getMessage()
            );
            return;
        }
        String name = JOptionPane.showInputDialog(
                panel,
                "Enter Scroll Name:"
        );

        if (name == null) {
            return;
        }
        try {
            validateScrollName(name);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Failed to upload scroll: " + ex.getMessage()
            );
            return;
        }

        // Validate the ID and name before opening the file chooser.
        try {
            uploadService.validateScrollDetails(id, name);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    panel,
                    ex.getMessage()
            );
            return;
        }

        // Only open the file chooser after validation succeeds.
        JFileChooser fileChooser = new JFileChooser();

        int result = fileChooser.showOpenDialog(panel);

        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path sourceFile =
                fileChooser.getSelectedFile().toPath();

        try {
            Scroll scroll = uploadService.upload(
                    currentUser,
                    id,
                    name,
                    sourceFile
            );

            JOptionPane.showMessageDialog(
                    panel,
                    "Uploaded scroll: " + scroll.getName()
            );

            onShow();

        } catch (IOException
                | IllegalArgumentException
                | IllegalStateException ex) {

            JOptionPane.showMessageDialog(
                    panel,
                    "Failed to upload scroll: " + ex.getMessage()
            );
        }
    }
    // IMP-13: Validate Scroll ID immediately after input
    void validateScrollId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Scroll ID cannot be empty."
            );
        }

        if (findScrollById(id) != null) {
            throw new IllegalArgumentException(
                    "Scroll ID already exists."
            );
        }
    }
    // IMP-13: Validate Scroll Name before file selection
    void validateScrollName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Scroll name cannot be empty."
            );
        }

        for (Scroll scroll : scrollManager.getScrolls()) {
            if (scroll.getName().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException(
                        "Scroll name already exists."
                );
            }
        }
    }
    // C3: Delete one of the current user's own scrolls
    void deleteScroll() {
        User currentUser = currentUserSupplier.get();

        if (currentUser == null || currentUser.getRole().isGuest()) {
            dialogs.showMessage(panel, ScrollDeleteService.GUEST_MESSAGE);
            return;
        }

        if (deleteService == null) {
            dialogs.showMessage(panel, "Delete service is not available.");
            return;
        }

        String id = dialogs.askText(panel, "Enter the ID of the scroll to delete:");

        if (id == null) {
            return;   // cancelled
        }

        try {
            // Check first, so the confirmation can show the scroll's name
            Scroll scroll = deleteService.findDeletableScroll(currentUser, id);

            boolean confirmed = dialogs.confirm(
                    panel,
                    "Delete '" + scroll.getName() + "' (" + scroll.getId() + ")? This cannot be undone."
            );

            if (!confirmed) {
                return;
            }

            deleteService.delete(currentUser, id);

            dialogs.showMessage(panel, "Deleted scroll: " + scroll.getName());

            onShow();

        } catch (IOException
                 | IllegalArgumentException
                 | IllegalStateException ex) {

            dialogs.showMessage(panel, "Failed to delete scroll: " + ex.getMessage());
        }
    }

    //edit own scroll
    public void setEditService(ScrollEditService editService){
        this.editService = editService;
    }

        void editScroll() {
        if (isGuest()) {
            dialogs.showMessage(panel, ScrollEditService.GUEST_MESSAGE);
            return;
        }

        String id = dialogs.askText(panel, "Enter the ID of the scroll to edit:");
        if (id == null) {
            return; // User cancelled
        }

        // check ownership first, so users aren't asked for changes they can't make
        String problem = checkCanEdit(id);
        if (problem != null) {
            dialogs.showMessage(panel, problem);
            return;
        }

        // IMP-10: choose whether to rename the scroll or replace its file
        String[] options = {"Rename", "Replace file", "Cancel"};
        int choice = dialogs.chooseOption(panel, "What would you like to edit?", options);

        if (choice == 0) {
            String newName = dialogs.askText(panel, "Enter the new scroll name:");
            if (newName == null) {
                return; // User cancelled
            }
            dialogs.showMessage(panel, applyEdit(id, newName));
        } else if (choice == 1) {
                        Path newFile = dialogs.chooseFile(panel, "Choose the new file for scroll " + id.trim());
            if (newFile == null) {
                return; // User cancelled
            }
            dialogs.showMessage(panel, applyReplaceFile(id, newFile));
        }
    }

    // returns an error message if the user can't edit this scroll, or null if they can.
    // kept separate from pop-ups so it can be tested without clicking.
    String checkCanEdit(String id) {
        if (editService == null) {
            return "Edit service is not available.";
        }
        try {
            editService.checkCanEdit(currentUserSupplier.get(), id);
            return null;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "Failed to edit scroll: " + ex.getMessage();
        }
    }

    //does actual edit and returns message to show
    //kept separate from pop-ups so it can be tested without clicking.
    String applyEdit(String id, String newName) {
        if (editService == null) {
            return "Edit service is not available.";
        }
        try {
            Scroll updated = editService.rename(currentUserSupplier.get(), id, newName);
            onShow(); // Refresh the list so the new name shows straight away
            return "Scroll updated: " + updated.getName();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "Failed to edit scroll: " + ex.getMessage();
        }
    }

    //iMP-10: replaces the scroll's file and returns the message to show.
    // kept separate from pop-ups so it can be tested without clicking.
    String applyReplaceFile(String id, Path newFile) {
        if (editService == null) {
            return "Edit service is not available.";
        }
        try {
            Scroll updated = editService.replaceFile(currentUserSupplier.get(), id, newFile);
            onShow(); // Refresh the list
            return "Scroll file replaced: " + updated.getName();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "Failed to edit scroll: " + ex.getMessage();
        } catch (IOException ex) {
            return "Failed to replace scroll file: " + ex.getMessage();
        }
    }

    boolean isEditEnabled() {
        return editButton.isEnabled();
    }

    // A7: Connect logout action from GuiLauncher
    public void setOnLogout(Runnable onLogout) {
        this.onLogout = java.util.Objects.requireNonNull(onLogout);
    }

    // D2: Connect the download service
    public void setDownloadService(
            ScrollDownloadService downloadService) {

        this.downloadService = downloadService;
    }

    // D2: Download a scroll without leaving the current screen
    private void downloadScroll() {
        User user = currentUserSupplier.get();

        if (user == null || user.getRole().isGuest()) {
            JOptionPane.showMessageDialog(
                    panel,
                    ScrollDownloadService.GUEST_MESSAGE
            );
            return;
        }

        if (downloadService == null) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Download service is not available."
            );
            return;
        }

        String scrollId = JOptionPane.showInputDialog(
                panel,
                "Enter Scroll ID to download:"
        );

        if (scrollId == null) {
            return;
        }

        Scroll selectedScroll = findScrollById(scrollId);

        if (selectedScroll == null) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Scroll not found."
            );
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(
                selectedScroll.getStoredFile().getFileName().toFile()
        );

        if (chooser.showSaveDialog(panel)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = chooser.getSelectedFile().toPath();
        boolean replace = false;

        if (Files.exists(destination)) {
            Object[] options = {"Replace", "Keep Both", "Cancel"};

            int choice = JOptionPane.showOptionDialog(
                    panel,
                    "A file with this name already exists.\n"
                            + "What would you like to do?",
                    "File Already Exists",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[1]
            );

            if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }

            // IMP-11: Replace only when explicitly selected.
            replace = (choice == 0);
        }

        try {
            performDownload(
                    scrollId,
                    destination,
                    replace
            );

            JOptionPane.showMessageDialog(
                    panel,
                    "Scroll downloaded successfully."
            );

        } catch (IOException | IllegalArgumentException
                 | IllegalStateException ex) {

            JOptionPane.showMessageDialog(
                    panel,
                    "Failed to download scroll: " + ex.getMessage()
            );
        }
    }

    // D4: Preview text, image, or PDF without downloading.
    private void previewScroll() {

        String scrollId = JOptionPane.showInputDialog(
                panel,
                "Enter Scroll ID to preview:"
        );

        if (scrollId == null) {
            return;
        }

        Scroll scroll = findScrollById(scrollId);

        if (scroll == null) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Scroll not found.",
                    "Preview Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        String filename = scroll.getStoredFile()
                .getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        try {
            if (filename.endsWith(".pdf")) {

                showPdfPreview(scroll);

            } else if (filename.endsWith(".png")
                    || filename.endsWith(".jpg")
                    || filename.endsWith(".jpeg")
                    || filename.endsWith(".gif")) {

                BufferedImage image =
                        previewService.previewImage(scroll);

                showImagePreview(
                        image,
                        "Image Preview: " + scroll.getName()
                );

            } else {

                String content = performPreview(scrollId);

                JTextArea previewArea =
                        new JTextArea(content, 20, 60);

                previewArea.setEditable(false);
                previewArea.setLineWrap(true);
                previewArea.setWrapStyleWord(true);
                previewArea.setCaretPosition(0);

                JOptionPane.showMessageDialog(
                        panel,
                        new JScrollPane(previewArea),
                        "Scroll Preview: " + scroll.getName(),
                        JOptionPane.INFORMATION_MESSAGE
                );
            }

        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    panel,
                    "Unable to preview scroll: " + ex.getMessage(),
                    "Preview Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // D4: Show a scaled image inside a scrollable dialog.
    private void showImagePreview(
            BufferedImage image,
            String title
    ) {

        double scale = Math.min(
                1.0,
                Math.min(
                        800.0 / image.getWidth(),
                        600.0 / image.getHeight()
                )
        );

        int width = Math.max(
                1, (int) (image.getWidth() * scale)
        );
        int height = Math.max(
                1, (int) (image.getHeight() * scale)
        );

        Image scaled = image.getScaledInstance(
                width,
                height,
                Image.SCALE_SMOOTH
        );

        JLabel imageLabel =
                new JLabel(new ImageIcon(scaled));

        JOptionPane.showMessageDialog(
                panel,
                new JScrollPane(imageLabel),
                title,
                JOptionPane.PLAIN_MESSAGE
        );
    }

    // D4: Navigate PDF pages without downloading.
    private void showPdfPreview(Scroll scroll)
            throws IOException {

        int pageCount = previewService.getPdfPageCount(scroll);

        if (pageCount == 0) {
            throw new IOException("PDF contains no pages.");
        }

        int pageIndex = 0;

        while (true) {

            BufferedImage page =
                    previewService.previewPdfPage(
                            scroll, pageIndex
                    );

            double scale = Math.min(
                    1.0,
                    Math.min(
                            800.0 / page.getWidth(),
                            600.0 / page.getHeight()
                    )
            );

            Image scaled = page.getScaledInstance(
                    Math.max(1, (int) (page.getWidth() * scale)),
                    Math.max(1, (int) (page.getHeight() * scale)),
                    Image.SCALE_SMOOTH
            );

            JLabel pageLabel =
                    new JLabel(new ImageIcon(scaled));

            Object[] options = {
                    "Previous",
                    "Next",
                    "Close"
            };

            int choice = JOptionPane.showOptionDialog(
                    panel,
                    new JScrollPane(pageLabel),
                    "PDF Preview: " + scroll.getName()
                            + " | Page " + (pageIndex + 1)
                            + " of " + pageCount,
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[2]
            );

            if (choice == 0 && pageIndex > 0) {
                pageIndex--;
            } else if (choice == 1
                    && pageIndex < pageCount - 1) {
                pageIndex++;
            } else if (choice == 2
                    || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }
        }
    }

    // D4: Separate preview logic from GUI dialogs for testing.
    String performPreview(String scrollId) throws IOException {

        Scroll scroll = findScrollById(scrollId);

        if (scroll == null) {
            throw new IllegalArgumentException(
                    "Scroll not found."
            );
        }

        return previewService.preview(scroll);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public JPanel getPanel() {
        return panel;
    }

    @Override
    public void onShow() {
        updateGuestPermissions();
        refreshScrollList();
    }

    // D2: Find a scroll using its unique ID
    Scroll findScrollById(String scrollId) {
        if (scrollId == null || scrollId.isBlank()) {
            return null;
        }

        for (Scroll scroll : scrollManager.getScrolls()) {
            if (scroll.getId().equalsIgnoreCase(scrollId.trim())) {
                return scroll;
            }
        }

        return null;
    }

    // D2: Perform the download independently of GUI dialogs
    void performDownload(String scrollId, Path destination)
            throws IOException {

        User user = currentUserSupplier.get();

        if (user == null || user.getRole().isGuest()) {
            throw new IllegalStateException(
                    ScrollDownloadService.GUEST_MESSAGE
            );
        }

        if (downloadService == null) {
            throw new IllegalStateException(
                    "Download service is not available."
            );
        }

        Scroll scroll = findScrollById(scrollId);

        if (scroll == null) {
            throw new IllegalArgumentException(
                    "Scroll not found."
            );
        }

        downloadService.download(user, scroll, destination);
    }

    // IMP-11: Download using Replace or Keep Both.
    void performDownload(
            String scrollId,
            Path destination,
            boolean replace
    ) throws IOException {

        User user = currentUserSupplier.get();

        if (user == null || user.getRole().isGuest()) {
            throw new IllegalStateException(
                    ScrollDownloadService.GUEST_MESSAGE
            );
        }

        if (downloadService == null) {
            throw new IllegalStateException(
                    "Download service is not available."
            );
        }

        Scroll scroll = findScrollById(scrollId);

        if (scroll == null) {
            throw new IllegalArgumentException(
                    "Scroll not found."
            );
        }

        downloadService.downloadWithOption(
                user,
                scroll,
                destination,
                replace
        );
    }

    // Test helpers
    String getDisplayedScrolls() {
        return scrollList.getText();
    }

    void setFilters(String scrollId, String uploaderId, String name, String date) {
        scrollIdField.setText(scrollId);
        uploaderIdField.setText(uploaderId);
        nameField.setText(name);
        dateField.setText(date);
        refreshScrollList();
    }

    boolean isUploadEnabled() {
        return uploadButton.isEnabled();
    }

    boolean isDeleteEnabled() {
        return deleteButton.isEnabled();
    }

    // D2: Test helper for download permissions
    boolean isDownloadEnabled() {
        return downloadButton.isEnabled();
    }

    // IMP-9: Test helpers for the guest download notice
    boolean isAdminPanelVisible() {
        return adminButton.isVisible();
    }

    // IMP-7: Connect the lookup from user ID to username
    public void setUploaderNames(Function<String, String> uploaderNames) {
        this.uploaderNames = java.util.Objects.requireNonNull(uploaderNames, "uploaderNames");
    }

    // IMP-7: "alice (U1)", or just "U1" if that user no longer exists.
    // The ID stays visible because usernames can repeat and the filter uses IDs.
    String uploaderLabel(String uploaderId) {
        String username = uploaderNames.apply(uploaderId);

        return username == null || username.isBlank()
                ? uploaderId
                : username + " (" + uploaderId + ")";
    }

    boolean isGuestNoticeVisible() {
        return guestNoticeLabel.isVisible();
    }

    String getDownloadTooltip() {
        return downloadButton.getToolTipText();
    }
}