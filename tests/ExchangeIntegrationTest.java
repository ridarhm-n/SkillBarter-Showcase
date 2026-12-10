package skillbarter;

import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** Runs ONLY against an isolated throwaway server on port 33317, never the user's database. */
public class ExchangeIntegrationTest {
 static final String URL="jdbc:mysql://127.0.0.1:33317/skillbarter_test?allowPublicKeyRetrieval=true&useSSL=false";
 static Connection open() throws SQLException {return DriverManager.getConnection(URL,"root","");}
 static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 static Skill get(SkillDao dao,long id,String name,Skill.Kind kind)throws Exception {
  return dao.list(id).stream().filter(s->s.name().equals(name)&&s.kind()==kind).findFirst().orElseThrow();
 }
 static void duplicate(RunnableSql task)throws Exception {
  try{task.run();throw new AssertionError("Duplicate was allowed");}catch(SQLException e){check(e.getErrorCode()==1062,"Wrong error: "+e);}
 }
 interface RunnableSql {void run()throws Exception;}
 public static void main(String[] args)throws Exception {
  try(Connection c=DriverManager.getConnection("jdbc:mysql://127.0.0.1:33317/?allowPublicKeyRetrieval=true&useSSL=false","root","");Statement s=c.createStatement()) {
   s.executeUpdate("CREATE DATABASE skillbarter_test");
  }
  try(Connection c=open();Statement s=c.createStatement()) {
   s.executeUpdate("CREATE TABLE students(id BIGINT PRIMARY KEY,name VARCHAR(100),email VARCHAR(254),department VARCHAR(100),study_year INT)");
   s.executeUpdate("INSERT INTO students VALUES(1,'Maya','a@example.com','CSE',2),(2,'Arun','b@example.com','CSE',3),(3,'Other','c@example.com','CSE',1)");
   // Deliberately old schema tests the upgrade without erasing history.
   s.executeUpdate("CREATE TABLE student_skills(id BIGINT AUTO_INCREMENT PRIMARY KEY,student_id BIGINT,skill_name VARCHAR(80),skill_key VARCHAR(80),kind ENUM('TEACH','LEARN'),UNIQUE(student_id,skill_key,kind))");
   s.executeUpdate("INSERT INTO student_skills(student_id,skill_name,skill_key,kind) VALUES(1,'Java','java','TEACH')");
   s.executeUpdate("CREATE TABLE barter_requests(id BIGINT AUTO_INCREMENT PRIMARY KEY,sender_id BIGINT,receiver_id BIGINT,status ENUM('PENDING','ACCEPTED','REJECTED'),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
   s.executeUpdate("INSERT INTO barter_requests(sender_id,receiver_id,status) VALUES(1,2,'ACCEPTED')");
  }
  SkillDao skills=new SkillDao(ExchangeIntegrationTest::open);
  RequestDao requests=new RequestDao(ExchangeIntegrationTest::open);
  check(skills.list(1).getFirst().level()==Skill.Level.NOT_SET,"Old skill level not preserved");
  check(requests.listFor(1).getFirst().legacy(),"Legacy request lost");
  long javaId=skills.list(1).getFirst().id();
  skills.updateLevel(1,javaId,Skill.Level.ADVANCED);
  try{skills.updateLevel(2,javaId,Skill.Level.BEGINNER);throw new AssertionError("Other student edited skill");}catch(SQLException expected){}
  check(skills.list(1).getFirst().level()==Skill.Level.ADVANCED,"Level not saved");
  skills.add(1,"Design",Skill.Kind.LEARN,Skill.Level.BEGINNER);
  skills.add(1,"Excel",Skill.Kind.LEARN,Skill.Level.INTERMEDIATE);
  skills.add(2,"Java",Skill.Kind.LEARN,Skill.Level.BEGINNER);
  skills.add(2,"Design",Skill.Kind.TEACH,Skill.Level.ADVANCED);
  skills.add(2,"Excel",Skill.Kind.TEACH,Skill.Level.INTERMEDIATE);
  duplicate(()->skills.add(1,"  JAVA ",Skill.Kind.TEACH,Skill.Level.BEGINNER));
  check(skills.findExchanges(1).size()==2,"Expected two distinct mutual exchanges");
  long design=get(skills,2,"Design",Skill.Kind.TEACH).id(),excel=get(skills,2,"Excel",Skill.Kind.TEACH).id();
  // Opposite-direction sends at the same time must create only one pending exchange.
  ExecutorService pool=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
  var a=pool.submit(()->{start.await();try{requests.send(1,2,javaId,design);return true;}catch(SQLException e){if(e.getErrorCode()!=1062)throw e;return false;}});
  var b=pool.submit(()->{start.await();try{requests.send(2,1,design,javaId);return true;}catch(SQLException e){if(e.getErrorCode()!=1062)throw e;return false;}});
  start.countDown();check(a.get()!=b.get(),"Concurrent duplicates allowed");pool.shutdown();
  var first=requests.listFor(1).stream().filter(r->!r.legacy()).findFirst().orElseThrow();
  check(!requests.respond(first,3,BarterRequest.Status.ACCEPTED),"Unauthorized accept");
  check(!requests.respond(first,first.senderId(),BarterRequest.Status.ACCEPTED),"Sender accepted own request");
  check(requests.respond(first,first.receiverId(),BarterRequest.Status.ACCEPTED),"Receiver couldn't accept");
  check(!requests.respond(first,first.receiverId(),BarterRequest.Status.REJECTED),"Accepted request changed");
  duplicate(()->requests.send(1,2,javaId,design));
  requests.send(1,2,javaId,excel);
  check(requests.listFor(1).size()==3,"Second distinct exchange failed or legacy lost");
  var second=requests.listFor(2).stream().filter(r->!r.legacy()&&r.status()==BarterRequest.Status.PENDING).findFirst().orElseThrow();
  check(requests.respond(second,2,BarterRequest.Status.REJECTED),"Reject failed");
  requests.send(1,2,javaId,excel);
  try{requests.send(3,2,javaId,excel);throw new AssertionError("Forged skill ownership allowed");}catch(IllegalArgumentException expected){}
  var match=skills.findExchanges(1).stream().filter(m->m.theyTeach().name().equals("Design")).findFirst().orElseThrow();
  check(RequestDao.stateFor(requests.listFor(1),1,match)==BarterRequest.Status.ACCEPTED,"Accepted UI state missing");
  skills.remove(2,design);
  check(requests.listFor(1).stream().anyMatch(r->"Design".equals(r.senderSkill())||"Design".equals(r.receiverSkill())),"Deleted skill erased request history");
  try{requests.send(1,2,javaId,design);throw new AssertionError("Stale match allowed");}catch(IllegalArgumentException expected){}
  check(requests.listFor(3).isEmpty(),"Another student's requests leaked");
  System.out.println("PASS: additive migration, levels, ownership, 2 distinct exchanges, simultaneous reverse duplicate prevention, accept/reject authorization, stale matches, history snapshots.");
 }
}
