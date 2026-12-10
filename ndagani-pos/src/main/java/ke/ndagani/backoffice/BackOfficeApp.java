package ke.ndagani.backoffice;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import ke.ndagani.dao.JdbcProductDao;
import ke.ndagani.dao.JdbcSaleDao;
import ke.ndagani.dao.JdbcUserDao;
import ke.ndagani.dao.ProductDao;
import ke.ndagani.dao.SaleDao;
import ke.ndagani.model.Product;
import ke.ndagani.model.Role;
import ke.ndagani.model.User;
import ke.ndagani.security.PasswordHasher;

/**
 * Swing back-office program for the administrator: product maintenance and the daily sales report.
 * It uses the same DAOs as the JavaFX client. Start it with:
 * {@code mvn exec:java -Dexec.mainClass=ke.ndagani.backoffice.BackOfficeApp}
 */
public class BackOfficeApp {
    private static final Color GREEN = new Color(37, 91, 57);
    private static final Color DARK_GREEN = new Color(27, 65, 44);
    private static final Color PALE_GREEN = new Color(232, 242, 233);
    private static final Color APP_BACKGROUND = new Color(242, 246, 242);
    private static final Color TEXT = new Color(43, 59, 47);

    private final ProductDao productDao = new JdbcProductDao();
    private final SaleDao saleDao = new JdbcSaleDao();

    private final JFrame frame = new JFrame("Ndagani Agrovet - Back Office");
    private final ProductTableModel productModel = new ProductTableModel();
    private final JTable productTable = new JTable(productModel);
    private final JTextField nameField = new JTextField(18);
    private final JTextField categoryField = new JTextField(18);
    private final JTextField priceField = new JTextField(18);
    private final JTextField stockField = new JTextField(18);
    private final JTextField reorderField = new JTextField(18);
    private final JLabel statusLabel = new JLabel(" ");
    private final JTabbedPane tabs = new JTabbedPane();

    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final DefaultTableModel reportModel = new DefaultTableModel(
            new String[] {"Product", "Category", "Quantity sold", "Amount earned"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JLabel reportTotalLabel = new JLabel("Choose a date and press Load report.");
    private final JButton loadReportButton = new JButton("Load report");

    /** Standalone entry point. */
    public static void main(String[] args) {
        openBackOffice();
    }

    /** Opens the back office from either the JavaFX client or the standalone entry point. */
    public static void openBackOffice() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to the default look and feel
            }
            applyTheme();
            User admin = signIn();
            if (admin == null) {
                return;
            }
            new BackOfficeApp().show();
        });
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(APP_BACKGROUND);
        frame.setJMenuBar(buildMenuBar());
        frame.add(buildHeader(), BorderLayout.NORTH);
        JPanel workspace = new JPanel(new BorderLayout(16, 0));
        workspace.setBackground(APP_BACKGROUND);
        workspace.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        JPanel form = buildProductForm();
        form.setPreferredSize(new Dimension(330, 0));
        workspace.add(form, BorderLayout.WEST);
        tabs.addTab("  Products  ", buildProductsPanel());
        tabs.addTab("Daily sales report", buildReportPanel());
        styleTabs();
        workspace.add(tabs, BorderLayout.CENTER);
        frame.add(workspace, BorderLayout.CENTER);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(232, 239, 232));
        statusLabel.setForeground(new Color(82, 101, 87));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        frame.add(statusLabel, BorderLayout.SOUTH);
        frame.setMinimumSize(new Dimension(980, 620));
        frame.setSize(1180, 720);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        loadProducts();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(DARK_GREEN);
        header.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 3));
        titles.setOpaque(false);
        JLabel brand = new JLabel("NDAGANI AGROVET");
        brand.setForeground(new Color(214, 235, 218));
        brand.setFont(new Font("Segoe UI", Font.BOLD, 11));
        JLabel title = new JLabel("Back office dashboard");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 23));
        titles.add(brand);
        titles.add(title);
        JLabel badge = new JLabel(" ADMINISTRATION  ");
        badge.setOpaque(true);
        badge.setBackground(DARK_GREEN);
        badge.setForeground(Color.WHITE);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(113, 151, 123)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JButton addProduct = new JButton("+ Add product");
        styleButton(addProduct, new Color(232, 242, 233), DARK_GREEN);
        addProduct.addActionListener(e -> {
            tabs.setSelectedIndex(0);
            clearForm();
            nameField.requestFocusInWindow();
        });
        JButton loadReport = new JButton("Load report");
        styleButton(loadReport, GREEN, Color.WHITE);
        loadReport.addActionListener(e -> {
            tabs.setSelectedIndex(1);
            loadReport();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(addProduct);
        actions.add(loadReport);
        actions.add(badge);
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildProductsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(APP_BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 4));
        panel.add(sectionHeading("Product catalogue", "Manage prices, stock levels and reorder points."), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(buildProductTable());
        styleScrollPane(scroll);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel sectionHeading(String titleText, String subtitleText) {
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 4));
        heading.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(DARK_GREEN);
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(111, 127, 115));
        heading.add(title);
        heading.add(subtitle);
        return heading;
    }

    private void styleTabs() {
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabs.setForeground(TEXT);
        tabs.setBackground(APP_BACKGROUND);
        tabs.setBorder(BorderFactory.createEmptyBorder());
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
    }

    private static void styleScrollPane(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createLineBorder(new Color(222, 232, 223)));
        scroll.getViewport().setBackground(Color.WHITE);
    }

    // ------------------------------------------------------------------ sign-in

    /** Asks for administrator credentials (three tries). Passwords are checked against the salted hash. */
    private static User signIn() {
        ke.ndagani.dao.UserDao dao = new JdbcUserDao();
        for (int attempt = 1; attempt <= 3; attempt++) {
            JTextField user = new JTextField();
            JPasswordField pass = new JPasswordField();
            Object[] form = {"Administrator username:", user, "Password:", pass};
            if (JOptionPane.showConfirmDialog(null, form, "Back Office login", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                return null;
            }
            char[] password = pass.getPassword();
            try {
                Optional<User> found = dao.findByUsername(user.getText().trim());
                String hash = found.map(User::getPasswordHash).orElse(PasswordHasher.DUMMY_HASH);
                boolean ok = PasswordHasher.verify(password, hash);
                if (ok && found.isPresent()) {
                    if (found.get().getRole() == Role.ADMIN) {
                        return found.get();
                    }
                    JOptionPane.showMessageDialog(null, "Only the administrator may use the back office.");
                    return null;
                }
                JOptionPane.showMessageDialog(null, "Invalid username or password.");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
                return null;
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ menu, form, table

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(DARK_GREEN);
        bar.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        JMenu file = new JMenu("File");
        JMenuItem refresh = new JMenuItem("Refresh products");
        refresh.addActionListener(e -> loadProducts());
        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> frame.dispose());
        file.add(refresh);
        file.addSeparator();
        file.add(exit);
        JMenu reports = new JMenu("Reports");
        JMenuItem daily = new JMenuItem("Daily sales report");
        daily.addActionListener(e -> tabs.setSelectedIndex(1));
        reports.add(daily);
        bar.add(file);
        bar.add(reports);
        for (JMenu menu : new JMenu[] {file, reports}) {
            menu.setForeground(Color.WHITE);
            menu.setFont(menu.getFont().deriveFont(Font.BOLD));
        }
        return bar;
    }

    private JPanel buildProductForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 232, 223), 1),
                BorderFactory.createEmptyBorder(18, 16, 14, 16)));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        JLabel formTitle = new JLabel("Product details");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        formTitle.setForeground(DARK_GREEN);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(formTitle, gbc);
        String[] labels = {"Name", "Category", "Unit price (KES)", "Stock", "Reorder level"};
        JTextField[] fields = {nameField, categoryField, priceField, stockField, reorderField};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i + 1;
            gbc.gridwidth = 1;
            gbc.fill = GridBagConstraints.NONE;
            form.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            form.add(fields[i], gbc);
            fields[i].setPreferredSize(new Dimension(130, 34));
            fields[i].setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(213, 225, 215)),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        }
        JButton add = new JButton("Add product");
        JButton edit = new JButton("Save changes");
        JButton delete = new JButton("Delete");
        JButton clear = new JButton("Clear form");
        styleButton(add, GREEN, Color.WHITE);
        styleButton(edit, new Color(232, 242, 233), DARK_GREEN);
        styleButton(delete, new Color(255, 239, 235), new Color(159, 65, 48));
        styleButton(clear, new Color(240, 244, 240), TEXT);
        add.addActionListener(e -> addProduct());
        edit.addActionListener(e -> editProduct());
        delete.addActionListener(e -> deleteProduct());
        clear.addActionListener(e -> clearForm());
        JPanel buttons = new JPanel(new GridLayout(2, 2, 6, 6));
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);
        buttons.add(clear);
        gbc.gridx = 0;
        gbc.gridy = labels.length + 1;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(14, 6, 4, 6);
        form.add(buttons, gbc);
        gbc.gridy = labels.length + 2;
        gbc.weighty = 1;
        form.add(new JLabel("<html><i>Select a row to edit or delete it.</i></html>"), gbc);
        return form;
    }

    private JTable buildProductTable() {
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setAutoCreateRowSorter(true);
        productTable.setRowHeight(36);
        styleTable(productTable);
        ProductCellRenderer renderer = new ProductCellRenderer();
        for (int i = 0; i < productTable.getColumnCount(); i++) {
            productTable.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        productTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });
        return productTable;
    }

    private JPanel buildReportPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 12));
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(220, 24));
        loadReportButton.addActionListener(e -> loadReport());
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(sectionHeading("Daily sales report", "Review sales totals for a selected day."), BorderLayout.NORTH);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.setOpaque(false);
        controls.add(new JLabel("Date:"));
        controls.add(dateSpinner);
        controls.add(loadReportButton);
        controls.add(progressBar);
        top.add(controls, BorderLayout.CENTER);
        JTable reportTable = new JTable(reportModel);
        reportTable.setRowHeight(30);
        styleTable(reportTable);
        panel.setBackground(APP_BACKGROUND);
        styleButton(loadReportButton, GREEN, Color.WHITE);
        reportTotalLabel.setForeground(GREEN);
        reportTotalLabel.setFont(reportTotalLabel.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(top, BorderLayout.NORTH);
        JScrollPane reportScroll = new JScrollPane(reportTable);
        styleScrollPane(reportScroll);
        panel.add(reportScroll, BorderLayout.CENTER);
        panel.add(reportTotalLabel, BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ actions

    private void loadProducts() {
        async(productDao::findAll, list -> {
            productModel.setProducts(list);
            status("Loaded " + list.size() + " products.");
        });
    }

    private void addProduct() {
        Product p = readForm(0);
        if (p == null) {
            return;
        }
        async(() -> productDao.insert(p), id -> {
            clearForm();
            loadProducts();
            status("Added '" + p.getName() + "'.");
        });
    }

    private void editProduct() {
        Product selected = selectedProduct();
        if (selected == null) {
            JOptionPane.showMessageDialog(frame, "Select a product in the table first.");
            return;
        }
        Product p = readForm(selected.getProductId());
        if (p == null) {
            return;
        }
        async(() -> {
            productDao.update(p);
            return null;
        }, v -> {
            loadProducts();
            status("Updated '" + p.getName() + "'.");
        });
    }

    private void deleteProduct() {
        Product selected = selectedProduct();
        if (selected == null) {
            JOptionPane.showMessageDialog(frame, "Select a product in the table first.");
            return;
        }
        if (JOptionPane.showConfirmDialog(frame, "Delete '" + selected.getName() + "'?", "Confirm delete",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        async(() -> {
            productDao.delete(selected.getProductId());
            return null;
        }, v -> {
            clearForm();
            loadProducts();
            status("Deleted '" + selected.getName() + "'.");
        });
    }

    private void loadReport() {
        try {
            dateSpinner.commitEdit();
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(frame, "Enter a valid date in yyyy-MM-dd format.",
                    "Invalid date", JOptionPane.WARNING_MESSAGE);
            return;
        }
        LocalDate date = ((Date) dateSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        reportModel.setRowCount(0);
        reportTotalLabel.setText("Loading report for " + date + "...");
        try {
            new SalesReportWorker(productDao, saleDao, date, progressBar, reportModel, reportTotalLabel,
                    loadReportButton, this::showError).execute();
        } catch (RuntimeException e) {
            loadReportButton.setEnabled(true);
            showError(e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Reads and validates the form; returns null (after telling the user) if anything is invalid. */
    private Product readForm(int productId) {
        try {
            String name = nameField.getText().trim();
            String category = categoryField.getText().trim();
            if (name.isEmpty() || name.length() > 80) {
                throw new IllegalArgumentException("Name is required (max 80 characters).");
            }
            if (category.isEmpty() || category.length() > 40) {
                throw new IllegalArgumentException("Category is required (max 40 characters).");
            }
            BigDecimal price;
            try {
                price = new BigDecimal(priceField.getText().trim()).setScale(2, java.math.RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Unit price must be a number, e.g. 1250.00.");
            }
            if (price.signum() < 0) {
                throw new IllegalArgumentException("Unit price cannot be negative.");
            }
            int stock = parseNonNegative(stockField.getText(), "Stock");
            int reorder = parseNonNegative(reorderField.getText(), "Reorder level");
            return new Product(productId, name, category, price, stock, reorder);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "Check the form", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private static int parseNonNegative(String text, String field) {
        try {
            int v = Integer.parseInt(text.trim());
            if (v < 0) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number, zero or more.");
        }
    }

    private Product selectedProduct() {
        int row = productTable.getSelectedRow();
        return row < 0 ? null : productModel.getProduct(productTable.convertRowIndexToModel(row));
    }

    private void fillFormFromSelection() {
        Product p = selectedProduct();
        if (p != null) {
            nameField.setText(p.getName());
            categoryField.setText(p.getCategory());
            priceField.setText(p.getUnitPrice().toPlainString());
            stockField.setText(String.valueOf(p.getStock()));
            reorderField.setText(String.valueOf(p.getReorderLevel()));
        }
    }

    private void clearForm() {
        productTable.clearSelection();
        for (JTextField f : new JTextField[] {nameField, categoryField, priceField, stockField, reorderField}) {
            f.setText("");
        }
    }

    private void status(String text) {
        statusLabel.setText(text);
    }

    private static void applyTheme() {
        UIManager.put("Panel.background", APP_BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", GREEN);
        UIManager.put("TabbedPane.background", APP_BACKGROUND);
        UIManager.put("TabbedPane.selected", Color.WHITE);
        UIManager.put("TabbedPane.contentAreaColor", Color.WHITE);
        UIManager.put("TableHeader.background", DARK_GREEN);
        UIManager.put("TableHeader.foreground", Color.WHITE);
        UIManager.put("Table.selectionBackground", PALE_GREEN);
        UIManager.put("Table.selectionForeground", DARK_GREEN);
        UIManager.put("MenuBar.background", DARK_GREEN);
        UIManager.put("Menu.background", DARK_GREEN);
        UIManager.put("Menu.foreground", Color.WHITE);
        UIManager.put("MenuItem.background", Color.WHITE);
        UIManager.put("MenuItem.foreground", TEXT);
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("ProgressBar.foreground", GREEN);
        UIManager.put("ProgressBar.background", new Color(225, 234, 226));
        UIManager.put("TabbedPane.focus", PALE_GREEN);
    }

    private static void styleTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(PALE_GREEN);
        table.setSelectionForeground(DARK_GREEN);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(237, 242, 237));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setRowMargin(1);
        JTableHeader header = table.getTableHeader();
        header.setBackground(DARK_GREEN);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setReorderingAllowed(false);
    }

    private static void styleButton(JButton button, Color background, Color foreground) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 12f));
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.darker(), 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
    }

    private void showError(Exception e) {
        String message = e == null || e.getMessage() == null || e.getMessage().isBlank()
                ? "Unexpected error." : e.getMessage();
        status("Error: " + message);
        JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Runs a database job in a SwingWorker and hands the result to the EDT, so the window never freezes. */
    private <T> void async(Callable<T> job, Consumer<T> onSuccess) {
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return job.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showError(e.getCause() instanceof Exception ? (Exception) e.getCause() : e);
                } catch (RuntimeException e) {
                    showError(e);
                }
            }
        };
        try {
            worker.execute();
        } catch (RuntimeException e) {
            showError(e);
        }
    }
}
