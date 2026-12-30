package com.boibondhu;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Gradient cards and profile pictures. */
public class UI {
    public static JButton card(String title, String subtitle, Color from, Color to) {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, getModel().isRollover() ? to : from, getWidth(), getHeight(), to));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                g2.drawString(title, 22, getHeight() / 2);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                g2.drawString(subtitle, 22, getHeight() / 2 + 28);
                g2.dispose();
            }
        };
        b.setPreferredSize(new Dimension(250, 160));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static File photoFile(int userId) {
        return new File("photos", userId + ".png");
    }

    public static void savePhoto(File source, int userId) throws IOException {
        BufferedImage image = ImageIO.read(source);
        if (image == null) throw new IOException("Please select a JPG or PNG image");
        int size = Math.min(image.getWidth(), image.getHeight());
        BufferedImage square = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = square.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image.getSubimage((image.getWidth() - size) / 2, (image.getHeight() - size) / 2, size, size),
                0, 0, 300, 300, null);
        g.dispose();
        new File("photos").mkdirs();
        ImageIO.write(square, "png", photoFile(userId));
    }

    /** Round photo, or the first letter of the name if there is no photo. */
    public static Icon avatar(User user, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new Ellipse2D.Float(0, 0, size, size));
        BufferedImage photo = null;
        try {
            if (photoFile(user.id()).exists()) photo = ImageIO.read(photoFile(user.id()));
        } catch (IOException ignored) { }
        if (photo != null) {
            g.drawImage(photo, 0, 0, size, size, null);
        } else {
            g.setColor(new Color(245, 158, 11));
            g.fillRect(0, 0, size, size);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
            String letter = user.name().substring(0, 1).toUpperCase();
            FontMetrics f = g.getFontMetrics();
            g.drawString(letter, (size - f.stringWidth(letter)) / 2, (size - f.getHeight()) / 2 + f.getAscent());
        }
        g.dispose();
        return new ImageIcon(out);
    }
}