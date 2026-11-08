package com.oopay.receipt;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Same double ring, angle and colours as static/img/demo-seal.svg. */
public final class DemoSeal {
  private DemoSeal() {}

  public static BufferedImage image() {
    BufferedImage image = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = image.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.rotate(Math.toRadians(-12), 160, 160);
    g.setColor(new Color(2, 132, 199, 190));
    g.setStroke(new BasicStroke(4));
    g.drawOval(12, 12, 296, 296);
    g.setStroke(new BasicStroke(2));
    g.drawOval(26, 26, 268, 268);
    g.setFont(new Font("SansSerif", Font.BOLD, 19));
    center(g, "DEMO DOCUMENT", 91);
    g.setFont(new Font("SansSerif", Font.BOLD, 52));
    center(g, "DEMO", 177);
    g.setFont(new Font("SansSerif", Font.BOLD, 15));
    center(g, "NOT A REAL TRANSACTION", 226);
    g.dispose();
    return image;
  }

  private static void center(Graphics2D g, String s, int y) {
    g.drawString(s, (320 - g.getFontMetrics().stringWidth(s)) / 2, y);
  }
}
