import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class burgerapp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ShopController controller = new ShopController();
            controller.seedSampleData();
            MainFrame frame = new MainFrame(controller);
            frame.setVisible(true);
        });
    }
}

class Order {
    enum Status { PREPARING, DELIVERED, CANCELLED }

    private static final double BURGER_PRICE = 500.0;

    private final String orderId;
    private final String customerId;
    private final String customerName;
    private int quantity;
    private Status status;

    Order(String orderId, String customerId, String customerName, int quantity, Status status) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.quantity = quantity;
        this.status = status;
    }

    String getOrderId() { return orderId; }
    String getCustomerId() { return customerId; }
    String getCustomerName() { return customerName; }
    int getQuantity() { return quantity; }
    void setQuantity(int quantity) { this.quantity = quantity; }
    Status getStatus() { return status; }
    void setStatus(Status status) { this.status = status; }
    double getTotal() { return quantity * BURGER_PRICE; }
}

class Customer {
    private final String customerId;
    private final String name;

    Customer(String customerId, String name) {
        this.customerId = customerId;
        this.name = name;
    }

    String getCustomerId() { return customerId; }
    String getName() { return name; }
}

class ShopController {

    private final List<Order> orders = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();

    private int orderSeq = 0;
    private int customerSeq = 0;

    private String nextOrderId() {
        orderSeq++;
        return String.format("O%03d", orderSeq);
    }

    private String nextCustomerId() {
        customerSeq++;
        return String.format("C%03d", customerSeq);
    }

    private Customer resolveCustomer(String name) {
        for (Customer c : customers) {
            if (c.getName().equalsIgnoreCase(name.trim())) return c;
        }
        Customer c = new Customer(nextCustomerId(), name.trim());
        customers.add(c);
        return c;
    }

    Order placeOrder(String customerName, int quantity) {
        if (customerName == null || customerName.trim().isEmpty())
            throw new IllegalArgumentException("Customer name cannot be empty.");
        if (quantity <= 0)
            throw new IllegalArgumentException("Burger quantity must be greater than 0.");

        Customer customer = resolveCustomer(customerName);
        Order order = new Order(nextOrderId(), customer.getCustomerId(), customer.getName(),
                quantity, Order.Status.PREPARING);
        orders.add(order);
        return order;
    }

    Order findOrder(String orderId) {
        for (Order o : orders) {
            if (o.getOrderId().equalsIgnoreCase(orderId)) return o;
        }
        return null;
    }

    Customer findCustomer(String customerId) {
        for (Customer c : customers) {
            if (c.getCustomerId().equalsIgnoreCase(customerId)) return c;
        }
        return null;
    }

    List<Order> ordersForCustomer(String customerId) {
        List<Order> result = new ArrayList<>();
        for (Order o : orders) {
            if (o.getCustomerId().equalsIgnoreCase(customerId)) result.add(o);
        }
        return result;
    }

    List<Order> ordersByStatus(Order.Status status) {
        List<Order> result = new ArrayList<>();
        for (Order o : orders) {
            if (o.getStatus() == status) result.add(o);
        }
        return result;
    }

    List<Map.Entry<Customer, Double>> bestCustomers() {
        Map<Customer, Double> totals = new LinkedHashMap<>();
        for (Customer c : customers) {
            double sum = 0;
            for (Order o : ordersForCustomer(c.getCustomerId())) sum += o.getTotal();
            totals.put(c, sum);
        }
        List<Map.Entry<Customer, Double>> list = new ArrayList<>(totals.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return list;
    }

    void updateQuantity(String orderId, int newQuantity) {
        Order o = findOrder(orderId);
        if (o == null) throw new IllegalArgumentException("Order not found.");
        if (o.getStatus() != Order.Status.PREPARING)
            throw new IllegalStateException("Only orders that are still PREPARING can be updated.");
        if (newQuantity <= 0)
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        o.setQuantity(newQuantity);
    }

    void updateStatus(String orderId, Order.Status newStatus) {
        Order o = findOrder(orderId);
        if (o == null) throw new IllegalArgumentException("Order not found.");
        if (o.getStatus() != Order.Status.PREPARING)
            throw new IllegalStateException("Only orders that are still PREPARING can be updated.");
        o.setStatus(newStatus);
    }
    
    void seedSampleData() {
        Order o1 = placeOrder("Saman Kumara", 5);
        updateStatus(o1.getOrderId(), Order.Status.DELIVERED);
        Order o2 = placeOrder("Sugath Pathirana", 3);
        updateStatus(o2.getOrderId(), Order.Status.CANCELLED);
        placeOrder("Nimal Pushpakumara", 70);
    }
}

class UiUtils {
    static final Color HEADER_RED = new Color(224, 80, 71);
    static final Color BG = new Color(236, 236, 236);

    static JButton createButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(HEADER_RED);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setPreferredSize(new Dimension(200, 40));
        return b;
    }

    static JLabel createHeader(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(HEADER_RED);
        label.setForeground(Color.WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 24));
        label.setPreferredSize(new Dimension(0, 60));
        return label;
    }
}

class MainFrame extends JFrame {

    static final String HOME = "HOME";
    static final String PLACE_ORDER = "PLACE_ORDER";
    static final String SEARCH_MENU = "SEARCH_MENU";
    static final String BEST_CUSTOMER = "BEST_CUSTOMER";
    static final String SEARCH_ORDER = "SEARCH_ORDER";
    static final String SEARCH_CUSTOMER = "SEARCH_CUSTOMER";
    static final String VIEW_ORDERS_MENU = "VIEW_ORDERS_MENU";
    static final String ORDERS_LIST = "ORDERS_LIST";
    static final String UPDATE_ORDER = "UPDATE_ORDER";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel container = new JPanel(cardLayout);
    private final ShopController controller;
    private final OrdersListPanel ordersListPanel;

    MainFrame(ShopController controller) {
        super("iHungry Burger Shop Management System");
        this.controller = controller;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 520);
        setLocationRelativeTo(null);
        setResizable(false);

        ordersListPanel = new OrdersListPanel(this);

        container.add(new HomePanel(this), HOME);
        container.add(new PlaceOrderPanel(this, controller), PLACE_ORDER);
        container.add(new SearchMenuPanel(this), SEARCH_MENU);
        container.add(new BestCustomerPanel(this, controller), BEST_CUSTOMER);
        container.add(new SearchOrderPanel(this, controller), SEARCH_ORDER);
        container.add(new SearchCustomerPanel(this, controller), SEARCH_CUSTOMER);
        container.add(new ViewOrdersMenuPanel(this), VIEW_ORDERS_MENU);
        container.add(ordersListPanel, ORDERS_LIST);
        container.add(new UpdateOrderPanel(this, controller), UPDATE_ORDER);

        add(container);
        showCard(HOME);
    }

    void showCard(String name) {
        cardLayout.show(container, name);
    }

    void showOrdersByStatus(Order.Status status) {
        ordersListPanel.loadOrders(status);
        showCard(ORDERS_LIST);
    }

    ShopController getController() {
        return controller;
    }
}

class HomePanel extends JPanel {

    HomePanel(MainFrame frame) {
        setLayout(new GridLayout(1, 2));

        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Color.WHITE);
        JLabel title = new JLabel("Welcome to Burgers", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(230, 160, 30));
        left.add(title, BorderLayout.NORTH);
        JLabel icon = new JLabel("\uD83C\uDF54", SwingConstants.CENTER);
        icon.setFont(new Font("SansSerif", Font.PLAIN, 100));
        left.add(icon, BorderLayout.CENTER);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(UiUtils.BG);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;

        JButton placeOrder = UiUtils.createButton("Place Order");
        JButton search = UiUtils.createButton("Search");
        JButton viewOrders = UiUtils.createButton("View Orders");
        JButton updateOrder = UiUtils.createButton("Update Order Details");
        JButton exit = UiUtils.createButton("Exit");

        placeOrder.addActionListener(e -> frame.showCard(MainFrame.PLACE_ORDER));
        search.addActionListener(e -> frame.showCard(MainFrame.SEARCH_MENU));
        viewOrders.addActionListener(e -> frame.showCard(MainFrame.VIEW_ORDERS_MENU));
        updateOrder.addActionListener(e -> frame.showCard(MainFrame.UPDATE_ORDER));
        exit.addActionListener(e -> System.exit(0));

        gbc.gridy = 0; right.add(placeOrder, gbc);
        gbc.gridy = 1; right.add(search, gbc);
        gbc.gridy = 2; right.add(viewOrders, gbc);
        gbc.gridy = 3; right.add(updateOrder, gbc);
        gbc.gridy = 4; right.add(exit, gbc);

        add(left);
        add(right);
    }
}

class PlaceOrderPanel extends JPanel {

    private final JTextField nameField = new JTextField(15);
    private final JTextField qtyField = new JTextField(15);
    private final JLabel orderIdValue = new JLabel("(generated on Place Order)");
    private final JLabel totalValue = new JLabel("0.00");

    PlaceOrderPanel(MainFrame frame, ShopController controller) {
        setLayout(new BorderLayout());
        add(UiUtils.createHeader("Place Order"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Order Id:"), gbc);
        gbc.gridx = 1; form.add(orderIdValue, gbc);

        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("Customer Name:"), gbc);
        gbc.gridx = 1; form.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; form.add(new JLabel("Burger QTY:"), gbc);
        gbc.gridx = 1; form.add(qtyField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("Order Status:"), gbc);
        gbc.gridx = 1; form.add(new JLabel("Pending.."), gbc);

        gbc.gridx = 0; gbc.gridy = 4; form.add(new JLabel("NET Total:"), gbc);
        gbc.gridx = 1; form.add(totalValue, gbc);

        JButton place = UiUtils.createButton("Place Order");
        JButton back = UiUtils.createButton("Back to Home");
        JButton cancel = UiUtils.createButton("Cancel");

        place.addActionListener(e -> {
            try {
                int qty = Integer.parseInt(qtyField.getText().trim());
                Order order = controller.placeOrder(nameField.getText(), qty);
                orderIdValue.setText(order.getOrderId() + "   (Customer Id: " + order.getCustomerId() + ")");
                totalValue.setText(String.format("%.2f", order.getTotal()));
                JOptionPane.showMessageDialog(this, "Order placed successfully under " + order.getOrderId());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Burger quantity must be a whole number.",
                        "Invalid input", JOptionPane.ERROR_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        back.addActionListener(e -> {
            resetForm();
            frame.showCard(MainFrame.HOME);
        });

        cancel.addActionListener(e -> resetForm());

        JPanel buttons = new JPanel();
        buttons.add(place);
        buttons.add(back);
        buttons.add(cancel);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void resetForm() {
        nameField.setText("");
        qtyField.setText("");
        orderIdValue.setText("(generated on Place Order)");
        totalValue.setText("0.00");
    }
}

class SearchMenuPanel extends JPanel {
    SearchMenuPanel(MainFrame frame) {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JButton bestCustomer = UiUtils.createButton("Search Best Customer");
        JButton searchOrder = UiUtils.createButton("Search Order");
        JButton searchCustomer = UiUtils.createButton("Search Customer");
        JButton back = UiUtils.createButton("Back to Home");

        bestCustomer.addActionListener(e -> frame.showCard(MainFrame.BEST_CUSTOMER));
        searchOrder.addActionListener(e -> frame.showCard(MainFrame.SEARCH_ORDER));
        searchCustomer.addActionListener(e -> frame.showCard(MainFrame.SEARCH_CUSTOMER));
        back.addActionListener(e -> frame.showCard(MainFrame.HOME));

        gbc.gridy = 0; add(bestCustomer, gbc);
        gbc.gridy = 1; add(searchOrder, gbc);
        gbc.gridy = 2; add(searchCustomer, gbc);
        gbc.gridy = 3; add(back, gbc);
    }
}

class BestCustomerPanel extends JPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Customer ID", "Name", "Total"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    BestCustomerPanel(MainFrame frame, ShopController controller) {
        setLayout(new BorderLayout());
        add(UiUtils.createHeader("Search Best Customers"), BorderLayout.NORTH);

        JTable table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton back = UiUtils.createButton("Back");
        back.addActionListener(e -> frame.showCard(MainFrame.SEARCH_MENU));
        JPanel south = new JPanel();
        south.add(back);
        add(south, BorderLayout.SOUTH);

        // Refresh the table every time this panel becomes visible, so it never
        // shows stale data from before the last order was placed.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                refresh(controller);
            }
        });
    }

    private void refresh(ShopController controller) {
        model.setRowCount(0);
        List<Map.Entry<Customer, Double>> best = controller.bestCustomers();
        for (Map.Entry<Customer, Double> entry : best) {
            model.addRow(new Object[]{
                    entry.getKey().getCustomerId(),
                    entry.getKey().getName(),
                    String.format("%.2f", entry.getValue())
            });
        }
    }
}

class SearchOrderPanel extends JPanel {

    private final JTextField orderIdField = new JTextField(10);
    private final JLabel customerIdValue = new JLabel("-");
    private final JLabel nameValue = new JLabel("-");
    private final JLabel qtyValue = new JLabel("-");
    private final JLabel totalValue = new JLabel("-");
    private final JLabel statusValue = new JLabel("-");

    SearchOrderPanel(MainFrame frame, ShopController controller) {
        setLayout(new BorderLayout());
        add(UiUtils.createHeader("Search Order Details"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Enter OrderID:"), gbc);
        gbc.gridx = 1; form.add(orderIdField, gbc);
        JButton search = UiUtils.createButton("Search");
        gbc.gridx = 2; form.add(search, gbc);

        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("Customer ID:"), gbc);
        gbc.gridx = 1; form.add(customerIdValue, gbc);
        gbc.gridx = 0; gbc.gridy = 2; form.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; form.add(nameValue, gbc);
        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("QTY:"), gbc);
        gbc.gridx = 1; form.add(qtyValue, gbc);
        gbc.gridx = 0; gbc.gridy = 4; form.add(new JLabel("Total:"), gbc);
        gbc.gridx = 1; form.add(totalValue, gbc);
        gbc.gridx = 0; gbc.gridy = 5; form.add(new JLabel("Order Status:"), gbc);
        gbc.gridx = 1; form.add(statusValue, gbc);

        search.addActionListener(e -> {
            Order o = controller.findOrder(orderIdField.getText().trim());
            if (o == null) {
                JOptionPane.showMessageDialog(this, "No order found with that Order ID.",
                        "Not found", JOptionPane.WARNING_MESSAGE);
                clear();
                return;
            }
            customerIdValue.setText(o.getCustomerId());
            nameValue.setText(o.getCustomerName());
            qtyValue.setText(String.valueOf(o.getQuantity()));
            totalValue.setText(String.format("%.2f", o.getTotal()));
            statusValue.setText(o.getStatus().toString());
        });

        JButton back = UiUtils.createButton("Back");
        back.addActionListener(e -> {
            clear();
            frame.showCard(MainFrame.SEARCH_MENU);
        });

        add(form, BorderLayout.CENTER);
        JPanel south = new JPanel();
        south.add(back);
        add(south, BorderLayout.SOUTH);
    }

    private void clear() {
        customerIdValue.setText("-");
        nameValue.setText("-");
        qtyValue.setText("-");
        totalValue.setText("-");
        statusValue.setText("-");
    }
}

class SearchCustomerPanel extends JPanel {

    private final JTextField customerIdField = new JTextField(10);
    private final JLabel nameValue = new JLabel("-");
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Order Id", "Order QTY", "Total"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    SearchCustomerPanel(MainFrame frame, ShopController controller) {
        setLayout(new BorderLayout());

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(UiUtils.createHeader("Search Customer"), BorderLayout.NORTH);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchRow.setBackground(Color.WHITE);
        searchRow.add(new JLabel("Enter Customer Id:"));
        searchRow.add(customerIdField);
        JButton search = UiUtils.createButton("Search");
        searchRow.add(search);
        searchRow.add(new JLabel("   Name:"));
        searchRow.add(nameValue);
        topContainer.add(searchRow, BorderLayout.SOUTH);

        JTable table = new JTable(model);

        search.addActionListener(e -> {
            Customer c = controller.findCustomer(customerIdField.getText().trim());
            if (c == null) {
                JOptionPane.showMessageDialog(this, "No customer found with that Customer ID.",
                        "Not found", JOptionPane.WARNING_MESSAGE);
                nameValue.setText("-");
                model.setRowCount(0);
                return;
            }
            nameValue.setText(c.getName());
            model.setRowCount(0);
            List<Order> orders = controller.ordersForCustomer(c.getCustomerId());
            for (Order o : orders) {
                model.addRow(new Object[]{o.getOrderId(), o.getQuantity(), String.format("%.2f", o.getTotal())});
            }
        });

        JButton back = UiUtils.createButton("Back");
        back.addActionListener(e -> frame.showCard(MainFrame.SEARCH_MENU));
        JPanel south = new JPanel();
        south.add(back);

        add(topContainer, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }
}

class ViewOrdersMenuPanel extends JPanel {
    ViewOrdersMenuPanel(MainFrame frame) {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JButton delivered = UiUtils.createButton("Delivered Orders");
        JButton processing = UiUtils.createButton("Processing Orders");
        JButton cancelled = UiUtils.createButton("Cancelled Orders");
        JButton back = UiUtils.createButton("Back to Home");

        delivered.addActionListener(e -> frame.showOrdersByStatus(Order.Status.DELIVERED));
        processing.addActionListener(e -> frame.showOrdersByStatus(Order.Status.PREPARING));
        cancelled.addActionListener(e -> frame.showOrdersByStatus(Order.Status.CANCELLED));
        back.addActionListener(e -> frame.showCard(MainFrame.HOME));

        gbc.gridy = 0; add(delivered, gbc);
        gbc.gridy = 1; add(processing, gbc);
        gbc.gridy = 2; add(cancelled, gbc);
        gbc.gridy = 3; add(back, gbc);
    }
}

class OrdersListPanel extends JPanel {

    private final JLabel header = new JLabel("", SwingConstants.CENTER);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Order Id", "Customer Id", "Name", "Order QTY", "Total"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final MainFrame frame;

    OrdersListPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());

        header.setOpaque(true);
        header.setBackground(UiUtils.HEADER_RED);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("SansSerif", Font.BOLD, 24));
        header.setPreferredSize(new Dimension(0, 60));
        add(header, BorderLayout.NORTH);

        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);

        JButton back = UiUtils.createButton("Back");
        back.addActionListener(e -> frame.showCard(MainFrame.VIEW_ORDERS_MENU));
        JPanel south = new JPanel();
        south.add(back);
        add(south, BorderLayout.SOUTH);
    }

    void loadOrders(Order.Status status) {
        String title;
        switch (status) {
            case DELIVERED:
                title = "Delivered Orders";
                break;
            case PREPARING:
                title = "Processing Orders";
                break;
            case CANCELLED:
                title = "Cancelled Orders";
                break;
            default:
                title = "Orders";
        }
        header.setText(title);

        model.setRowCount(0);
        List<Order> orders = frame.getController().ordersByStatus(status);
        for (Order o : orders) {
            model.addRow(new Object[]{
                    o.getOrderId(), o.getCustomerId(), o.getCustomerName(),
                    o.getQuantity(), String.format("%.2f", o.getTotal())
            });
        }
    }
}

class UpdateOrderPanel extends JPanel {

    private final JTextField orderIdField = new JTextField(10);
    private final JComboBox<Order.Status> statusBox = new JComboBox<>(Order.Status.values());
    private final JLabel customerIdValue = new JLabel("-");
    private final JLabel nameValue = new JLabel("-");
    private final JTextField qtyField = new JTextField(10);
    private final JLabel totalValue = new JLabel("-");
    private final JLabel warningLabel = new JLabel(" ");

    private Order currentOrder;

    UpdateOrderPanel(MainFrame frame, ShopController controller) {
        setLayout(new BorderLayout());
        add(UiUtils.createHeader("Update Order"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Enter Order Id:"), gbc);
        gbc.gridx = 1; form.add(orderIdField, gbc);
        JButton search = UiUtils.createButton("Search");
        gbc.gridx = 2; form.add(search, gbc);

        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("Order Status:"), gbc);
        gbc.gridx = 1; form.add(statusBox, gbc);

        gbc.gridx = 0; gbc.gridy = 2; form.add(new JLabel("Customer Id:"), gbc);
        gbc.gridx = 1; form.add(customerIdValue, gbc);

        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; form.add(nameValue, gbc);

        gbc.gridx = 0; gbc.gridy = 4; form.add(new JLabel("Order QTY:"), gbc);
        gbc.gridx = 1; form.add(qtyField, gbc);

        gbc.gridx = 0; gbc.gridy = 5; form.add(new JLabel("Total:"), gbc);
        gbc.gridx = 1; form.add(totalValue, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 3;
        warningLabel.setForeground(Color.RED);
        form.add(warningLabel, gbc);

        search.addActionListener(e -> {
            currentOrder = controller.findOrder(orderIdField.getText().trim());
            if (currentOrder == null) {
                JOptionPane.showMessageDialog(this, "No order found with that Order ID.",
                        "Not found", JOptionPane.WARNING_MESSAGE);
                clear();
                return;
            }
            populate(currentOrder);
        });

        JButton update = UiUtils.createButton("Update Order");
        JButton back = UiUtils.createButton("Back");

        update.addActionListener(e -> {
            if (currentOrder == null) {
                JOptionPane.showMessageDialog(this, "Search for an order first.");
                return;
            }
            if (currentOrder.getStatus() != Order.Status.PREPARING) {
                JOptionPane.showMessageDialog(this,
                        "This order has already been " + currentOrder.getStatus() + ". It cannot be updated.",
                        "Update not allowed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                int newQty = Integer.parseInt(qtyField.getText().trim());
                if (newQty != currentOrder.getQuantity()) {
                    controller.updateQuantity(currentOrder.getOrderId(), newQty);
                }
                Order.Status newStatus = (Order.Status) statusBox.getSelectedItem();
                if (newStatus != currentOrder.getStatus()) {
                    controller.updateStatus(currentOrder.getOrderId(), newStatus);
                }
                populate(currentOrder);
                JOptionPane.showMessageDialog(this, "Order updated successfully.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Quantity must be a whole number.",
                        "Invalid input", JOptionPane.ERROR_MESSAGE);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        back.addActionListener(e -> {
            clear();
            frame.showCard(MainFrame.HOME);
        });

        JPanel buttons = new JPanel();
        buttons.add(update);
        buttons.add(back);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void populate(Order o) {
        statusBox.setSelectedItem(o.getStatus());
        customerIdValue.setText(o.getCustomerId());
        nameValue.setText(o.getCustomerName());
        qtyField.setText(String.valueOf(o.getQuantity()));
        totalValue.setText(String.format("%.2f", o.getTotal()));

        boolean editable = o.getStatus() == Order.Status.PREPARING;
        warningLabel.setText(editable ? " " :
                "This order has been " + o.getStatus() + ". Sorry, you cannot update this order.");
        qtyField.setEditable(editable);
        statusBox.setEnabled(editable);
    }

    private void clear() {
        currentOrder = null;
        customerIdValue.setText("-");
        nameValue.setText("-");
        qtyField.setText("");
        totalValue.setText("-");
        warningLabel.setText(" ");
        qtyField.setEditable(true);
        statusBox.setEnabled(true);
    }
}
