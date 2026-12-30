package com.boibondhu;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserDAO {
    public void register(String name, String email, String phone, String area, String password) throws SQLException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String stored = Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(hash(password, salt));
        String sql = "INSERT INTO users(name,email,phone,area,password_hash) VALUES(?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            String[] v = {name, email, phone, area, stored};
            for (int i = 0; i < v.length; i++) s.setString(i + 1, v[i]);
            s.executeUpdate();
        }
    }

    /** Returns null if email or password is wrong. */
    public User login(String email, String password) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT * FROM users WHERE email=?")) {
            s.setString(1, email);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return null;
                String[] parts = r.getString("password_hash").split(":");
                byte[] salt = Base64.getDecoder().decode(parts[0]);
                if (!MessageDigest.isEqual(hash(password, salt), Base64.getDecoder().decode(parts[1]))) return null;
                return new User(r.getInt("id"), r.getString("name"), email, r.getString("phone"), r.getString("area"));
            }
        }
    }

    private static byte[] hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
