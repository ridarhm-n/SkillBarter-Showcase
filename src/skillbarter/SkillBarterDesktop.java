package skillbarter;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Screens and button actions. Database calls run in background workers. */
public final class SkillBarterDesktop {
 private static final Color BACKGROUND=Theme.BACKGROUND, SKY=Theme.SKY, INK=Theme.NAVY;
 private final JFrame window=new JFrame("SkillBarter - Student skill exchange");
 private final StudentDao students=new StudentDao();
 
 private final SkillDao skills;
 private final RequestDao requests;
 private long pageVersion;
 public SkillBarterDesktop() { this(new SkillDao()); }
 SkillBarterDesktop(SkillDao skills) { this(skills, new RequestDao()); }
 SkillBarterDesktop(SkillDao skills, RequestDao requests) { this.skills=skills; this.requests=requests; }
 public static void main(String[] args) {
  SwingUtilities.invokeLater(() -> {
   Theme.install();
   new SkillBarterDesktop().start();
  });
 }
 private void start() {
  window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); window.setSize(1180,820);
  window.setMinimumSize(new Dimension(1000,700)); window.setLocationRelativeTo(null);
  showLogin(); window.setVisible(true);
 }
 private JPanel column(Color color) {
  JPanel p=new Theme.Stack(); p.setBackground(color); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); return p;
 }
 private JLabel label(String text,int size,boolean bold) {
  JLabel l=new JLabel(text); l.setForeground(INK); l.setFont(new Font("Segoe UI",bold?Font.BOLD:Font.PLAIN,size));
  l.setAlignmentX(Component.LEFT_ALIGNMENT); l.setMaximumSize(new Dimension(Integer.MAX_VALUE,l.getPreferredSize().height+2)); return l;
 }
 private JButton button(String text,boolean primary) { return Theme.button(text,primary); }
 private void field(JPanel p,String title,JComponent input) {
  p.add(Box.createVerticalStrut(14)); JLabel l=label(title,14,true); l.setLabelFor(input); p.add(l);
  p.add(Box.createVerticalStrut(5)); input.setAlignmentX(Component.LEFT_ALIGNMENT);
  input.setMaximumSize(new Dimension(Integer.MAX_VALUE,38)); input.setPreferredSize(new Dimension(360,38)); p.add(input);
 }
 private JPanel authPage(String title,String subtitle) {
  JPanel outer=new JPanel(new BorderLayout(32,0)); outer.setBackground(BACKGROUND); outer.setBorder(new EmptyBorder(28,28,28,28));
  JPanel brand=column(SKY); brand.setBorder(new EmptyBorder(40,28,40,28)); brand.setPreferredSize(new Dimension(300,400));
  brand.add(Branding.wordmark()); brand.add(Box.createVerticalStrut(40));
  brand.add(label("Teach what you know.",21,true)); brand.add(Box.createVerticalStrut(10));
  brand.add(label("Learn something new.",21,true)); brand.add(Box.createVerticalStrut(24));
  brand.add(label("Your skill is your currency.",15,false));
  brand.add(Box.createVerticalStrut(24)); brand.add(new Branding.Art(240)); outer.add(brand,BorderLayout.WEST);
  JPanel form=column(BACKGROUND); form.setBorder(new EmptyBorder(16,12,20,12)); form.add(label(title,29,true));
  form.add(Box.createVerticalStrut(8)); form.add(label(subtitle,14,false));
  JScrollPane scroll=new JScrollPane(form); scroll.setBorder(null); scroll.getViewport().setBackground(BACKGROUND); scroll.setBackground(BACKGROUND); outer.add(scroll,BorderLayout.CENTER); setPage(outer); return form;
 }
 private void setPage(JPanel page) {
  pageVersion++; window.getRootPane().setDefaultButton(null); window.setContentPane(page); window.revalidate(); window.repaint();
 }
 private void showLogin() {
  JPanel form=authPage("Welcome back","Sign in with your student account.");
  JTextField email=new JTextField(); JPasswordField password=new JPasswordField();
  field(form,"Email",email); field(form,"Password",password);
  JButton submit=button("Sign in",true),register=button("Create an account",false);
  form.add(Box.createVerticalStrut(25)); form.add(submit); form.add(Box.createVerticalStrut(12)); form.add(register);
  register.addActionListener(e -> showRegistration());
  submit.addActionListener(e -> {
   String address=email.getText(); char[] secret=password.getPassword();
   if(address.isBlank() || secret.length==0) { Arrays.fill(secret,'\0'); message("Enter your email and password."); return; }
   submit.setEnabled(false); register.setEnabled(false);
   new SwingWorker<Student,Void>() {
    protected Student doInBackground() throws Exception {
     try { return students.login(address,secret); } finally { Arrays.fill(secret,'\0'); }
    }
    protected void done() {
     submit.setEnabled(true); register.setEnabled(true); password.setText("");
     try { Student s=get(); if(s==null) message("Email or password is incorrect."); else showDashboard(s); }
     catch(Exception ex) { report(ex); }
    }
   }.execute();
  });
  window.getRootPane().setDefaultButton(submit);
 }
 private void showRegistration() {
  JPanel form=authPage("Join SkillBarter","Create an account to exchange skills with students.");
  JTextField name=new JTextField(),email=new JTextField(),department=new JTextField();
  JComboBox<Integer> year=new JComboBox<>(new Integer[]{1,2,3,4,5,6}); JPasswordField password=new JPasswordField();
  field(form,"Full name",name); field(form,"Email",email); field(form,"Department",department);
  field(form,"Year of study",year); field(form,"Password (8-64 characters)",password);
  JButton submit=button("Create account",true),back=button("Back to sign in",false);
  form.add(Box.createVerticalStrut(20)); form.add(submit); form.add(Box.createVerticalStrut(12)); form.add(back);
  back.addActionListener(e -> showLogin());
  submit.addActionListener(e -> {
   String n=name.getText().strip(),em=email.getText().strip(),dep=department.getText().strip();
   int y=(Integer)year.getSelectedItem(); char[] secret=password.getPassword();
   if(n.isBlank() || n.length()>100 || dep.isBlank() || dep.length()>100 || em.length()>254 ||
      !em.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || secret.length<8 || secret.length>64) {
    Arrays.fill(secret,'\0'); message("Enter a name and department (up to 100 characters), a valid email, and an 8-64 character password."); return;
   }
   submit.setEnabled(false); back.setEnabled(false);
   new SwingWorker<Void,Void>() {
    protected Void doInBackground() throws Exception {
     try { students.register(n,em,dep,y,secret); return null; } finally { Arrays.fill(secret,'\0'); }
    }
    protected void done() {
     submit.setEnabled(true); back.setEnabled(true); password.setText("");
     try { get(); message("Account created! You can now sign in."); showLogin(); } catch(Exception ex) { report(ex); }
    }
   }.execute();
  });
  window.getRootPane().setDefaultButton(submit);
 }
 private void showDashboard(Student student) { showStudentPage(student,false); }
 private void showSkills(Student student) { showStudentPage(student,true); }

 /** Every signed-in screen shares the same navigation. */
 private JPanel studentPage(Student student,String active,String title,String subtitle) {
  JPanel page=new JPanel(new BorderLayout(22,0)); page.setBackground(BACKGROUND);
  JPanel sidebar=column(SKY); sidebar.setPreferredSize(new Dimension(205,500));
  sidebar.setBorder(new EmptyBorder(26,18,26,18)); sidebar.add(Branding.wordmark());
  sidebar.add(Box.createVerticalStrut(10)); sidebar.add(label("Learn. Share. Grow.",14,false));
  sidebar.add(Box.createVerticalStrut(30));
  String[] names={"Dashboard","My Skills","Find Matches","Requests"};
  Runnable[] actions={()->showDashboard(student),()->showSkills(student),()->showMatches(student),()->showRequests(student)};
  for(int i=0;i<names.length;i++) {
   JButton nav=button(names[i],names[i].equals(active)); Runnable action=actions[i];
   nav.addActionListener(e->action.run()); sidebar.add(nav); sidebar.add(Box.createVerticalStrut(12));
  }
  sidebar.add(Box.createVerticalGlue()); JButton logout=button("Sign out",false);
  logout.addActionListener(e->showLogin()); sidebar.add(logout); page.add(sidebar,BorderLayout.WEST);
  JPanel content=column(BACKGROUND); content.setBorder(new EmptyBorder(26,0,26,24));
  content.add(label(title,26,true)); content.add(Box.createVerticalStrut(8));
  content.add(paragraph(subtitle)); content.add(Box.createVerticalStrut(20));
  JScrollPane scroll=new JScrollPane(content); scroll.setBorder(null);
  scroll.getVerticalScrollBar().setUnitIncrement(20); page.add(scroll,BorderLayout.CENTER);
  setPage(page); return content;
 }
 private JTextArea paragraph(String text) {
  JTextArea area=new JTextArea(text); area.setEditable(false); area.setFocusable(false); area.setOpaque(false);
  area.setLineWrap(true); area.setWrapStyleWord(true); area.setForeground(INK);
  area.setFont(new Font("Segoe UI",Font.PLAIN,15)); area.setAlignmentX(Component.LEFT_ALIGNMENT);
  area.setMaximumSize(new Dimension(Integer.MAX_VALUE,54)); return area;
 }
 private void showStudentPage(Student student,boolean editing) {
  JPanel content=studentPage(student,editing?"My Skills":"Dashboard",
    editing?"My skills":"Hey "+student.name()+", ready to learn?",
    editing?"Choose your skills and tell others your current level.":"Your next learning partner starts with a shared skill.");
  if(!editing) { content.add(Branding.hero()); content.add(Box.createVerticalStrut(20)); }
  JPanel body=column(Theme.BACKGROUND); body.setAlignmentX(Component.LEFT_ALIGNMENT);
  body.add(label("Loading your skills...",16,false)); content.add(body);
  long version=pageVersion;
  new SwingWorker<java.util.List<Skill>,Void>() {
   protected java.util.List<Skill> doInBackground() throws Exception { return skills.list(student.id()); }
   protected void done() {
    if(version!=pageVersion) return;
    try { renderSkills(body,student,get(),editing,version); }
    catch(Exception ex) {
     body.removeAll(); body.add(label("We couldn't load your skills.",18,true));
     JButton retry=button("Try again",true); retry.addActionListener(e -> showStudentPage(student,editing));
     body.add(Box.createVerticalStrut(14)); body.add(retry); report(ex);
    }
    body.revalidate(); body.repaint();
   }
  }.execute();
 }
 private Theme.Card card(Color color) {
  Theme.Card c=new Theme.Card(color); c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));
  c.setAlignmentX(Component.LEFT_ALIGNMENT); return c;
 }
 private void renderSkills(JPanel body,Student student,java.util.List<Skill> entries,boolean editing,long version) {
  body.removeAll();
  long teaching=entries.stream().filter(s -> s.kind()==Skill.Kind.TEACH).count();
  long learning=entries.size()-teaching;
  JPanel counts=new JPanel(new GridLayout(1,2,16,0)); counts.setOpaque(false);
  counts.setAlignmentX(Component.LEFT_ALIGNMENT); counts.setMaximumSize(new Dimension(Integer.MAX_VALUE,115));
  Theme.Card teach=card(Theme.MINT),learn=card(Theme.LILAC);
  teach.add(label("Skills I teach",16,false)); teach.add(label(Long.toString(teaching),30,true));
  learn.add(label("Skills to learn",16,false)); learn.add(label(Long.toString(learning),30,true));
  counts.add(teach); counts.add(learn); body.add(counts); body.add(Box.createVerticalStrut(22));
  if(editing) {
   Theme.Card editor=card(Color.WHITE);
   editor.add(label("Add a skill",22,true));
   JComboBox<String> name=new JComboBox<>(new String[]{"Java","Python","Graphic Design","Photography","Excel","Public Speaking","Video Editing","Web Development","Mathematics","English"});
   name.setEditable(true); name.setSelectedItem("");
   JComboBox<Skill.Kind> kind=new JComboBox<>(Skill.Kind.values());
   field(editor,"Skill (choose or type a name)",name); field(editor,"How would you like to share it?",kind);
   JComboBox<Skill.Level> level=new JComboBox<>(Skill.Level.choices());
   field(editor,"Your current knowledge level (self-reported)",level);
   editor.add(Box.createVerticalStrut(8)); editor.add(paragraph("Beginner: starting out | Intermediate: comfortable | Advanced: confident teaching"));
   JButton save=button("Add skill",true); editor.add(Box.createVerticalStrut(18)); editor.add(save);
   save.addActionListener(e -> {
    String value=SkillDao.cleanName(String.valueOf(name.getEditor().getItem()));
    if(value.isBlank() || value.length()>80) { message("Enter a skill name between 1 and 80 characters."); return; }
    Skill.Kind selected=(Skill.Kind)kind.getSelectedItem(); Skill.Level chosen=(Skill.Level)level.getSelectedItem(); save.setEnabled(false);
    new SwingWorker<Void,Void>() {
     protected Void doInBackground() throws Exception { skills.add(student.id(),value,selected,chosen); return null; }
     protected void done() {
      if(version!=pageVersion) return;
      save.setEnabled(true);
      try { get(); showSkills(student); }
      catch(Exception ex) {
       Throwable cause=rootCause(ex);
       if(cause instanceof SQLException sql && sql.getErrorCode()==1062) message("That skill is already in this list. You can also add it under the other type.");
       else report(ex);
      }
     }
    }.execute();
   });
   editor.setMaximumSize(new Dimension(Integer.MAX_VALUE,450)); body.add(editor); body.add(Box.createVerticalStrut(22));
  } else {
   JButton manage=button("+ Manage my skills",true); manage.addActionListener(e -> showSkills(student));
   body.add(manage); body.add(Box.createVerticalStrut(22));
  }
  for(Skill.Kind category:Skill.Kind.values()) {
   Theme.Card section=card(category==Skill.Kind.TEACH?Theme.MINT:Theme.LILAC);
   section.add(label(category==Skill.Kind.TEACH?"What I can teach":"What I want to learn",21,true));
   section.add(Box.createVerticalStrut(14));
   var filtered=entries.stream().filter(s -> s.kind()==category).toList();
   if(filtered.isEmpty()) section.add(label("No skills yet. Add your first one above.",15,false));
   for(Skill skill:filtered) {
    JPanel row=new JPanel(new BorderLayout(12,0)); row.setOpaque(false); row.setAlignmentX(Component.LEFT_ALIGNMENT);
    JLabel skillLabel=label(skill.name()+"  /  "+skill.level(),16,true); skillLabel.setToolTipText(skill.name()); row.add(skillLabel,BorderLayout.CENTER);
    if(editing) {
     JButton remove=button("Remove",false); remove.getAccessibleContext().setAccessibleName("Remove "+skill.name());
     JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0)); actions.setOpaque(false);
     JButton edit=button("Level",false); edit.setToolTipText("Change your current knowledge level");
     actions.add(edit); actions.add(remove); row.add(actions,BorderLayout.EAST);
     edit.addActionListener(e -> {
      Skill.Level chosen=(Skill.Level)JOptionPane.showInputDialog(window,"Your current level in "+skill.name(),
        "Change skill level",JOptionPane.QUESTION_MESSAGE,null,Skill.Level.choices(),
        skill.level()==Skill.Level.NOT_SET?Skill.Level.BEGINNER:skill.level());
      if(chosen==null) return; edit.setEnabled(false);
      new SwingWorker<Void,Void>() {
       protected Void doInBackground() throws Exception { skills.updateLevel(student.id(),skill.id(),chosen); return null; }
       protected void done() { if(version!=pageVersion) return; try { get(); showSkills(student); }
        catch(Exception ex) { edit.setEnabled(true); report(ex); } }
      }.execute();
     });
     remove.addActionListener(e -> {
      if(JOptionPane.showConfirmDialog(window,"Remove '"+skill.name()+"' from this list?","Remove skill",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
      remove.setEnabled(false);
      new SwingWorker<Void,Void>() {
       protected Void doInBackground() throws Exception { skills.remove(student.id(),skill.id()); return null; }
       protected void done() {
        if(version!=pageVersion) return;
        try { get(); showSkills(student); } catch(Exception ex) { remove.setEnabled(true); report(ex); }
       }
      }.execute();
     });
    }
    row.setMaximumSize(new Dimension(Integer.MAX_VALUE,48)); section.add(row); section.add(Box.createVerticalStrut(8));
   }
   section.setMaximumSize(new Dimension(Integer.MAX_VALUE,section.getPreferredSize().height));
   body.add(section); body.add(Box.createVerticalStrut(20));
  }
  if(!editing) {
   Theme.Card profile=card(Theme.PEACH); profile.add(label("Your student profile",21,true));
   for(String line:new String[]{student.email(),student.department()+" - Year "+student.studyYear()}) {
    profile.add(Box.createVerticalStrut(12)); profile.add(label(line,15,false));
   }
   profile.setMaximumSize(new Dimension(Integer.MAX_VALUE,160)); body.add(profile);
  }
  body.revalidate(); body.repaint();
 }
 private Throwable rootCause(Throwable e) { while(e.getCause()!=null) e=e.getCause(); return e; }

 private void message(String text) { JOptionPane.showMessageDialog(window,text,"SkillBarter",JOptionPane.INFORMATION_MESSAGE); }
 private void report(Exception error) {
  Throwable cause=error; while(cause.getCause()!=null) cause=cause.getCause();
  if(cause instanceof SQLException sql) {
   if(sql.getErrorCode()==1062) message("This email is already registered. Try signing in.");
   else if(sql.getErrorCode()==1045) message("MySQL rejected the database login. Restart run.ps1 and enter the skillbarter_user database password.");
   else message("Database connection failed. Check MySQL is running and skillbarter_user has access to the skillbarter database. SQL state: "+sql.getSQLState());
  } else if(cause instanceof IllegalArgumentException) message(cause.getMessage());
  else message("Something went wrong: "+cause.getClass().getSimpleName());
 }
 private record MatchResults(java.util.List<ExchangeMatch> matches,java.util.List<BarterRequest> requests) {}
 private void showMatches(Student student) {
  JPanel content=studentPage(student,"Find Matches","Find your learning partner",
    "Each card is one exchange: a skill you teach for a skill you learn. Levels are self-reported.");
  JPanel filters=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); filters.setOpaque(false);
  filters.setAlignmentX(Component.LEFT_ALIGNMENT); filters.setMaximumSize(new Dimension(Integer.MAX_VALUE,45));
  filters.add(label("Teacher level:  ",15,true));
  JComboBox<String> minimum=new JComboBox<>(new String[]{"Any level","Beginner or above","Intermediate or above","Advanced"});
  filters.add(minimum); JButton refresh=button("Refresh",false); refresh.addActionListener(e->showMatches(student));
  filters.add(Box.createHorizontalStrut(12)); filters.add(refresh); content.add(filters); content.add(Box.createVerticalStrut(18));
  JPanel results=column(BACKGROUND); results.setAlignmentX(Component.LEFT_ALIGNMENT);
  results.add(label("Finding mutual exchanges...",16,false)); content.add(results);
  long version=pageVersion;
  new SwingWorker<MatchResults,Void>() {
   protected MatchResults doInBackground() throws Exception {
    return new MatchResults(skills.findExchanges(student.id()),requests.listFor(student.id()));
   }
   protected void done() {
    if(version!=pageVersion) return;
    try {
     MatchResults loaded=get();
     Runnable render=()-> {
      results.removeAll(); int shown=0;
      for(ExchangeMatch match:loaded.matches()) {
       if(minimum.getSelectedIndex()>0 && match.theyTeach().level().ordinal()<minimum.getSelectedIndex()) continue;
       Theme.Card c=card(shown++%2==0?Theme.MINT:Theme.LILAC);
       c.add(label(match.partner().name(),22,true)); c.add(Box.createVerticalStrut(6));
       c.add(label(match.partner().department()+" - Year "+match.partner().studyYear(),15,false));
       c.add(Box.createVerticalStrut(16));
       c.add(label("You teach: "+match.youTeach().name()+"  /  "+match.youTeach().level(),17,true));
       c.add(Box.createVerticalStrut(8));
       c.add(label("You learn: "+match.theyTeach().name()+"  /  Teacher: "+match.theyTeach().level(),17,true));
       c.add(Box.createVerticalStrut(8));
       c.add(paragraph("Your current learning level: "+match.yourCurrentLevel()+". Their current learning level: "+match.theirCurrentLevel()+"."));
       c.add(Box.createVerticalStrut(14));
       c.add(requestButton(student,match,version,RequestDao.stateFor(loaded.requests(),student.id(),match)));
       c.setMaximumSize(new Dimension(Integer.MAX_VALUE,c.getPreferredSize().height));
       results.add(c); results.add(Box.createVerticalStrut(16));
      }
      if(shown==0) results.add(paragraph("No exchanges match this filter yet. Try Any level, or add more teaching and learning skills."));
      results.revalidate(); results.repaint();
     };
     minimum.addActionListener(e->render.run()); render.run();
    } catch(Exception ex) { results.removeAll(); results.add(paragraph("Couldn't load matches. Please try Refresh.")); report(ex); }
   }
  }.execute();
 }

 /** Sends from the signed-in student to this card's match, off the Swing UI thread. */
 private JButton requestButton(Student sender, ExchangeMatch match, long version, BarterRequest.Status state) {
    JButton send = button("Send Request", true);
    if (state != null) {
        send.setText(switch (state) {
            case ACCEPTED -> "Partners";
            case PENDING -> "Request pending";
            case REJECTED -> "Request declined";
        });
        send.setEnabled(false);
        send.setToolTipText("See Requests for the exchange status.");
        return send;
    }
    send.addActionListener(event -> {
        send.setEnabled(false);
        send.setText("Sending...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                requests.send(sender.id(), match.partner().id(), match.youTeach().id(), match.theyTeach().id());
                return null;
            }
            @Override
            protected void done() {
                if (version != pageVersion) return;
                try {
                    get();
                    showMatches(sender);
                    send.setText("Request sent");
                    send.setToolTipText("Your request was saved as pending.");
                } catch (Exception error) {
                    Throwable cause = rootCause(error);
                    if (cause instanceof SQLException sql && sql.getErrorCode() == 1062) {
                        // Another window may have sent a request since this screen loaded.
                        showMatches(sender);
                    } else {
                        send.setEnabled(true);
                        send.setText("Send Request");
                        report(error);
                    }
                }
            }
        }.execute();
    });
    return send;
 }
 /** Load requests in the background and group them by who sent them. */
 private void showRequests(Student student) {
    JPanel content=studentPage(student,"Requests","Your barter requests","Manage invitations and see exactly which skills you are exchanging.");
    JButton refresh=button("Refresh requests",false); refresh.addActionListener(e->showRequests(student));
    content.add(refresh); content.add(Box.createVerticalStrut(18));
    JPanel results=column(BACKGROUND); results.setAlignmentX(Component.LEFT_ALIGNMENT);
    results.add(label("Loading requests...",16,false)); content.add(results);
    long version = pageVersion;

    new SwingWorker<java.util.List<BarterRequest>, Void>() {
        @Override
        protected java.util.List<BarterRequest> doInBackground() throws Exception {
            return requests.listFor(student.id());
        }
        @Override
        protected void done() {
            if (version != pageVersion) return;
            results.removeAll();
            try {
                java.util.List<BarterRequest> all = get();
                for (boolean incoming : new boolean[]{true, false}) {
                    results.add(label(incoming ? "Received" : "Sent", 22, true));
                    results.add(Box.createVerticalStrut(12));
                    java.util.List<BarterRequest> group = all.stream()
                        .filter(r -> incoming ? r.receiverId() == student.id() : r.senderId() == student.id())
                        .toList();
                    if (group.isEmpty()) {
                        results.add(label(incoming ? "No incoming requests yet." : "You haven't sent any requests yet.", 15, false));
                    }
                    for (BarterRequest request : group) {
                        results.add(requestCard(student, request, incoming, version));
                        results.add(Box.createVerticalStrut(14));
                    }
                    results.add(Box.createVerticalStrut(24));
                }
            } catch (Exception error) {
                results.add(label("Could not load requests. Use Refresh requests to retry.", 16, false));
                report(error);
            }
            results.revalidate();
            results.repaint();
        }
    }.execute();
 }

 private Theme.Card requestCard(Student student, BarterRequest request, boolean incoming, long version) {
    Color color = switch (request.status()) {
        case PENDING -> Theme.PEACH;
        case ACCEPTED -> Theme.MINT;
        case REJECTED -> Theme.LILAC;
    };
    Theme.Card panel = card(color);
    panel.add(label((incoming ? "From: " : "To: ") +
        (incoming ? request.senderName() : request.receiverName()), 21, true));
    panel.add(Box.createVerticalStrut(10));
    panel.add(label("Status: " + request.status().name(), 16, true));
    panel.add(Box.createVerticalStrut(8));
    panel.add(label(switch (request.status()) {
        case PENDING -> incoming ? "Would you like to exchange skills with this student?" : "Waiting for the other student to respond.";
        case ACCEPTED -> "The skill exchange has been accepted.";
        case REJECTED -> "The skill exchange was declined.";
    }, 15, false));

    panel.add(Box.createVerticalStrut(12));
    if(request.legacy()) panel.add(paragraph("Earlier request - skills not specified. Your original request history is preserved."));
    else {
     panel.add(label("You teach: "+(incoming?request.receiverSkill():request.senderSkill())+" / "+
        (incoming?request.receiverLevel():request.senderLevel()),16,true));
     panel.add(Box.createVerticalStrut(6));
     panel.add(label("You learn: "+(incoming?request.senderSkill():request.receiverSkill())+" / Teacher: "+
        (incoming?request.senderLevel():request.receiverLevel()),16,true));
    }

    if(request.status()==BarterRequest.Status.ACCEPTED) {
        panel.add(Box.createVerticalStrut(14));
        JButton contact=button("Share / view contact",true);
        contact.addActionListener(e->new ContactDialog(window,requests,student,request).setVisible(true));
        panel.add(contact);
    }

    // Senders can see status but cannot accept their own requests.
    if (incoming && request.status() == BarterRequest.Status.PENDING) {
        panel.add(Box.createVerticalStrut(16));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton accept = button("Accept", true);
        JButton reject = button("Reject", false);
        accept.addActionListener(event -> respondToRequest(student, request,
            BarterRequest.Status.ACCEPTED, version, accept, reject));
        reject.addActionListener(event -> respondToRequest(student, request,
            BarterRequest.Status.REJECTED, version, accept, reject));
        actions.add(accept);
        actions.add(Box.createHorizontalStrut(12));
        actions.add(reject);
        panel.add(actions);
    }
    int height = panel.getPreferredSize().height;
    panel.setMinimumSize(new Dimension(0, height));
    panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    return panel;
 }

 private void respondToRequest(Student student, BarterRequest request,
        BarterRequest.Status decision, long version, JButton accept, JButton reject) {
    accept.setEnabled(false);
    reject.setEnabled(false);
    new SwingWorker<Boolean, Void>() {
        @Override
        protected Boolean doInBackground() throws Exception {
            return requests.respond(request, student.id(), decision);
        }
        @Override
        protected void done() {
            if (version != pageVersion) return;
            try {
                boolean changed = get();
                showRequests(student);
                if (!changed) message("This request was already handled or is no longer available. The list has been refreshed.");
            } catch (Exception error) {
                accept.setEnabled(true);
                reject.setEnabled(true);
                report(error);
            }
        }
    }.execute();
 }

}
