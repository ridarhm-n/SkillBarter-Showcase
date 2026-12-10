package skillbarter;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Native Java2D exchange logo and a bundled illustration; no web frontend. */
public final class Branding {
    private static BufferedImage illustration;
    static {
        try {
            var resource=Branding.class.getResource("/students-learning.png");
            if(resource!=null) illustration=ImageIO.read(resource);
            else illustration=ImageIO.read(new java.io.File("assets/students-learning.png"));
        } catch(java.io.IOException ignored) { /* The application remains usable without artwork. */ }
    }
    public static JLabel wordmark() {
        JLabel mark=new JLabel("SkillBarter",new Icon() {
            public int getIconWidth(){return 32;} public int getIconHeight(){return 32;}
            public void paintIcon(Component c,Graphics g,int x,int y) {
                Graphics2D p=(Graphics2D)g.create(); p.translate(x,y);
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                p.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                p.setColor(Theme.TEAL); p.drawArc(4,4,24,24,30,145);
                p.drawLine(4,16,4,8); p.drawLine(4,16,12,14);
                p.setColor(Theme.NAVY); p.drawArc(4,4,24,24,210,145);
                p.drawLine(28,16,28,24); p.drawLine(28,16,20,18); p.dispose();
            }
        },SwingConstants.LEFT);
        mark.setFont(new Font("Segoe UI",Font.BOLD,22)); mark.setForeground(Theme.NAVY);
        mark.setAlignmentX(Component.LEFT_ALIGNMENT); return mark;
    }
    public static class Art extends JComponent {
        public Art(int size) {
            setPreferredSize(new Dimension(size,size)); setMaximumSize(new Dimension(size,size));
            setMinimumSize(new Dimension(0,0)); setAlignmentX(Component.LEFT_ALIGNMENT);
            getAccessibleContextSafe();
        }
        private void getAccessibleContextSafe() { setToolTipText("Students learning and sharing skills together"); }
        protected void paintComponent(Graphics g) {
            if(illustration==null) return;
            Graphics2D p=(Graphics2D)g.create();
            p.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int side=Math.min(getWidth(),getHeight());
            p.drawImage(illustration,(getWidth()-side)/2,(getHeight()-side)/2,side,side,null); p.dispose();
        }
    }
    public static JPanel hero() {
        Theme.Card hero=new Theme.Card(Color.WHITE); hero.setLayout(new BorderLayout(12,0));
        JPanel words=new JPanel(); words.setOpaque(false); words.setLayout(new BoxLayout(words,BoxLayout.Y_AXIS));
        for(String line:new String[]{"A little sharing.","A lot of learning.","Teach a skill. Discover a new one."}) {
            JLabel l=new JLabel(line); l.setForeground(Theme.NAVY);
            l.setFont(new Font("Segoe UI",line.startsWith("Teach")?Font.PLAIN:Font.BOLD,line.startsWith("Teach")?15:24));
            words.add(l); words.add(Box.createVerticalStrut(10));
        }
        hero.add(words,BorderLayout.CENTER); hero.add(new Art(160),BorderLayout.EAST);
        hero.setAlignmentX(Component.LEFT_ALIGNMENT); hero.setMaximumSize(new Dimension(Integer.MAX_VALUE,200)); return hero;
    }
    private Branding() {}
}
