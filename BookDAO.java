package com.boibondhu;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookDAO {
    public void add(int owner, String title, String author, String category, String type, double price) throws SQLException {
        update("INSERT INTO books(owner_id,title,author,category,listing_type,price) VALUES(?,?,?,?,?,?)",
                owner, title, author, category, type, price);
    }

    public List<Book> search(String keyword, String type) throws SQLException {
        String like = "%" + keyword + "%";
        return find("b.status='AVAILABLE' AND (b.title LIKE ? OR b.author LIKE ? OR b.category LIKE ?) "
                + "AND (?='ALL' OR b.listing_type=?)", like, like, like, type, type);
    }

    public List<Book> byOwner(int owner) throws SQLException {
        return find("b.owner_id=?", owner);
    }

    /** One book, available or not; null if it no longer exists. */
    public Book byId(int bookId) throws SQLException {
        List<Book> found = find("b.id=?", bookId);
        return found.isEmpty() ? null : found.get(0);
    }

    public void toggleStatus(int bookId, int owner) throws SQLException {
        update("UPDATE books SET status=IF(status='AVAILABLE','UNAVAILABLE','AVAILABLE') WHERE id=? AND owner_id=?", bookId, owner);
    }

    public void delete(int bookId, int owner) throws SQLException {
        update("DELETE FROM books WHERE id=? AND owner_id=?", bookId, owner);
    }

    /** Saves an interest once, never for your own book. Returns false if nothing was added. */
    public boolean addInterest(int bookId, int userId) throws SQLException {
        return update("INSERT INTO interests(book_id,user_id) SELECT b.id,? FROM books b WHERE b.id=? AND b.owner_id<>? "
                        + "AND NOT EXISTS (SELECT 1 FROM interests i WHERE i.book_id=? AND i.user_id=?)",
                userId, bookId, userId, bookId, userId) > 0;
    }

    public void removeInterest(int bookId, int userId) throws SQLException {
        update("DELETE FROM interests WHERE book_id=? AND user_id=?", bookId, userId);
    }

    /** Books this user is interested in: book id, title, reader, phone, email. */
    public List<Object[]> myInterests(int userId) throws SQLException {
        return rows("SELECT b.id,b.title,u.name,u.phone,u.email FROM interests i JOIN books b ON b.id=i.book_id "
                + "JOIN users u ON u.id=i.user_id WHERE i.user_id=? ORDER BY b.title", userId);
    }

    /** Readers interested in this owner's books: book id, title, reader, phone, email. */
    public List<Object[]> interestsFor(int owner) throws SQLException {
        return rows("SELECT b.id,b.title,u.name,u.phone,u.email FROM interests i JOIN books b ON b.id=i.book_id "
                + "JOIN users u ON u.id=i.user_id WHERE b.owner_id=? ORDER BY b.title", owner);
    }

    public void addRequest(int userId, String title, String author) throws SQLException {
        update("INSERT INTO book_requests(user_id,title,author) VALUES(?,?,?)", userId, title, author);
    }

    public List<Object[]> requests() throws SQLException {
        return rows("SELECT q.title,q.author,u.name,u.phone FROM book_requests q JOIN users u ON u.id=q.user_id ORDER BY q.id DESC");
    }

    private List<Book> find(String where, Object... args) throws SQLException {
        List<Book> list = new ArrayList<>();
        for (Object[] r : rows("SELECT b.id,b.owner_id,b.title,b.author,b.category,b.listing_type,b.price,b.status,u.name,u.area "
                + "FROM books b JOIN users u ON u.id=b.owner_id WHERE " + where + " ORDER BY b.id DESC", args)) {
            list.add(new Book(((Number) r[0]).intValue(), ((Number) r[1]).intValue(), (String) r[2], (String) r[3],
                    (String) r[4], (String) r[5], ((Number) r[6]).doubleValue(), (String) r[7], (String) r[8], (String) r[9]));
        }
        return list;
    }

    private int update(String sql, Object... args) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) s.setObject(i + 1, args[i]);
            return s.executeUpdate();
        }
    }

    private List<Object[]> rows(String sql, Object... args) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) s.setObject(i + 1, args[i]);
            try (ResultSet r = s.executeQuery()) {
                List<Object[]> out = new ArrayList<>();
                int n = r.getMetaData().getColumnCount();
                while (r.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1);
                    out.add(row);
                }
                return out;
            }
        }
    }
}