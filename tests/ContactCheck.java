package skillbarter;
import java.sql.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class ContactCheck {
 static Connection open()throws SQLException{return DriverManager.getConnection("jdbc:mysql://127.0.0.1:33317/skillbarter_test?allowPublicKeyRetrieval=true&useSSL=false","root","");}
 interface Task{void run()throws Exception;}
 static void denied(Task t)throws Exception{try{t.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException expected){}}
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  RequestDao dao=new RequestDao(ContactCheck::open);
  var accepted=dao.listFor(1).stream().filter(r->!r.legacy()&&r.status()==BarterRequest.Status.ACCEPTED).findFirst().orElseThrow();
  var legacy=dao.listFor(1).stream().filter(r->r.legacy()).findFirst().orElseThrow();
  var pending=dao.listFor(1).stream().filter(r->r.status()==BarterRequest.Status.PENDING).findFirst().orElseThrow();
  denied(()->dao.contacts(accepted,3));denied(()->dao.saveContact(accepted,3,SharedContact.Type.EMAIL,"x@example.com"));
  denied(()->dao.removeContact(accepted,3));denied(()->dao.contacts(pending,1));
  denied(()->dao.saveContact(pending,1,SharedContact.Type.EMAIL,"x@example.com"));
  denied(()->SharedContact.validate(SharedContact.Type.EMAIL,"bad"));
  denied(()->SharedContact.validate(SharedContact.Type.PHONE,"123"));
  denied(()->SharedContact.validate(SharedContact.Type.MEETING_LINK,"javascript:alert(1)"));
  dao.saveContact(accepted,1,SharedContact.Type.EMAIL,"demo@example.com");
  dao.saveContact(accepted,2,SharedContact.Type.PHONE,"+91 90000 00000");
  check(dao.contacts(accepted,2).size()==2);
  dao.saveContact(accepted,1,SharedContact.Type.MEETING_LINK,"https://example.com/study");
  check(dao.contacts(accepted,2).size()==2);
  dao.removeContact(accepted,1);
  check(dao.contacts(accepted,2).size()==1&&dao.contacts(accepted,2).getFirst().studentId()==2);
  dao.saveContact(legacy,1,SharedContact.Type.EMAIL,"legacy@example.com");
  check(dao.contacts(legacy,2).size()==1);
  check(dao.contacts(accepted,1).getFirst().type()==SharedContact.Type.PHONE);
  dao.saveContact(accepted,1,SharedContact.Type.EMAIL,"demo@example.com");
  ContactDialog[] dialog={null};
  SwingUtilities.invokeAndWait(()->{Theme.install();dialog[0]=new ContactDialog(null,dao,new Student(1,"Maya","a@example.com","CSE",2),accepted);dialog[0].addNotify();});
  boolean loaded=false;
  for(int i=0;i<100;i++){boolean[] done={false};SwingUtilities.invokeAndWait(()->{try{var f=ContactDialog.class.getDeclaredField("copy");f.setAccessible(true);done[0]=((JButton)f.get(dialog[0])).isEnabled();}catch(Exception e){throw new RuntimeException(e);}});if(done[0]){loaded=true;break;}Thread.sleep(50);}
  check(loaded);
  SwingUtilities.invokeAndWait(()->{try{dialog[0].validate();var c=dialog[0].getContentPane();var image=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();c.printAll(g);g.dispose();ImageIO.write(image,"png",new File("work/exchange-upgrade/contacts.png"));dialog[0].dispose();}catch(Exception e){throw new RuntimeException(e);}});
  System.out.println("PASS: partner-only read/write, pending blocked, input validation, save/update, remove own only, legacy isolation, rendered contact dialog.");System.exit(0);
 }
}
