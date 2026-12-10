package skillbarter;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Shared palette and reusable Swing components. No HTML or CSS. */
public final class Theme {
 public static final Color BACKGROUND=new Color(0xFAFDFF), SKY=new Color(0xDFF1FC),
  NAVY=new Color(0x173654), TEAL=new Color(0x258B9A), MINT=new Color(0xE2F5EC),
  LILAC=new Color(0xEFE8FC), PEACH=new Color(0xFFF0E5), MUTED=new Color(0x536B80),
  BORDER=new Color(0xD9E7EF);
 public static void install() {
  UIManager.put("Label.font",new Font("Segoe UI",Font.PLAIN,15));
  UIManager.put("Button.font",new Font("Segoe UI",Font.BOLD,15));
  UIManager.put("TextField.font",new Font("Segoe UI",Font.PLAIN,16));
  UIManager.put("PasswordField.font",new Font("Segoe UI",Font.PLAIN,16));
  UIManager.put("ComboBox.font",new Font("Segoe UI",Font.PLAIN,15));
 }
 /** Keeps pages within the window width while allowing vertical scrolling. */
 public static class Stack extends JPanel implements Scrollable {
  public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
  public boolean getScrollableTracksViewportWidth(){return true;}
  public boolean getScrollableTracksViewportHeight(){return false;}
  public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction){return 20;}
  public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction){return Math.max(20,r.height-40);}
 }
 public static class Card extends JPanel {
  private final Color fill;
  public Card(Color fill) { this.fill=fill; setOpaque(false); setBorder(new EmptyBorder(20,20,20,20)); }
  @Override protected void paintComponent(Graphics g) {
   Graphics2D p=(Graphics2D)g.create();
   p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   p.setColor(fill); p.fillRoundRect(0,0,getWidth()-1,getHeight()-1,22,22);
   p.setColor(BORDER); p.drawRoundRect(0,0,getWidth()-1,getHeight()-1,22,22); p.dispose();
   super.paintComponent(g);
  }
 }
 public static JButton button(String text,boolean primary) {
  JButton b=new JButton(text) {
   @Override protected void paintComponent(Graphics g) {
    Graphics2D p=(Graphics2D)g.create();
    p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    Color fill=primary ? (getModel().isRollover()?TEAL:NAVY) : (getModel().isRollover()?SKY:Color.WHITE);
    if(!isEnabled()) fill=new Color(0xD9E0E5);
    p.setColor(fill); p.fillRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
    p.setColor(hasFocus()?TEAL:BORDER); p.setStroke(new BasicStroke(hasFocus()?2:1));
    p.drawRoundRect(1,1,getWidth()-3,getHeight()-3,14,14); p.dispose(); super.paintComponent(g);
   }
  };
  b.setFont(new Font("Segoe UI",Font.BOLD,15)); b.setForeground(primary?Color.WHITE:NAVY);
  b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
  b.setBorder(new EmptyBorder(12,18,12,18)); b.setAlignmentX(Component.LEFT_ALIGNMENT);
  b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b;
 }
 private Theme() {}
}
