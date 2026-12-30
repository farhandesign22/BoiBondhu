package com.boibondhu;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Design of the Home and Shop pages: theme, hero, feature cards, book grid and footer. */
public class Store {
    public static final Color CORAL = new Color(224, 93, 102);
    public static final Color INK = new Color(36, 39, 44);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color BLUSH = new Color(253, 242, 243);
    private static final Color LINE = new Color(238, 225, 227);
    private static final Color[] COVERS = {new Color(67, 97, 150), new Color(166, 75, 82),
            new Color(58, 125, 104), new Color(176, 122, 62), new Color(112, 88, 150)};
    /** Shared side margin; matches the left edge of the logo in the navigation bar. */
    private static final int M = 40;
    private static final String[] CATEGORIES = {"All", "Literature", "Economics", "Science", "Other"};

    private static final String[][] SOCIAL = {{"Facebook", ""}, {"Instagram", ""}, {"GitHub", ""}};

    /** Set by Main after login; runs when Add to Interests is clicked. */
    public static Consumer<Book> onInterest;

    public interface Finder { List<Book> find(String keyword, String type) throws SQLException; }

    /** Fits the page to the window width. */
    public static class Page extends JPanel implements Scrollable {
        public Page() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(Color.WHITE);
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Responsive grid with equal cells: the number of columns follows the width. */
    private static class Grid extends JPanel {
        private static final int GAP = 20;
        private final int minWidth, cellHeight, maxColumns;
        Grid(int minWidth, int cellHeight, int maxColumns) {
            this.minWidth = minWidth;
            this.cellHeight = cellHeight;
            this.maxColumns = maxColumns;
            setOpaque(false);
            setAlignmentX(0);
        }
        private int columns() {
            int width = getWidth() > 0 ? getWidth() - 2 * M : 900;
            int fit = Math.max(1, Math.min(maxColumns, (width + GAP) / (minWidth + GAP)));
            return maxColumns == 4 && fit == 3 ? 2 : fit;   // avoid a 3 + 1 feature row
        }
        @Override public Dimension getPreferredSize() {
            int rows = (getComponentCount() + columns() - 1) / columns();
            return new Dimension(minWidth + 2 * M, rows == 0 ? 0 : rows * (cellHeight + GAP) + 4);
        }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        @Override public void doLayout() {
            int cols = columns();
            int width = (getWidth() - 2 * M - GAP * (cols - 1)) / cols;
            for (int i = 0; i < getComponentCount(); i++)
                getComponent(i).setBounds(M + i % cols * (width + GAP), 12 + i / cols * (cellHeight + GAP), width, cellHeight);
        }
        @Override public void setBounds(int x, int y, int w, int h) {
            boolean resized = w != getWidth();
            super.setBounds(x, y, w, h);
            if (resized) SwingUtilities.invokeLater(this::revalidate);
        }
    }

    /** A row of filter chips that wraps onto new lines in narrow windows. */
    private static class Chips extends JPanel {
        Chips() {
            super(new FlowLayout(FlowLayout.LEFT, 8, 6));
            setOpaque(false);
            setAlignmentX(0);
            setBorder(BorderFactory.createEmptyBorder(4, M - 8, 0, M - 8));
        }
        @Override public Dimension getPreferredSize() {
            Insets in = getInsets();
            int limit = (getWidth() > 0 ? getWidth() : 900) - in.left - in.right - 8;
            int x = 0, rows = 1, height = 0;
            for (Component c : getComponents()) {
                Dimension d = c.getPreferredSize();
                if (x > 0 && x + d.width + 8 > limit) { rows++; x = 0; }
                x += d.width + 8;
                height = Math.max(height, d.height);
            }
            return new Dimension(200, rows * (height + 6) + 6 + in.top + in.bottom);
        }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        @Override public void setBounds(int x, int y, int w, int h) {
            boolean resized = w != getWidth();
            super.setBounds(x, y, w, h);
            if (resized) SwingUtilities.invokeLater(this::revalidate);
        }
    }

    /** Smooth 0..1 value that follows the mouse, for hover effects. */
    private static float[] hover(JComponent c) {
        float[] level = {0};
        boolean[] inside = {false};
        javax.swing.Timer timer = new javax.swing.Timer(15, null);
        timer.addActionListener(e -> {
            level[0] = Math.max(0, Math.min(1, level[0] + (inside[0] ? 0.12f : -0.12f)));
            c.repaint();
            if (level[0] == (inside[0] ? 1 : 0)) timer.stop();
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { inside[0] = true; timer.start(); }
            @Override public void mouseExited(MouseEvent e) {
                inside[0] = c.isShowing() && c.getMousePosition(true) != null;
                timer.start();
            }
        };
        c.addMouseListener(mouse);
        for (Component child : c.getComponents()) child.addMouseListener(mouse);
        return level;
    }

    private static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return g2;
    }

    /** Flat rounded button with a soft hover transition. */
    public static void pill(AbstractButton b, Color background, Color text) {
        float[] level = hover(b);
        Color over = background.equals(Color.WHITE) ? BLUSH : background.darker();
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = smooth(g);
                float t = level[0];
                g2.setColor(new Color((int) (background.getRed() * (1 - t) + over.getRed() * t),
                        (int) (background.getGreen() * (1 - t) + over.getGreen() * t),
                        (int) (background.getBlue() * (1 - t) + over.getBlue() * t)));
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), c.getHeight(), c.getHeight());
                g2.dispose();
                super.paint(g, c);
            }
        });
        b.setForeground(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static JLabel text(String value, int style, int size, Color color) {
        JLabel l = new JLabel(value);
        l.setFont(new Font("Segoe UI", style, size));
        l.setForeground(color);
        l.setAlignmentX(0);
        return l;
    }

    private static JLabel section(String title, int size, Color color) {
        JLabel l = text(title, size > 20 ? Font.BOLD : Font.PLAIN, size, color);
        l.setBorder(BorderFactory.createEmptyBorder(8, M, 8, M));
        return l;
    }

    private static Component gap(int height) {
        JComponent c = (JComponent) Box.createRigidArea(new Dimension(0, height));
        c.setAlignmentX(0);
        return c;
    }

    private static JComponent hero(Runnable shop) {
        JButton button = new JButton("Explore Books");
        pill(button, CORAL, Color.WHITE);
        button.setBounds(M, 240, 170, 44);
        button.addActionListener(e -> shop.run());
        JPanel p = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setPaint(new GradientPaint(0, 0, new Color(222, 243, 242), getWidth(), getHeight(), new Color(250, 223, 230)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                int size = getWidth() < 700 ? 32 : 46;
                g2.setColor(INK);
                g2.setFont(new Font("Segoe UI", Font.BOLD, size));
                g2.drawString("Every Book Deserves", M, 108);
                g2.drawString("Another Story", M, 108 + size + 10);
                g2.setColor(MUTED);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 17));
                g2.drawString("Sell, donate, exchange and lend books in Sylhet.", M, 208);
                if (getWidth() > 800) {
                    int centre = Math.max(640, getWidth() * 7 / 10);
                    g2.setColor(new Color(255, 255, 255, 130));
                    g2.fillOval(centre - 145, getHeight() / 2 - 145, 290, 290);
                    int[] widths = {230, 205, 220, 180}, shift = {0, 14, -10, 6};
                    for (int i = 0; i < 4; i++) {   // stack of books, centred in the circle
                        int y = 213 - i * 40, left = centre - widths[i] / 2 + shift[i];
                        g2.setColor(COVERS[i]);
                        g2.fillRoundRect(left, y, widths[i], 37, 10, 10);
                        g2.setColor(new Color(255, 251, 240));
                        g2.fillRect(left + widths[i] - 30, y + 5, 30, 27);
                        g2.setColor(new Color(255, 255, 255, 170));
                        g2.fillRect(left + 22, y + 7, 5, 23);
                    }
                    g2.setColor(new Color(36, 39, 44, 30));
                    g2.fillOval(centre - 140, 252, 280, 10);
                }
                g2.dispose();
            }
        };
        p.add(button);
        p.setPreferredSize(new Dimension(500, 340));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        p.setAlignmentX(0);
        return p;
    }

    private static Icon icon(int kind) {
        return new Icon() {
            public int getIconWidth() { return 44; }
            public int getIconHeight() { return 44; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.translate(x, y);
                g2.setColor(BLUSH);
                g2.fillOval(0, 0, 44, 44);
                g2.setColor(CORAL);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (kind == 0) {
                    g2.drawPolygon(new int[]{12, 24, 34, 22}, new int[]{12, 12, 22, 34}, 4);
                    g2.fillOval(17, 16, 4, 4);
                } else if (kind == 1) {
                    g2.drawPolyline(new int[]{12, 32, 26}, new int[]{18, 18, 12}, 3);
                    g2.drawPolyline(new int[]{32, 12, 18}, new int[]{26, 26, 32}, 3);
                } else if (kind == 2) {
                    g2.drawOval(12, 12, 15, 15);
                    g2.drawLine(25, 25, 33, 33);
                } else {
                    g2.drawOval(14, 10, 16, 16);
                    g2.drawPolyline(new int[]{15, 22, 29}, new int[]{23, 35, 23}, 3);
                    g2.fillOval(19, 15, 6, 6);
                }
                g2.dispose();
            }
        };
    }

    private static JPanel rounded() {
        JPanel card = new JPanel() {
            private float[] level;
            @Override public void addNotify() {
                super.addNotify();
                if (level == null) level = hover(this);
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                float t = level == null ? 0 : level[0];
                int lift = Math.round(t * 4);
                for (int i = 4; i > 0; i--) {
                    g2.setColor(new Color(90, 30, 40, 3 + Math.round(t * 6)));
                    g2.fillRoundRect(4 - i, 8 - i, getWidth() - 8 + i * 2, getHeight() - 14 + i * 2, 20 + i, 20 + i);
                }
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(1, 5 - lift, getWidth() - 3, getHeight() - 8, 20, 20);
                g2.setColor(t > 0.5f ? new Color(233, 180, 185) : LINE);
                g2.drawRoundRect(1, 5 - lift, getWidth() - 3, getHeight() - 8, 20, 20);
                g2.dispose();
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 14, 18));
        return card;
    }

    /** Makes a feature card open one of the main pages. */
    private static void opensTab(JComponent card, int index) {
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                JTabbedPane tabs = (JTabbedPane) SwingUtilities.getAncestorOfClass(JTabbedPane.class, card);
                if (tabs != null && SwingUtilities.isLeftMouseButton(e) && card.contains(e.getPoint()))
                    tabs.setSelectedIndex(index);
            }
        });
    }

    private static JComponent features() {
        String[][] items = {{"Sell & Donate", "Give old books a new reader."}, {"Exchange & Lend", "Share books and save money."},
                {"Book Requests", "Ask for a title you cannot find."}, {"Local Handover", "Meet readers in Sylhet."}};
        Grid grid = new Grid(230, 146, 4);
        for (int i = 0; i < items.length; i++) {
            JPanel card = rounded();
            card.add(new JLabel(icon(i)));
            card.add(gap(14));
            card.add(text(items[i][0], Font.BOLD, 17, INK));
            card.add(gap(6));
            card.add(text(items[i][1], Font.PLAIN, 13, MUTED));
            opensTab(card, new int[]{2, 1, 4, 3}[i]);   // My Books, Shop, Requests, Interests
            grid.add(card);
        }
        return grid;
    }

    private static JComponent bookGrid(List<Book> books, Consumer<Book> more) {
        Grid grid = new Grid(220, 412, 8);
        for (Book b : books) {
            JPanel card = rounded();
            JButton button = new JButton("View Details");
            pill(button, CORAL, Color.WHITE);
            button.addActionListener(e -> more.accept(b));
            JButton interest = new JButton("Add to Interests");
            pill(interest, BLUSH, INK);
            interest.addActionListener(e -> { if (onInterest != null) onInterest.accept(b); });
            card.setToolTipText(b.title() + " by " + b.author());
            String price = b.type().equals("SELL") ? (int) b.price() + " BDT" : b.type();
            for (JComponent c : new JComponent[]{new JLabel(cover(b)), text(b.category(), Font.PLAIN, 12, MUTED),
                    text(b.title(), Font.BOLD, 16, INK), text("by " + b.author(), Font.PLAIN, 13, MUTED),
                    text(price, Font.BOLD, 15, CORAL), button, interest}) {
                c.setAlignmentX(0.5f);
                card.add(c);
                card.add(Box.createVerticalStrut(6));
            }
            grid.add(card);
        }
        return grid;
    }

    /** Rounded search box with a magnifier icon and a clear button. */
    private static class SearchBox extends JPanel {
        private final JTextField field = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(MUTED);
                    g2.setFont(getFont());
                    g2.drawString("Search by title, author or category", 2,
                            (getHeight() + g2.getFontMetrics().getAscent()) / 2 - 2);
                    g2.dispose();
                }
            }
        };

        SearchBox(Runnable onChange) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 8));
            field.setUI(new javax.swing.plaf.basic.BasicTextFieldUI());
            field.setBorder(null);
            field.setOpaque(false);
            field.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            JButton clear = new JButton("Clear");
            pill(clear, BLUSH, INK);
            clear.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
            clear.setVisible(false);
            javax.swing.Timer typing = new javax.swing.Timer(300, e -> onChange.run());
            typing.setRepeats(false);
            field.addActionListener(e -> { typing.stop(); onChange.run(); });
            clear.addActionListener(e -> {
                field.setText("");
                typing.stop();
                onChange.run();
                field.requestFocusInWindow();
            });
            field.getDocument().addDocumentListener(new DocumentListener() {
                private void changed() { clear.setVisible(!field.getText().isEmpty()); typing.restart(); repaint(); }
                public void insertUpdate(DocumentEvent e) { changed(); }
                public void removeUpdate(DocumentEvent e) { changed(); }
                public void changedUpdate(DocumentEvent e) { }
            });
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
            add(new JLabel(new Icon() {
                public int getIconWidth() { return 20; }
                public int getIconHeight() { return 20; }
                public void paintIcon(Component c, Graphics g, int x, int y) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(CORAL);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawOval(x + 2, y + 2, 11, 11);
                    g2.drawLine(x + 12, y + 12, x + 18, y + 18);
                    g2.dispose();
                }
            }), BorderLayout.WEST);
            add(field);
            add(clear, BorderLayout.EAST);
        }

        String query() { return field.getText().trim(); }

        @Override public Dimension getPreferredSize() { return new Dimension(520, 48); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 46, 46);
            g2.setColor(field.hasFocus() ? CORAL : new Color(233, 180, 185));
            g2.setStroke(new BasicStroke(field.hasFocus() ? 2f : 1.5f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 46, 46);
            g2.dispose();
        }
    }

    private static JPanel row(JComponent... parts) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.setAlignmentX(0);
        p.setBorder(BorderFactory.createEmptyBorder(4, M, 4, M));
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) p.add(Box.createHorizontalStrut(12));
            p.add(parts[i]);
        }
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    /** Fills the chips: the standard categories plus any others present in the real data. */
    private static void chips(Chips chips, List<Book> all, String selected, Consumer<String> pick) {
        Set<String> names = new LinkedHashSet<>(Arrays.asList(CATEGORIES));
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        seen.addAll(names);
        for (Book b : all) if (seen.add(b.category().trim())) names.add(b.category().trim());
        chips.removeAll();
        for (String name : names) {
            if (name.isEmpty()) continue;
            JButton chip = new JButton(name);
            boolean on = name.equalsIgnoreCase(selected);
            pill(chip, on ? CORAL : BLUSH, on ? Color.WHITE : INK);
            chip.addActionListener(e -> pick.accept(name));
            chips.add(chip);
        }
    }

    private static List<Book> inCategory(List<Book> books, String category) {
        List<Book> out = new ArrayList<>();
        for (Book b : books)
            if (category.equals("All") || b.category().trim().equalsIgnoreCase(category)) out.add(b);
        return out;
    }

    private static JComponent footer() {
        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        links.setOpaque(false);
        links.setAlignmentX(0);
        String[][] pages = {
                {"About", "BoiBondhu helps readers in Sylhet sell, donate, exchange and lend books."},
                {"Contact", "Project team (SWE, 8th batch):\nOrpita Das Jui\nShreya Kanu\nFarhan Hawlader"},
                {"Privacy Policy", "We store your name, email, phone, area and a hashed password.\n"
                        + "Your phone and email are shown to an owner when you are interested in their book.\n"
                        + "Your name and phone are shown with your book requests.\n"
                        + "Your name and area are shown with your book listings."}};
        for (String[] item : pages) {
            JButton b = new JButton(item[0]);
            pill(b, INK, Color.WHITE);
            b.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 28));
            b.addActionListener(e -> JOptionPane.showMessageDialog(b, item[1], item[0], JOptionPane.PLAIN_MESSAGE));
            links.add(b);
        }
        for (String[] item : SOCIAL) {
            if (item[1].isEmpty()) continue;
            JButton b = new JButton(item[0]);
            pill(b, INK, new Color(247, 150, 157));
            b.addActionListener(e -> {
                try { Desktop.getDesktop().browse(java.net.URI.create(item[1])); }
                catch (IOException ex) { JOptionPane.showMessageDialog(b, ex.getMessage()); }
            });
            links.add(b);
        }
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(INK);
        p.setBorder(BorderFactory.createEmptyBorder(32, M, 24, M));
        p.add(text("BoiBondhu", Font.BOLD, 22, new Color(247, 150, 157)));
        p.add(gap(6));
        p.add(text("Every Book Deserves Another Story", Font.PLAIN, 14, Color.WHITE));
        p.add(gap(14));
        p.add(links);
        p.add(gap(14));
        JSeparator line = new JSeparator();
        line.setForeground(new Color(70, 74, 82));
        line.setBackground(INK);
        line.setAlignmentX(0);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        p.add(line);
        p.add(gap(14));
        p.add(text("Sylhet, Bangladesh", Font.PLAIN, 12, new Color(180, 184, 190)));
        p.setAlignmentX(0);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    public static void fill(Page page, Finder finder, Consumer<Book> more, Runnable shop, Consumer<Exception> onError) {
        page.removeAll();
        page.add(hero(shop));
        page.add(gap(20));
        page.add(features());
        page.add(gap(16));
        JLabel heading = section("Latest Books", 26, INK);
        Chips chips = new Chips();
        Page results = new Page();
        results.setAlignmentX(0);
        String[] category = {"All"};
        SearchBox[] search = new SearchBox[1];
        Runnable[] load = new Runnable[1];
        load[0] = () -> {
            try {
                String keyword = search[0].query();
                List<Book> found = inCategory(finder.find(keyword, "ALL"), category[0]);
                boolean filtered = !keyword.isEmpty() || !category[0].equals("All");
                heading.setText(keyword.isEmpty() ? "Latest Books" : "Search results");
                chips(chips, finder.find("", "ALL"), category[0], name -> { category[0] = name; load[0].run(); });
                results.removeAll();
                if (found.isEmpty()) results.add(section(filtered ? "No books match. Try another search or choose All."
                        : "No books yet. Add the first one from My Books.", 15, MUTED));
                results.add(bookGrid(found.subList(0, Math.min(8, found.size())), more));
                page.revalidate();
                page.repaint();
            } catch (SQLException e) {
                onError.accept(e);
            }
        };
        search[0] = new SearchBox(() -> load[0].run());
        page.add(heading);
        page.add(row(search[0]));
        page.add(chips);
        page.add(results);
        page.add(gap(32));
        page.add(footer());
        load[0].run();
    }

    /** Builds the Shop page and returns the action that reloads it. */
    public static Runnable catalog(Page page, Finder finder, Consumer<Book> more, Consumer<Exception> onError) {
        Runnable[] load = new Runnable[1];
        SearchBox search = new SearchBox(() -> load[0].run());
        JComboBox<String> type = new JComboBox<>(new String[]{"ALL", "SELL", "DONATE", "EXCHANGE", "LEND"});
        type.setPreferredSize(new Dimension(140, 40));
        Chips chips = new Chips();
        Page results = new Page();
        String[] category = {"All"};
        load[0] = () -> {
            try {
                List<Book> found = inCategory(finder.find(search.query(), (String) type.getSelectedItem()), category[0]);
                chips(chips, finder.find("", "ALL"), category[0], name -> { category[0] = name; load[0].run(); });
                results.removeAll();
                if (found.isEmpty()) results.add(section("No books match. Try another search or choose All.", 15, MUTED));
                results.add(bookGrid(found, more));
                page.revalidate();
                page.repaint();
            } catch (SQLException e) {
                onError.accept(e);
            }
        };
        type.addActionListener(e -> load[0].run());
        results.setAlignmentX(0);
        page.add(gap(20));
        page.add(section("Browse books", 26, INK));
        page.add(row(search, type));
        page.add(chips);
        page.add(results);
        page.add(Box.createVerticalGlue());
        return load[0];
    }

    private static Icon cover(Book b) {
        BufferedImage out = new BufferedImage(130, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(out.getGraphics());
        BufferedImage photo = null;
        try {
            File file = new File("covers", b.id() + ".png");
            if (file.exists()) photo = ImageIO.read(file);
        } catch (IOException ignored) { }
        if (photo != null) {
            g.drawImage(photo, 0, 0, 130, 180, null);
        } else {
            g.setColor(COVERS[b.id() % COVERS.length]);
            g.fillRect(0, 0, 130, 180);
            g.setColor(Color.WHITE);
            g.drawRect(8, 8, 113, 163);
            g.setFont(new Font("Segoe UI", Font.BOLD, 15));
            int y = 52;
            for (String word : b.title().split(" ")) {
                g.drawString(word, 18, y);
                y += 21;
            }
        }
        g.dispose();
        return new ImageIcon(out);
    }

    public static void saveCover(File source, int bookId) throws IOException {
        BufferedImage image = ImageIO.read(source);
        if (image == null) throw new IOException("Please select a JPG or PNG image");
        BufferedImage out = new BufferedImage(260, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(out.getGraphics());
        g.drawImage(image, 0, 0, 260, 360, null);
        g.dispose();
        new File("covers").mkdirs();
        ImageIO.write(out, "png", new File("covers", bookId + ".png"));
    }
}