package skillbarter;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Contact exchange, not a messaging service: sharing is explicit and scoped to one agreement. */
public final class ContactDialog extends JDialog {
    private final RequestDao dao;
    private final BarterRequest request;
    private final long studentId;
    private final JComboBox<SharedContact.Type> type=new JComboBox<>(SharedContact.Type.values());
    private final JTextField value=new JTextField();
    private final JTextField partnerValue=new JTextField();
    private final JLabel partnerType=new JLabel("Loading partner details...");
    private final JLabel status=new JLabel("Loading...");
    private final JButton save=Theme.button("Share / update",true), remove=Theme.button("Remove mine",false),
        refresh=Theme.button("Refresh",false), copy=Theme.button("Copy",false);
    private boolean mineExists, partnerExists;

    public ContactDialog(JFrame owner,RequestDao dao,Student student,BarterRequest request) {
        super(owner,"Connect with your learning partner",true);
        this.dao=dao; this.request=request; this.studentId=student.id();
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel page=new JPanel(); page.setLayout(new BoxLayout(page,BoxLayout.Y_AXIS));
        page.setBackground(Theme.BACKGROUND); page.setBorder(new EmptyBorder(24,24,24,24));
        String name=request.senderId()==studentId?request.receiverName():request.senderName();
        heading(page,"Connect with "+name,23);
        note(page,"Share only the contact detail you want this partner to use. Nothing is sent by email or SMS.");
        page.add(Box.createVerticalStrut(20)); heading(page,"Your contact details",18);
        note(page,"Choose email, phone or a meeting link. Sharing is optional.");
        type.setAlignmentX(Component.LEFT_ALIGNMENT); type.setMaximumSize(new Dimension(Integer.MAX_VALUE,36)); page.add(type);
        page.add(Box.createVerticalStrut(8)); value.setMaximumSize(new Dimension(Integer.MAX_VALUE,38));
        value.setAlignmentX(Component.LEFT_ALIGNMENT); value.getAccessibleContext().setAccessibleName("Your contact detail"); page.add(value);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT,0,10)); actions.setOpaque(false); actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(save); actions.add(Box.createHorizontalStrut(10)); actions.add(remove); page.add(actions);
        page.add(Box.createVerticalStrut(14)); heading(page,"Shared by your partner",18);
        partnerType.setAlignmentX(Component.LEFT_ALIGNMENT); page.add(partnerType); page.add(Box.createVerticalStrut(8));
        partnerValue.setEditable(false); partnerValue.setMaximumSize(new Dimension(Integer.MAX_VALUE,38));
        partnerValue.setAlignmentX(Component.LEFT_ALIGNMENT); partnerValue.getAccessibleContext().setAccessibleName("Partner contact detail"); page.add(partnerValue);
        JPanel bottom=new JPanel(new FlowLayout(FlowLayout.LEFT,0,10)); bottom.setOpaque(false); bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.add(copy); bottom.add(Box.createHorizontalStrut(10)); bottom.add(refresh); page.add(bottom);
        note(page,"Details are shared only for this accepted exchange. Remove yours here at any time. Use Refresh to see changes.");
        status.setAlignmentX(Component.LEFT_ALIGNMENT); status.setForeground(Theme.TEAL); page.add(status);
        setContentPane(page); setSize(650,620); setMinimumSize(new Dimension(600,600)); setLocationRelativeTo(owner);
        save.addActionListener(e->{
            SharedContact.Type selected=(SharedContact.Type)type.getSelectedItem();
            try { String clean=SharedContact.validate(selected,value.getText());
                run(()->dao.saveContact(request,studentId,selected,clean),"Your contact details are shared.");
            } catch(IllegalArgumentException ex) { JOptionPane.showMessageDialog(this,ex.getMessage()); }
        });
        remove.addActionListener(e->run(()->dao.removeContact(request,studentId),"Your contact details were removed."));
        refresh.addActionListener(e->run(()->{},"Details refreshed."));
        copy.addActionListener(e->{try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(partnerValue.getText()),null);
            status.setText("Partner's contact copied.");
        } catch(IllegalStateException ex) { status.setText("Clipboard is busy. Select the text and copy it manually."); }});
        run(()->{},"Ready to connect.");
    }
    private void heading(JPanel p,String text,int size) {
        JLabel l=new JLabel(text); l.setFont(new Font("Segoe UI",Font.BOLD,size)); l.setForeground(Theme.NAVY);
        l.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(l); p.add(Box.createVerticalStrut(8));
    }
    private void note(JPanel p,String text) {
        JTextArea a=new JTextArea(text); a.setFont(new Font("Segoe UI",Font.PLAIN,14));
        a.setForeground(Theme.MUTED); a.setOpaque(false); a.setEditable(false); a.setFocusable(false);
        a.setLineWrap(true); a.setWrapStyleWord(true); a.setRows(2); a.setAlignmentX(Component.LEFT_ALIGNMENT);
        a.setMaximumSize(new Dimension(Integer.MAX_VALUE,52)); p.add(a); p.add(Box.createVerticalStrut(8));
    }
    @FunctionalInterface private interface Action { void execute() throws Exception; }
    private void busy(boolean busy) {
        save.setEnabled(!busy); remove.setEnabled(!busy&&mineExists); refresh.setEnabled(!busy);
        copy.setEnabled(!busy&&partnerExists); type.setEnabled(!busy); value.setEnabled(!busy);
    }
    private void run(Action action,String success) {
        busy(true); status.setText("Please wait...");
        new SwingWorker<List<SharedContact>,Void>() {
            protected List<SharedContact> doInBackground() throws Exception {
                action.execute(); return dao.contacts(request,studentId);
            }
            protected void done() {
                if(!isDisplayable()) return;
                try {
                    List<SharedContact> contacts=get(); mineExists=false; partnerExists=false;
                    value.setText(""); partnerValue.setText(""); partnerType.setText("Your partner hasn't shared contact details yet.");
                    for(SharedContact c:contacts) {
                        if(c.studentId()==studentId) { mineExists=true; type.setSelectedItem(c.type()); value.setText(c.value()); }
                        else { partnerExists=true; partnerType.setText(c.type().toString()); partnerValue.setText(c.value()); }
                    }
                    status.setText(success); busy(false);
                } catch(Exception ex) {
                    Throwable cause=ex; while(cause.getCause()!=null) cause=cause.getCause();
                    status.setText("Could not load or save details. Please retry.");
                    // Keep data-sharing controls disabled after a failed authorization/load.
                    busy(true); refresh.setEnabled(true);
                    JOptionPane.showMessageDialog(ContactDialog.this,cause instanceof IllegalArgumentException?cause.getMessage():
                        "Could not access contact details. Check the database connection and try Refresh.");
                }
            }
        }.execute();
    }
}
