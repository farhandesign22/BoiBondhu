package com.boibondhu;

import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** The Interests page: books I want, and readers who want my books. */
public class InterestsPanel extends JTabbedPane {
    private interface Source { List<Object[]> get() throws SQLException; }
    private interface Task { void run() throws SQLException; }

    private final User me;
    private final BookDAO books;
    private final Consumer<Book> details;
    private final DefaultTableModel mine = model(), received = model();

    public InterestsPanel(User me, BookDAO books, Consumer<Book> details) {
        this.me = me;
        this.books = books;
        this.details = details;
        addTab("My Interests", view(mine, "You have no interests yet. Use Add to Interests on any book.", true));
        addTab("Interested in My Books", view(received, "No one has shown interest in your books yet.", false));
        addChangeListener(e -> reload());
        reload();
    }

    public void add(Book b) {
        if (b.ownerId() == me.id()) { message("This is your own book."); return; }
        run(() -> {
            boolean added = books.addInterest(b.id(), me.id());
            message(added ? "Added to your interests. The owner can now see your contact details."
                    : "This book is already in your interests.");
            reload();
        });
    }

    public void reload() {
        run(() -> {
            fill(mine, () -> books.myInterests(me.id()));
            fill(received, () -> books.interestsFor(me.id()));
        });
    }

    private void fill(DefaultTableModel m, Source source) throws SQLException {
        List<Object[]> rows = source.get();
        m.setRowCount(0);
        rows.forEach(m::addRow);
    }

    private JPanel view(DefaultTableModel m, String empty, boolean removable) {
        JTable table = new JTable(m) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    g.setColor(Color.GRAY);
                    g.drawString(empty, 20, 30);
                }
            }
        };
        table.removeColumn(table.getColumnModel().getColumn(0));   // book id stays in the model only
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel buttons = new JPanel();
        buttons.add(button("View Details", () -> {
            int id = selected(table);
            if (id < 0) return;
            Book b = books.byId(id);
            if (b == null) message("This book is no longer listed.");
            else details.accept(b);
        }));
        if (removable) buttons.add(button("Remove Interest", () -> {
            int id = selected(table);
            if (id < 0 || JOptionPane.showConfirmDialog(this, "Remove this interest?", "Confirm",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            books.removeInterest(id, me.id());
            reload();
        }));
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(table));
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    private int selected(JTable t) {
        if (t.getSelectedRow() >= 0) return ((Number) t.getModel().getValueAt(t.getSelectedRow(), 0)).intValue();
        message("Please select a row first.");
        return -1;
    }

    private JButton button(String text, Task task) {
        JButton b = new JButton(text);
        Store.pill(b, Store.CORAL, Color.WHITE);
        b.addActionListener(e -> run(task));
        return b;
    }

    private void run(Task task) {
        try { task.run(); }
        catch (SQLException e) {
            e.printStackTrace();
            message("Could not reach the database. Check that it is running.\n" + e.getMessage());
        }
    }

    private void message(String text) { JOptionPane.showMessageDialog(this, text); }

    private static DefaultTableModel model() {
        return new DefaultTableModel(new String[]{"ID", "Book Title", "Reader Name", "Phone Number", "Email Address"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }
}