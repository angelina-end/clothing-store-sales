package com.store.ui;

import com.store.dto.BrandSalesRow;
import com.store.dto.ProductFilter;
import com.store.dto.SalesByDayRow;
import com.store.dto.TopProductRow;
import com.store.dto.SaleCreateRequest;
import com.store.exception.AppException;
import com.store.exception.ValidationException;
import com.store.model.*;
import com.store.service.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public class MainFrame extends JFrame {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final AuthService authService;
    private final ProductService productService;
    private final SaleService saleService;
    private final ReportExportService exportService;

    private JTable productTable;
    private DefaultTableModel productModel;
    private JTable saleTable;
    private DefaultTableModel saleModel;
    private JLabel statusLabel;
    private JLabel statsLabel;

    private final Runnable onLogout;
    private JComboBox<String> sortBox;
    private JCheckBox descending;
    private JTextField fromField;
    private JTextField toField;
    private JTextField nameFilter;
    private JComboBox<Brand> brandFilter;
    private JComboBox<String> colorFilter;
    private JTextField sizeFilter;
    private JComboBox<Category> categoryFilter;

    public MainFrame(AuthService authService, ProductService productService,
                     SaleService saleService, ReportExportService exportService,
                     Runnable onLogout) {
        this.onLogout = onLogout;
        this.authService = authService;
        this.productService = productService;
        this.saleService = saleService;
        this.exportService = exportService;

        setTitle("Fashion Store — Учёт продаж");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(960, 600));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG);

        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        refreshProducts();
        refreshSales();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.HEADER_BG);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        JLabel logo = new JLabel("👗 Fashion Store");
        logo.setFont(UiTheme.font(18, Font.BOLD));
        logo.setForeground(Color.WHITE);
        left.add(logo);

        JLabel badge = new JLabel("  " + authService.getCurrentUser().getRole().name() + "  ");
        badge.setOpaque(true);
        badge.setBackground(UiTheme.ACCENT);
        badge.setForeground(Color.WHITE);
        badge.setFont(UiTheme.font(11, Font.BOLD));
        badge.setBorder(new EmptyBorder(3, 8, 3, 8));
        left.add(badge);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        JLabel user = new JLabel(authService.getCurrentUser().getFullName());
        user.setFont(UiTheme.font(13, Font.PLAIN));
        user.setForeground(new Color(203, 213, 225));
        right.add(user);

        JButton logout = UiTheme.secondaryButton("Выйти");
        logout.setBackground(new Color(51, 65, 85));
        logout.setForeground(Color.WHITE);
        logout.addActionListener(e -> {
            authService.logout();
            dispose();
            onLogout.run();
        });
        right.add(logout);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.font(13, Font.BOLD));
        tabs.setBackground(UiTheme.BG);
        tabs.setForeground(UiTheme.TEXT);
        tabs.setBorder(new EmptyBorder(8, 12, 8, 12));
        tabs.addTab("  🛍  Товары  ", buildProductsPanel());
        tabs.addTab("  🧾  Продажи  ", buildSalesPanel());
        tabs.addTab("  📊  Аналитика  ", buildReportsPanel());
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(8, 16, 8, 16)
        ));
        statusLabel = new JLabel("Готово");
        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        statusLabel.setForeground(UiTheme.MUTED);
        statsLabel = new JLabel("");
        statsLabel.setFont(UiTheme.font(12, Font.BOLD));
        statsLabel.setForeground(UiTheme.TEXT);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(statsLabel, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildProductsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UiTheme.BG);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));

        // Filter card
        JPanel filters = UiTheme.cardPanel();
        filters.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 6));

        nameFilter = UiTheme.field(12);
        brandFilter = new JComboBox<>();
        brandFilter.addItem(null);
        productService.getAllBrands().forEach(brandFilter::addItem);
        UiTheme.styleCombo(brandFilter);
        colorFilter = new JComboBox<>(new String[]{"", "Белый", "Чёрный", "Серый", "Синий", "Красный", "Зелёный", "Коричневый", "Мульти"});
        UiTheme.styleCombo(colorFilter);
        sizeFilter = UiTheme.field(5);
        categoryFilter = new JComboBox<>();
        categoryFilter.addItem(null);
        for (Category c : Category.values()) categoryFilter.addItem(c);
        UiTheme.styleCombo(categoryFilter);

        filters.add(UiTheme.mutedLabel("Название"));
        filters.add(nameFilter);
        filters.add(UiTheme.mutedLabel("Бренд"));
        filters.add(brandFilter);
        filters.add(UiTheme.mutedLabel("Цвет"));
        filters.add(colorFilter);
        filters.add(UiTheme.mutedLabel("Размер"));
        filters.add(sizeFilter);
        filters.add(UiTheme.mutedLabel("Категория"));
        filters.add(categoryFilter);

        sortBox = new JComboBox<>(new String[]{"Название", "Цена", "Остаток", "Бренд"});
        UiTheme.styleCombo(sortBox);
        descending = new JCheckBox("По убыванию");
        descending.setOpaque(false);
        filters.add(UiTheme.mutedLabel("Сортировка"));
        filters.add(sortBox);
        filters.add(descending);

        JButton searchBtn = UiTheme.primaryButton("Найти");
        searchBtn.addActionListener(e -> refreshProducts());
        filters.add(searchBtn);
        JButton resetBtn = UiTheme.secondaryButton("Сброс");
        resetBtn.addActionListener(e -> {
            nameFilter.setText("");
            brandFilter.setSelectedIndex(0);
            colorFilter.setSelectedIndex(0);
            sizeFilter.setText("");
            categoryFilter.setSelectedIndex(0);
            sortBox.setSelectedIndex(0);
            descending.setSelected(false);
            refreshProducts();
        });
        filters.add(resetBtn);

        filters.setLayout(new GridLayout(0, 6, 8, 6));
        panel.add(filters, BorderLayout.NORTH);

        productModel = new DefaultTableModel(
                new String[]{"ID", "Название", "Бренд", "Категория", "Цвет", "Размер", "Цена BYN", "Остаток"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0, 7 -> Long.class;
                    case 6 -> BigDecimal.class;
                    default -> String.class;
                };
            }
        };
        productTable = new JTable(productModel);
        UiTheme.styleTable(productTable);
        productTable.getColumnModel().getColumn(0).setMaxWidth(60);
        productTable.getColumnModel().getColumn(7).setMaxWidth(80);
        panel.add(UiTheme.wrapTable(productTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        JButton sellBtn = UiTheme.successButton("🛒 Оформить продажу");
        sellBtn.addActionListener(e -> doQuickSale());
        actions.add(sellBtn);
        if (authService.hasRole(Role.ADMIN)) {
            JButton addBtn = UiTheme.primaryButton("＋ Добавить товар");
            addBtn.addActionListener(e -> showProductDialog(null));
            actions.add(addBtn);
            JButton editBtn = UiTheme.secondaryButton("Изменить");
            editBtn.addActionListener(e -> editSelectedProduct());
            actions.add(editBtn);
            JButton deleteBtn = UiTheme.dangerButton("Удалить");
            deleteBtn.addActionListener(e -> deleteSelectedProduct());
            actions.add(deleteBtn);
        }
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildSalesPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UiTheme.BG);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel top = UiTheme.cardPanel();
        top.setLayout(new BorderLayout());
        top.add(UiTheme.titleLabel("Журнал продаж"), BorderLayout.WEST);
        JButton refresh = UiTheme.secondaryButton("Обновить");
        refresh.addActionListener(e -> refreshSales());
        top.add(refresh, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        saleModel = new DefaultTableModel(
                new String[]{"ID", "Дата", "Кассир", "Сумма BYN", "Статус", "Примечание"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        saleTable = new JTable(saleModel);
        UiTheme.styleTable(saleTable);
        saleTable.getColumnModel().getColumn(0).setMaxWidth(60);
        panel.add(UiTheme.wrapTable(saleTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        JButton details = UiTheme.primaryButton("Детали");
        details.addActionListener(e -> showSaleDetails());
        JButton cancel = UiTheme.dangerButton("Отменить продажу");
        cancel.addActionListener(e -> doCancelSale());
        actions.add(details);
        actions.add(cancel);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(UiTheme.BG);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBackground(Color.WHITE);
        area.setForeground(UiTheme.TEXT);
        area.setBorder(new EmptyBorder(12, 12, 12, 12));
        area.setText("Выберите отчёт кнопкой выше.");

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));

        JPanel buttons = UiTheme.cardPanel();
        buttons.setLayout(new GridLayout(0, 5, 8, 6));
        fromField = UiTheme.field(8);
        fromField.setText(LocalDate.now().minusDays(30).format(DATE));
        toField = UiTheme.field(8);
        toField.setText(LocalDate.now().format(DATE));
        buttons.add(UiTheme.mutedLabel("С"));
        buttons.add(fromField);
        buttons.add(UiTheme.mutedLabel("по"));
        buttons.add(toField);

        JButton byDay = UiTheme.primaryButton("Продажи по дням");
        byDay.addActionListener(e -> {
            try {
                List<SalesByDayRow> data = saleService.reportSalesByDay(date(fromField), date(toField));
                StringBuilder sb = new StringBuilder();
                sb.append("══════════════════════════════════════════════════════════════════\n");
                sb.append("  ПРОДАЖИ ПО ДНЯМ (за выбранный период)\n");
                sb.append("══════════════════════════════════════════════════════════════════\n\n");
                sb.append(String.format("%-14s %10s %16s%n", "Дата", "Чеков", "Сумма BYN"));
                sb.append("───────────────────────────────────────────────────────────────────\n");
                for (SalesByDayRow r : data) {
                    sb.append(String.format("%-14s %10s %16s%n",
                            r.day(), r.salesCount(), r.total()));
                }
                area.setText(sb.toString());
                setStatus("Отчёт: продажи по дням");
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(byDay);

        JButton top = UiTheme.primaryButton("Топ товаров");
        top.addActionListener(e -> {
            try {
                List<TopProductRow> data = saleService.reportTopProducts(date(fromField), date(toField), 10);
                StringBuilder sb = new StringBuilder();
                sb.append("═════════════════════════════════════════════════════════════════════════\n");
                sb.append("  ТОП-10 ТОВАРОВ\n");
                sb.append("═════════════════════════════════════════════════════════════════════════\n\n");
                sb.append(String.format("%-24s %-12s %8s %12s%n", "Товар", "Бренд", "Шт", "Выручка"));
                sb.append("──────────────────────────────────────────────────────────────────────────\n");
                for (TopProductRow r : data) {
                    sb.append(String.format("%-24s %-12s %8s %12s%n",
                            r.productName(), r.brandName(), r.quantity(), r.revenue()));
                }
                area.setText(sb.toString());
                setStatus("Отчёт: топ товаров");
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(top);

        JButton byBrand = UiTheme.primaryButton("По брендам");
        byBrand.addActionListener(e -> {
            try {
                List<BrandSalesRow> data = saleService.reportSalesByBrand(date(fromField), date(toField));
                StringBuilder sb = new StringBuilder();
                sb.append("══════════════════════════════════════════════════════════════════\n");
                sb.append("  ПРОДАЖИ ПО БРЕНДАМ\n");
                sb.append("══════════════════════════════════════════════════════════════════\n\n");
                sb.append(String.format("%-16s %8s %14s%n", "Бренд", "Шт", "Выручка BYN"));
                sb.append("─────────────────────────────────────────────────────────────────\n");
                for (BrandSalesRow r : data) {
                    sb.append(String.format("%-16s %8s %14s%n",
                            r.brandName(), r.quantity(), r.revenue()));
                }
                area.setText(sb.toString());
                setStatus("Отчёт: продажи по брендам");
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(byBrand);

        JButton topCsv = UiTheme.successButton("⬇ CSV топ товаров");
        topCsv.addActionListener(e -> {
            try {
                Path path = exportService.exportTopProductsCsv(
                        saleService.reportTopProducts(date(fromField), date(toField), 10),
                        Path.of("reports", "top_products.csv"));
                setStatus("Экспорт CSV: " + path.toAbsolutePath());
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(topCsv);

        JButton exportCsv = UiTheme.successButton("⬇ CSV по дням");
        exportCsv.addActionListener(e -> {
            try {
                List<SalesByDayRow> data = saleService.reportSalesByDay(date(fromField), date(toField));
                Path path = exportService.exportSalesByDayCsv(data, Path.of("reports", "sales_by_day.csv"));
                JOptionPane.showMessageDialog(this, "Сохранено:\n" + path.toAbsolutePath(),
                        "Экспорт", JOptionPane.INFORMATION_MESSAGE);
                setStatus("Экспорт CSV: " + path.getFileName());
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(exportCsv);

        JButton exportXlsx = UiTheme.successButton("⬇ XLSX по брендам");
        exportXlsx.addActionListener(e -> {
            try {
                List<BrandSalesRow> data = saleService.reportSalesByBrand(date(fromField), date(toField));
                Path path = exportService.exportSalesByBrandXlsx(data, Path.of("reports", "sales_by_brand.xlsx"));
                JOptionPane.showMessageDialog(this, "Сохранено:\n" + path.toAbsolutePath(),
                        "Экспорт", JOptionPane.INFORMATION_MESSAGE);
                setStatus("Экспорт XLSX: " + path.getFileName());
            } catch (AppException ex) {
                showError(ex.getMessage());
            }
        });
        buttons.add(exportXlsx);

        panel.add(buttons, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void refreshProducts() {
        try {
            Brand selectedBrand = (Brand) brandFilter.getSelectedItem();
            Category selectedCat = (Category) categoryFilter.getSelectedItem();
            String color = (String) colorFilter.getSelectedItem();
            if (color != null && color.isBlank()) color = null;

            ProductFilter filter = new ProductFilter(
                    nameFilter.getText().isBlank() ? null : nameFilter.getText().trim(),
                    selectedBrand != null ? selectedBrand.getId() : null,
                    selectedCat,
                    color,
                    sizeFilter.getText().isBlank() ? null : sizeFilter.getText().trim(),
                    true,
                    true,
                    new String[]{"name", "price", "stock_quantity", "brand_name"}[sortBox.getSelectedIndex()],
                    !descending.isSelected(),
                    200,
                    0
            );
            List<Product> products = productService.search(filter);
            productModel.setRowCount(0);
            int totalStock = 0;
            for (Product p : products) {
                productModel.addRow(new Object[]{
                        p.getId(), p.getName(), p.getBrandName(),
                        p.getCategory().getDisplayName(), p.getColor(), p.getSizeValue(),
                        p.getPrice(), p.getStockQuantity()
                });
                totalStock += p.getStockQuantity();
            }
            setStatus("Найдено товаров: " + products.size());
            statsLabel.setText("На складе: " + totalStock + " шт.");
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshSales() {
        try {
            List<Sale> sales = saleService.findByDateRange(LocalDate.now().minusMonths(3), LocalDate.now(), null);
            saleModel.setRowCount(0);
            BigDecimal sum = BigDecimal.ZERO;
            for (Sale s : sales) {
                saleModel.addRow(new Object[]{
                        s.getId(),
                        s.getSaleDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                        s.getUserFullName(),
                        s.getTotalAmount(),
                        s.getStatus().getDisplayName(),
                        s.getNote() != null ? s.getNote() : ""
                });
                if (s.getStatus() == SaleStatus.COMPLETED && s.getTotalAmount() != null) {
                    sum = sum.add(s.getTotalAmount());
                }
            }
            setStatus("Продаж за 3 мес.: " + sales.size());
            statsLabel.setText("Сумма завершённых: " + sum + " BYN");
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void doQuickSale() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            showError("Выберите товар в таблице");
            return;
        }
        int modelRow = productTable.convertRowIndexToModel(row);
        Long productId = ((Number) productModel.getValueAt(modelRow, 0)).longValue();
        String productName = String.valueOf(productModel.getValueAt(modelRow, 1));

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Товар: " + productName));
        form.add(new JLabel("Количество:"));
        JTextField qtyField = UiTheme.field(8);
        qtyField.setText("1");
        form.add(qtyField);

        int res = JOptionPane.showConfirmDialog(this, form, "Оформление продажи",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        try {
            int qty = Integer.parseInt(matching(qtyField, "\\d{1,4}", "Количество: целое число"));
            SaleCreateRequest req = new SaleCreateRequest(
                    null,
                    List.of(new SaleCreateRequest.SaleItemRequest(productId, qty))
            );
            Sale sale = saleService.createSale(req);
            JOptionPane.showMessageDialog(this,
                    "Продажа №" + sale.getId() + " оформлена\nСумма: " + sale.getTotalAmount() + " BYN",
                    "Успех", JOptionPane.INFORMATION_MESSAGE);
            refreshProducts();
            refreshSales();
            setStatus("Оформлена продажа №" + sale.getId());
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void doCancelSale() {
        int row = saleTable.getSelectedRow();
        if (row < 0) {
            showError("Выберите продажу");
            return;
        }
        int modelRow = saleTable.convertRowIndexToModel(row);
        Long saleId = ((Number) saleModel.getValueAt(modelRow, 0)).longValue();
        int confirm = JOptionPane.showConfirmDialog(this,
                "Отменить продажу №" + saleId + " и вернуть товар на склад?",
                "Подтверждение", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            saleService.cancelSale(saleId);
            JOptionPane.showMessageDialog(this, "Продажа отменена, товар возвращён на склад");
            refreshProducts();
            refreshSales();
            setStatus("Отменена продажа №" + saleId);
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void showSaleDetails() {
        int row = saleTable.getSelectedRow();
        if (row < 0) {
            showError("Выберите продажу");
            return;
        }
        int modelRow = saleTable.convertRowIndexToModel(row);
        Long saleId = ((Number) saleModel.getValueAt(modelRow, 0)).longValue();
        try {
            Sale sale = saleService.getById(saleId);
            StringBuilder sb = new StringBuilder();
            sb.append("<html><body style='width:320px;font-family:Segoe UI;padding:8px'>");
            sb.append("<h3 style='margin:0 0 8px 0'>Продажа №").append(sale.getId()).append("</h3>");
            sb.append("<p><b>Дата:</b> ").append(sale.getSaleDate()).append("<br>");
            sb.append("<b>Кассир:</b> ").append(sale.getUserFullName()).append("<br>");
            sb.append("<b>Статус:</b> ").append(sale.getStatus().getDisplayName()).append("<br>");
            sb.append("<b>Сумма:</b> ").append(sale.getTotalAmount()).append(" BYN</p>");
            sb.append("<hr><b>Позиции:</b><ul style='margin-top:4px'>");
            for (SaleItem item : sale.getItems()) {
                sb.append("<li>").append(item.getProductName())
                        .append(" (").append(item.getBrandName()).append(", ")
                        .append(item.getSizeValue()).append(", ").append(item.getColor()).append(")")
                        .append(" × ").append(item.getQuantity())
                        .append(" = <b>").append(item.getLineTotal()).append(" BYN</b></li>");
            }
            sb.append("</ul></body></html>");
            JOptionPane.showMessageDialog(this, sb.toString(), "Детали продажи", JOptionPane.INFORMATION_MESSAGE);
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private Long selectedProductId() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            showError("Выберите товар в таблице");
            return null;
        }
        return ((Number) productModel.getValueAt(productTable.convertRowIndexToModel(row), 0)).longValue();
    }

    private void editSelectedProduct() {
        Long id = selectedProductId();
        if (id == null) return;
        try {
            showProductDialog(productService.getById(id));
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelectedProduct() {
        Long id = selectedProductId();
        if (id == null || JOptionPane.showConfirmDialog(this, "Удалить выбранный товар?",
                "Подтверждение", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            productService.delete(id);
            refreshProducts();
            setStatus("Товар удалён");
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void showProductDialog(Product existing) {
        JTextField nameF = UiTheme.field(20);
        JComboBox<Brand> brandC = new JComboBox<>();
        productService.getAllBrands().forEach(brandC::addItem);
        UiTheme.styleCombo(brandC);
        JComboBox<Category> catC = new JComboBox<>(Category.values());
        UiTheme.styleCombo(catC);
        JTextField colorF = UiTheme.field(10);
        JTextField sizeF = UiTheme.field(5);
        JTextField priceF = UiTheme.field(10);
        JTextField stockF = UiTheme.field(5);

        JTextField descriptionF = UiTheme.field(20);
        if (existing != null) {
            nameF.setText(existing.getName());
            for (int i = 0; i < brandC.getItemCount(); i++) {
                if (brandC.getItemAt(i).getId().equals(existing.getBrandId())) brandC.setSelectedIndex(i);
            }
            catC.setSelectedItem(existing.getCategory());
            colorF.setText(existing.getColor());
            sizeF.setText(existing.getSizeValue());
            priceF.setText(existing.getPrice().toPlainString());
            stockF.setText(String.valueOf(existing.getStockQuantity()));
            descriptionF.setText(existing.getDescription());
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(new EmptyBorder(8, 8, 8, 8));
        form.add(UiTheme.mutedLabel("Название"));
        form.add(nameF);
        form.add(UiTheme.mutedLabel("Бренд"));
        form.add(brandC);
        form.add(UiTheme.mutedLabel("Категория"));
        form.add(catC);
        form.add(UiTheme.mutedLabel("Цвет"));
        form.add(colorF);
        form.add(UiTheme.mutedLabel("Размер"));
        form.add(sizeF);
        form.add(UiTheme.mutedLabel("Цена"));
        form.add(priceF);
        form.add(UiTheme.mutedLabel("Остаток"));
        form.add(stockF);
        form.add(UiTheme.mutedLabel("Описание"));
        form.add(descriptionF);

        int res = JOptionPane.showConfirmDialog(this, form, existing == null ? "Новый товар" : "Изменение товара",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        try {
            Product p = existing == null ? new Product() : existing;
            p.setName(nameF.getText().trim());
            p.setBrandId(((Brand) brandC.getSelectedItem()).getId());
            p.setCategory((Category) catC.getSelectedItem());
            p.setColor(colorF.getText().trim());
            p.setSizeValue(sizeF.getText().trim().toUpperCase());
            p.setPrice(new BigDecimal(matching(priceF, "\\d{1,10}([.,]\\d{1,2})?",
                    "Цена: число, например 1990,50").replace(',', '.')));
            p.setStockQuantity(Integer.parseInt(matching(stockF, "\\d{1,6}", "Остаток: целое число")));
            p.setDescription(descriptionF.getText().trim());
            p.setActive(true);
            if (p.getDescription().length() > 500) {
                throw new ValidationException("Описание не длиннее 500 символов");
            }
            if (existing == null) {
                productService.create(p);
            } else {
                productService.update(p);
            }
            refreshProducts();
            setStatus("Товар сохранён: " + p.getName());
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private String matching(JTextField field, String regex, String message) {
        String value = field.getText().trim();
        if (!value.matches(regex)) {
            throw new ValidationException(message);
        }
        return value;
    }

    private LocalDate date(JTextField field) {
        String value = matching(field, "\\d{2}\\.\\d{2}\\.\\d{4}", "Дата в формате дд.мм.гггг");
        try {
            return LocalDate.parse(value, DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Такой даты не существует: " + value);
        }
    }

    private void setStatus(String msg) {
        statusLabel.setText(msg);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}
