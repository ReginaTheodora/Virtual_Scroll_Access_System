
package vsas.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import vsas.Scroll;
import vsas.ScrollStatisticsService;
import vsas.User;

public class AdminStatisticsScreen implements Screen {

    public static final String ID = "admin-statistics";

    private final JPanel panel = new JPanel(new BorderLayout());
    private final JLabel summaryLabel = new JLabel();
    private final JButton backButton = new JButton("Back to Scrolls");

    private final Navigator navigator;
    private final ScrollStatisticsService statisticsService;
    private final Supplier<User> currentUserSupplier;

    // B4: Read-only statistics table.
    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new Object[]{
                            "Scroll ID",
                            "Scroll Name",
                            "Uploads",
                            "Downloads"
                    },
                    0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    public AdminStatisticsScreen(
            Navigator navigator,
            ScrollStatisticsService statisticsService,
            Supplier<User> currentUserSupplier) {

        this.navigator = Objects.requireNonNull(
                navigator, "navigator"
        );

        this.statisticsService = Objects.requireNonNull(
                statisticsService, "statisticsService"
        );

        this.currentUserSupplier = Objects.requireNonNull(
                currentUserSupplier, "currentUserSupplier"
        );

        // B4: Page title.
        JLabel titleLabel = new JLabel("Scroll Upload/Download Statistics");

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(summaryLabel, BorderLayout.SOUTH);

        panel.add(topPanel, BorderLayout.NORTH);

        // B4: Display per-scroll statistics.
        JTable statisticsTable = new JTable(tableModel);
        statisticsTable.setFillsViewportHeight(true);

        panel.add(
                new JScrollPane(statisticsTable),
                BorderLayout.CENTER
        );

        // B4: Return to the existing scroll list.
        JPanel bottomPanel = new JPanel(new FlowLayout());
        bottomPanel.add(backButton);

        panel.add(bottomPanel, BorderLayout.SOUTH);

        backButton.addActionListener(e ->
                navigator.showScreen(ViewScrollsScreen.ID)
        );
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

        // B4: Check administrator permission every time
        // the statistics screen is opened.
        User currentUser = currentUserSupplier.get();

        List<Scroll> scrolls =
                statisticsService.getStatistics(currentUser);

        // B4: Refresh data instead of displaying old values.
        tableModel.setRowCount(0);

        int totalUploads = 0;
        int totalDownloads = 0;

        for (Scroll scroll : scrolls) {

            int uploads = scroll.getUploadCount();
            int downloads = scroll.getDownloadCount();

            tableModel.addRow(new Object[]{
                    scroll.getId(),
                    scroll.getName(),
                    uploads,
                    downloads
            });

            totalUploads += uploads;
            totalDownloads += downloads;
        }

        // B4: Display overall totals.
        summaryLabel.setText(
                "Total Uploads: " + totalUploads
                        + "    |    Total Downloads: "
                        + totalDownloads
        );
    }

    // B4: Test helpers.
    int getDisplayedRowCount() {
        return tableModel.getRowCount();
    }

    Object getDisplayedValueAt(int row, int column) {
        return tableModel.getValueAt(row, column);
    }

    String getSummaryText() {
        return summaryLabel.getText();
    }
}