package com.boibondhu;

import java.awt.*;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class Main {
    private static final Color GREEN = Store.INK;
    private static final Color BG = Color.WHITE;
    private static final Color RED = new Color(185, 28, 28);
    private final UserDAO users = new UserDAO();
    private final BookDAO books = new BookDAO();
    private final JFrame frame = new JFrame("BoiBondhu - Every Book Deserves Another Story");
    private final List<Runnable> refreshers = new ArrayList<>();
    private User me;
    private InterestsPanel interests;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); }
            catch (Exception ignored) { }
            UIManager.put("control", BG);
            UIManager.put("nimbusBase", new Color(150, 160, 170));
            UIManager.put("nimbusSelectionBackground", Store.CORAL);
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));
            new Main().start();
        });
    }

    private void start() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 750);
        frame.setMinimumSize(new Dimension(620, 600));
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setLocationRelativeTo(null);
        showLogin();
        frame.setVisible(true);
    }

    private void showLogin() {
        JTextField email = new JTextField(22);
        JPasswordField pass = new JPasswordField(22);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        for (Component c : new Component[]{header("BoiBondhu"), new JLabel("Email"), email, new JLabel("Password"), pass,
                button("Login", () -> {
                    me = users.login(email.getText().trim(), new String(pass.getPassword()));
                    if (me == null) message("Incorrect email or password"); else showHome();
                }),
                button("Create account", this::register)}) p.add(c, g);
        show(p);
    }

    private void register() throws SQLException {
        String[] v = form("Create account", "Name", "Email", "Phone", "Area (Sylhet)", "Password");
        if (v == null) return;
        users.register(v[0], v[1], v[2], v[3], v[4]);
        message("Account created. You can log in now.");
    }

    private void showHome() {
        refreshers.clear();
        interests = new InterestsPanel(me, books, this::details);
        Store.onInterest = interests::add;
        refreshers.add(interests::reload);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Home", homeTab(tabs));
        tabs.addTab("Browse Books", browseTab());
        tabs.addTab("My Books", myBooksTab());
        tabs.addTab("Interests", interests);
        tabs.addTab("Book Requests", listTab(books::requests, () -> {
            String[] v = form("Request a book", "Title", "Author");
            if (v != null) books.addRequest(me.id(), v[0], v[1]);
        }, "Title", "Author", "Requested by", "Phone"));
        tabs.addChangeListener(e -> refreshers.forEach(Runnable::run));
        tabs.addTab("My Profile", profileTab());
        tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override protected void paintTab(Graphics g, int placement, Rectangle[] rects, int index,
                                              Rectangle iconRect, Rectangle textRect) { }
            @Override protected int calculateTabAreaHeight(int placement, int runs, int height) { return 0; }
            @Override protected void paintContentBorder(Graphics g, int placement, int selected) { }
            @Override protected Insets getContentBorderInsets(int placement) { return new Insets(0, 0, 0, 0); }
        });
        JLabel logo = new JLabel("BoiBondhu");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 30));
        logo.setForeground(Store.CORAL);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 12));
        String[] links = {"HOME", "SHOP", "MY BOOKS", "INTERESTS", "REQUESTS"};
        List<JButton> buttons = new ArrayList<>();
        for (int i = 0; i < links.length; i++) {
            int index = i;
            JButton b = new JButton(links[i]);
            Store.pill(b, Color.WHITE, Store.INK);
            b.addActionListener(e -> tabs.setSelectedIndex(index));
            buttons.add(b);
            nav.add(b);
        }
        tabs.addChangeListener(e -> {
            for (int i = 0; i < buttons.size(); i++)
                buttons.get(i).setForeground(tabs.getSelectedIndex() == i ? Store.CORAL : Store.INK);
        });
        buttons.get(0).setForeground(Store.CORAL);
        JButton profile = new JButton(me.name(), UI.avatar(me, 34));
        Store.pill(profile, Color.WHITE, Store.INK);
        profile.addActionListener(e -> tabs.setSelectedIndex(5));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        right.add(profile);
        right.add(button("Logout", () -> { me = null; showLogin(); }));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(8, 40, 8, 30));
        bar.add(logo, BorderLayout.WEST);
        bar.add(nav);
        bar.add(right, BorderLayout.EAST);
        JButton menu = new JButton("Menu");
        Store.pill(menu, Color.WHITE, Store.CORAL);
        JPopupMenu popup = new JPopupMenu();
        for (int i = 0; i < links.length; i++) {
            int index = i;
            JMenuItem item = new JMenuItem(links[i]);
            item.addActionListener(e -> tabs.setSelectedIndex(index));
            popup.add(item);
        }
        menu.addActionListener(e -> popup.show(menu, 0, menu.getHeight()));
        right.add(menu, 0);
        bar.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                boolean narrow = bar.getWidth() < 1050;
                nav.setVisible(!narrow);
                menu.setVisible(narrow);
                profile.setText(narrow ? "" : me.name());
            }
        });
        JLabel strip = new JLabel("Every Book Deserves Another Story  \u2022  Sylhet", SwingConstants.CENTER);
        strip.setOpaque(true);
        strip.setBackground(Store.INK);
        strip.setForeground(Color.WHITE);
        strip.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        JPanel top = new JPanel(new BorderLayout());
        top.add(strip, BorderLayout.NORTH);
        top.add(bar);
        JPanel p = new JPanel(new BorderLayout());
        p.add(top, BorderLayout.NORTH);
        p.add(tabs);
        show(p);
    }

    private JPanel profileTab() {
        JLabel photo = new JLabel(UI.avatar(me, 180), SwingConstants.CENTER);
        JButton change = button("Upload photo", () -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                UI.savePhoto(chooser.getSelectedFile(), me.id());
                showHome();
            }
        });
        JPanel card = new JPanel(new GridLayout(0, 1, 0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(6, 0, 0, 0, new Color(124, 58, 237)),
                BorderFactory.createEmptyBorder(20, 50, 20, 50)));
        for (String line : new String[]{me.name(), "Email: " + me.email(), "Phone: " + me.phone(), "Area: " + me.area()}) {
            JLabel l = new JLabel(line, SwingConstants.CENTER);
            l.setFont(new Font("Segoe UI", card.getComponentCount() == 0 ? Font.BOLD : Font.PLAIN,
                    card.getComponentCount() == 0 ? 26 : 16));
            card.add(l);
        }
        card.add(change);
        JPanel column = new JPanel(new BorderLayout(0, 18));
        column.add(photo, BorderLayout.NORTH);
        column.add(card);
        JPanel p = new JPanel(new GridBagLayout());
        p.add(column);
        return p;
    }

    private JComponent homeTab(JTabbedPane tabs) {
        Store.Page page = new Store.Page();
        Action load = () -> Store.fill(page, books::search, this::details,
                () -> tabs.setSelectedIndex(1), e -> message(e.getMessage()));
        refreshers.add(() -> safe(load));
        safe(load);
        return scroll(page);
    }

    private JScrollPane scroll(JComponent page) {
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }

    private void details(Book b) {
        Object[] options = {"I'm interested", "Close"};
        String text = b.title() + "\nAuthor: " + b.author() + "\nType: " + b.type()
                + (b.type().equals("SELL") ? "\nPrice: " + (int) b.price() + " BDT" : "")
                + "\nOwner: " + b.owner() + "\nArea: " + b.area();
        int choice = JOptionPane.showOptionDialog(frame, text, "Book details", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
        if (choice == 0) interests.add(b);
    }

    private JComponent browseTab() {
        Store.Page page = new Store.Page();
        Runnable load = Store.catalog(page, books::search, this::details, e -> message(e.getMessage()));
        refreshers.add(load);
        load.run();
        return scroll(page);
    }

    private JPanel myBooksTab() {
        DefaultTableModel m = model("ID", "Title", "Author", "Type", "Price (BDT)", "Status");
        JTable t = new JTable(m);
        Action load = () -> {
            m.setRowCount(0);
            for (Book b : books.byOwner(me.id()))
                m.addRow(new Object[]{b.id(), b.title(), b.author(), b.type(), b.price(), b.status()});
        };
        JButton add = button("Add book", () -> { addBook(); load.run(); });
        JButton toggle = button("Change availability", () -> { books.toggleStatus(selected(t), me.id()); load.run(); });
        JButton delete = button("Delete", () -> {
            int id = selected(t);
            if (JOptionPane.showConfirmDialog(frame, "Delete this book?", "Confirm", JOptionPane.YES_NO_OPTION) == 0) {
                books.delete(id, me.id());
                load.run();
            }
        });
        JButton cover = button("Upload cover", () -> {
            int id = selected(t);
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                Store.saveCover(chooser.getSelectedFile(), id);
                message("Cover saved");
            }
        });
        return page(new JPanel(), t, load, add, cover, toggle, delete);
    }

    private void addBook() throws SQLException {
        String[] v = form("Add book", "Title", "Author", "Category", "Type (SELL/DONATE/EXCHANGE/LEND)", "Price (only for SELL)");
        if (v == null) return;
        String type = v[3].toUpperCase();
        if (!List.of("SELL", "DONATE", "EXCHANGE", "LEND").contains(type))
            throw new IllegalArgumentException("Type must be SELL, DONATE, EXCHANGE or LEND");
        double price = type.equals("SELL") ? Double.parseDouble(v[4]) : 0;
        if (price < 0) throw new IllegalArgumentException("Price cannot be negative");
        books.add(me.id(), v[0], v[1], v[2], type, price);
    }

    private interface Action { void run() throws Exception; }
    private interface Source { List<Object[]> get() throws SQLException; }

    private JPanel listTab(Source source, Action onAdd, String... columns) {
        DefaultTableModel m = model(columns);
        Action load = () -> {
            m.setRowCount(0);
            source.get().forEach(m::addRow);
        };
        JButton[] actions = onAdd == null ? new JButton[0]
                : new JButton[]{button("Request a book", () -> { onAdd.run(); load.run(); })};
        return page(new JPanel(), new JTable(m), load, actions);
    }

    private JPanel page(JPanel top, JTable table, Action load, JButton... actions) {
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel bottom = new JPanel();
        for (JButton b : actions) bottom.add(b);
        JPanel p = new JPanel(new BorderLayout());
        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(table));
        p.add(bottom, BorderLayout.SOUTH);
        refreshers.add(() -> safe(load));
        safe(load);
        return p;
    }

    private DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private int selected(JTable t) {
        if (t.getSelectedRow() < 0) throw new IllegalArgumentException("Please select a row first");
        return (int) ((Number) t.getValueAt(t.getSelectedRow(), 0)).intValue();
    }

    private String[] form(String title, String... labels) {
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        JTextField[] fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
            fields[i] = labels[i].equals("Password") ? new JPasswordField(24) : new JTextField(24);
            p.add(fields[i]);
        }
        if (JOptionPane.showConfirmDialog(frame, p, title, JOptionPane.OK_CANCEL_OPTION) != 0) return null;
        String[] out = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            out[i] = fields[i] instanceof JPasswordField secret
                    ? new String(secret.getPassword()) : fields[i].getText().trim();
            if (out[i].isEmpty() && !labels[i].startsWith("Price") && !labels[i].equals("Author"))
                throw new IllegalArgumentException(labels[i] + " is required");
        }
        return out;
    }

    private JLabel header(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 26));
        l.setForeground(Store.CORAL);
        l.setBorder(BorderFactory.createEmptyBorder(14, 40, 14, 40));
        return l;
    }

    private JButton button(String text, Action action) {
        JButton b = new JButton(text);
        Store.pill(b, text.equals("Delete") ? RED : Store.CORAL, Color.WHITE);
        b.addActionListener(e -> safe(action));
        return b;
    }

    private void safe(Action action) {
        try { action.run(); }
        catch (SQLIntegrityConstraintViolationException e) { message("This already exists (email or interest)"); }
        catch (NumberFormatException e) { message("Price must be a number"); }
        catch (Exception e) { e.printStackTrace(); message(e.getMessage()); }
    }

    private void message(String text) { JOptionPane.showMessageDialog(frame, text); }

    private void show(JPanel p) {
        frame.setContentPane(p);
        frame.revalidate();
        frame.repaint();
    }
}
