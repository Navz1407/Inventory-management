import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class App extends JFrame {

    private static final String URL = "jdbc:mysql://localhost:3306/store_inventory";
    private static final String USER = "root";
    private static final String PASSWORD = "sqlx7260";

    private Connection conn;
    private JTable table;
    private DefaultTableModel model;

    public App() {
        // Frame setup
        setTitle("Store Billing System");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Table
        model = new DefaultTableModel(new String[]{"ID", "Name", "Category", "Price", "Quantity"}, 0);
        table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel();
        JButton btnShow = new JButton("Show Products");
        JButton btnAdd = new JButton("Add Product");
        JButton btnSale = new JButton("Process Sale");
        JButton btnSalesHistory = new JButton("View Sales");
        buttonPanel.add(btnShow);
        buttonPanel.add(btnAdd);
        buttonPanel.add(btnSale);
        buttonPanel.add(btnSalesHistory);
        add(buttonPanel, BorderLayout.SOUTH);

        // Connect to DB
        try {
            conn = DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "DB Connection Failed!");
            e.printStackTrace();
        }

        // Button Actions
        btnShow.addActionListener(e -> showProducts());
        btnAdd.addActionListener(e -> addProductDialog());
        btnSale.addActionListener(e -> processSaleDialog());
        btnSalesHistory.addActionListener(e -> showSalesHistory());
    }

    // Show products in table
    private void showProducts() {
        try {
            model.setRowCount(0);
            String query = "SELECT * FROM products";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("product_id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getDouble("price"),
                        rs.getInt("quantity")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Add product dialog
    private void addProductDialog() {
        JTextField nameField = new JTextField();
        JTextField categoryField = new JTextField();
        JTextField priceField = new JTextField();
        JTextField qtyField = new JTextField();

        Object[] fields = {
                "Name:", nameField,
                "Category:", categoryField,
                "Price:", priceField,
                "Quantity:", qtyField
        };

        int option = JOptionPane.showConfirmDialog(this, fields, "Add Product", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                String sql = "INSERT INTO products (name, category, price, quantity) VALUES (?, ?, ?, ?)";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, nameField.getText());
                ps.setString(2, categoryField.getText());
                ps.setDouble(3, Double.parseDouble(priceField.getText()));
                ps.setInt(4, Integer.parseInt(qtyField.getText()));
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Product added!");
                showProducts();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }

    // Process sale dialog
    private void processSaleDialog() {
        JTextField productIdField = new JTextField();
        JTextField qtyField = new JTextField();

        Object[] fields = {
                "Product ID:", productIdField,
                "Quantity to Sell:", qtyField
        };

        int option = JOptionPane.showConfirmDialog(this, fields, "Process Sale", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                int productId = Integer.parseInt(productIdField.getText());
                int qtyToSell = Integer.parseInt(qtyField.getText());

                conn.setAutoCommit(false);
                String checkStock = "SELECT name, price, quantity FROM products WHERE product_id = ?";
                PreparedStatement psCheck = conn.prepareStatement(checkStock);
                psCheck.setInt(1, productId);
                ResultSet rs = psCheck.executeQuery();

                if (rs.next()) {
                    String name = rs.getString("name");
                    double price = rs.getDouble("price");
                    int stock = rs.getInt("quantity");

                    if (stock >= qtyToSell) {
                        double total = price * qtyToSell;

                        String insertSale = "INSERT INTO sales (product_id, quantity_sold, total_price) VALUES (?, ?, ?)";
                        PreparedStatement psSale = conn.prepareStatement(insertSale);
                        psSale.setInt(1, productId);
                        psSale.setInt(2, qtyToSell);
                        psSale.setDouble(3, total);
                        psSale.executeUpdate();

                        String updateStock = "UPDATE products SET quantity = quantity - ? WHERE product_id = ?";
                        PreparedStatement psUpdate = conn.prepareStatement(updateStock);
                        psUpdate.setInt(1, qtyToSell);
                        psUpdate.setInt(2, productId);
                        psUpdate.executeUpdate();

                        conn.commit();
                        JOptionPane.showMessageDialog(this, "Sale Complete!\n" +
                                "Product: " + name + "\nQty: " + qtyToSell + "\nTotal: Rs. " + total);
                        showProducts();
                    } else {
                        JOptionPane.showMessageDialog(this, "Not enough stock! Available: " + stock);
                        conn.rollback();
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "Product not found!");
                    conn.rollback();
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    // Show sales history
    private void showSalesHistory() {
        try {
            model.setRowCount(0);
            model.setColumnIdentifiers(new String[]{"ID", "Product", "Quantity", "Total"});

            String query = "SELECT s.sale_id, p.name, s.quantity_sold, s.total_price " +
                    "FROM sales s JOIN products p ON s.product_id = p.product_id " +
                    "ORDER BY s.sale_id DESC";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("sale_id"),
                        rs.getString("name"),
                        rs.getInt("quantity_sold"),
                        rs.getDouble("total_price")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new App().setVisible(true);
        });
    }
}
