package skillbarter;

import java.sql.*;
import java.util.*;

/** Stores exact exchanges; the two student rows serialize simultaneous sends. */
public class RequestDao {
    private final Database.Connections connections;
    public RequestDao() { this(Database::open); }
    RequestDao(Database.Connections connections) { this.connections = connections; }

    public void send(long senderId, long receiverId, long offeredSkillId, long wantedSkillId) throws SQLException {
        if (senderId == receiverId) throw new IllegalArgumentException("You cannot request yourself.");
        try (Connection c = connections.open()) {
            Schema.ensure(c);
            c.setAutoCommit(false);
            try {
                for (long id : new long[]{Math.min(senderId,receiverId), Math.max(senderId,receiverId)}) {
                    try (PreparedStatement q = c.prepareStatement("SELECT id FROM students WHERE id=? FOR UPDATE")) {
                        q.setLong(1,id);
                        try (ResultSet r=q.executeQuery()) { if (!r.next()) throw new SQLException("Student no longer exists."); }
                    }
                }
                var matches=SkillDao.findExchanges(c,senderId,offeredSkillId,wantedSkillId);
                ExchangeMatch match=matches.stream().filter(m -> m.partner().id()==receiverId).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("These skills have changed. Refresh Find Matches."));
                String offered=SkillDao.key(match.youTeach().name()), wanted=SkillDao.key(match.theyTeach().name());
                try (PreparedStatement q=c.prepareStatement("""
                    SELECT id FROM exchange_requests WHERE status IN ('PENDING','ACCEPTED') AND
                    ((sender_id=? AND receiver_id=? AND sender_key=? AND receiver_key=?) OR
                     (sender_id=? AND receiver_id=? AND sender_key=? AND receiver_key=?)) FOR UPDATE
                    """)) {
                    q.setLong(1,senderId); q.setLong(2,receiverId); q.setString(3,offered); q.setString(4,wanted);
                    q.setLong(5,receiverId); q.setLong(6,senderId); q.setString(7,wanted); q.setString(8,offered);
                    try (ResultSet r=q.executeQuery()) {
                        if(r.next()) throw new SQLException("This exact exchange already exists.","23000",1062);
                    }
                }
                try (PreparedStatement q=c.prepareStatement("""
                    INSERT INTO exchange_requests
                    (sender_id,receiver_id,sender_skill,receiver_skill,sender_key,receiver_key,sender_level,receiver_level)
                    VALUES (?,?,?,?,?,?,?,?)
                    """)) {
                    q.setLong(1,senderId); q.setLong(2,receiverId);
                    q.setString(3,match.youTeach().name()); q.setString(4,match.theyTeach().name());
                    q.setString(5,offered); q.setString(6,wanted);
                    q.setString(7,match.youTeach().level().name()); q.setString(8,match.theyTeach().level().name());
                    q.executeUpdate();
                }
                c.commit();
            } catch(SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }

    /** Compare both directions, using names so deleting/re-adding a skill cannot bypass duplicates. */
    public static BarterRequest.Status stateFor(List<BarterRequest> requests,long me,ExchangeMatch match) {
        BarterRequest.Status found=null;
        for (BarterRequest r:requests) {
            if(r.legacy() || r.status()==BarterRequest.Status.REJECTED) continue;
            boolean forward=r.senderId()==me && r.receiverId()==match.partner().id()
                && SkillDao.key(r.senderSkill()).equals(SkillDao.key(match.youTeach().name()))
                && SkillDao.key(r.receiverSkill()).equals(SkillDao.key(match.theyTeach().name()));
            boolean reverse=r.receiverId()==me && r.senderId()==match.partner().id()
                && SkillDao.key(r.receiverSkill()).equals(SkillDao.key(match.youTeach().name()))
                && SkillDao.key(r.senderSkill()).equals(SkillDao.key(match.theyTeach().name()));
            if(forward || reverse) {
                if(r.status()==BarterRequest.Status.ACCEPTED) return r.status();
                found=r.status();
            }
        }
        return found;
    }

    public List<BarterRequest> listFor(long studentId) throws SQLException {
        List<BarterRequest> result=new ArrayList<>();
        try(Connection c=connections.open()) {
            Schema.ensure(c);
            for(boolean legacy:new boolean[]{false,true}) {
                // Table names come only from this fixed choice, never from user input.
                String table=legacy?"barter_requests":"exchange_requests";
                try(PreparedStatement q=c.prepareStatement("SELECT r.*,s.name AS sender_name,t.name AS receiver_name FROM "
                    +table+" r JOIN students s ON s.id=r.sender_id JOIN students t ON t.id=r.receiver_id "
                    +"WHERE r.sender_id=? OR r.receiver_id=? ORDER BY r.created_at DESC,r.id DESC")) {
                    q.setLong(1,studentId); q.setLong(2,studentId);
                    try(ResultSet r=q.executeQuery()) {
                        while(r.next()) result.add(new BarterRequest(r.getLong("id"),r.getLong("sender_id"),r.getLong("receiver_id"),
                            r.getString("sender_name"),r.getString("receiver_name"),BarterRequest.Status.valueOf(r.getString("status")),
                            legacy?null:r.getString("sender_skill"),legacy?null:r.getString("receiver_skill"),
                            legacy?Skill.Level.NOT_SET:Skill.Level.valueOf(r.getString("sender_level")),
                            legacy?Skill.Level.NOT_SET:Skill.Level.valueOf(r.getString("receiver_level")),legacy));
                    }
                }
            }
        }
        return result;
    }

    /** Sender cannot accept their own request. The pending condition makes repeated clicks harmless. */
    public boolean respond(BarterRequest request,long receiverId,BarterRequest.Status decision) throws SQLException {
        if(decision!=BarterRequest.Status.ACCEPTED && decision!=BarterRequest.Status.REJECTED)
            throw new IllegalArgumentException("Choose Accept or Reject.");
        String table=request.legacy()?"barter_requests":"exchange_requests";
        try(Connection c=connections.open()) {
            Schema.ensure(c);
            try(PreparedStatement q=c.prepareStatement("UPDATE "+table+" SET status=? WHERE id=? AND receiver_id=? AND status='PENDING'")) {
                q.setString(1,decision.name()); q.setLong(2,request.id()); q.setLong(3,receiverId);
                return q.executeUpdate()==1;
            }
        }
    }

    private String contactKind(BarterRequest request) { return request.legacy()?"LEGACY":"EXCHANGE"; }

    /** Recheck the stored request, not the status/participants supplied by the screen. */
    private void requirePartner(Connection c, BarterRequest request, long studentId) throws SQLException {
        String table=request.legacy()?"barter_requests":"exchange_requests";
        try(PreparedStatement q=c.prepareStatement("SELECT id FROM "+table+
            " WHERE id=? AND status='ACCEPTED' AND (sender_id=? OR receiver_id=?) FOR UPDATE")) {
            q.setLong(1,request.id()); q.setLong(2,studentId); q.setLong(3,studentId);
            try(ResultSet r=q.executeQuery()) {
                if(!r.next()) throw new IllegalArgumentException("Contact sharing is available only to the partners of an accepted exchange.");
            }
        }
    }

    public List<SharedContact> contacts(BarterRequest request,long studentId) throws SQLException {
        try(Connection c=connections.open()) {
            Schema.ensure(c); c.setAutoCommit(false);
            try {
                requirePartner(c,request,studentId);
                List<SharedContact> result=new ArrayList<>();
                try(PreparedStatement q=c.prepareStatement("SELECT student_id,contact_type,contact_value FROM exchange_contacts WHERE request_kind=? AND request_id=? ORDER BY student_id")) {
                    q.setString(1,contactKind(request)); q.setLong(2,request.id());
                    try(ResultSet r=q.executeQuery()) { while(r.next()) result.add(new SharedContact(r.getLong(1),SharedContact.Type.valueOf(r.getString(2)),r.getString(3))); }
                }
                c.commit(); return result;
            } catch(SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }

    public void saveContact(BarterRequest request,long studentId,SharedContact.Type type,String raw) throws SQLException {
        String value=SharedContact.validate(type,raw);
        changeContact(request,studentId,type,value);
    }
    public void removeContact(BarterRequest request,long studentId) throws SQLException {
        changeContact(request,studentId,null,null);
    }
    private void changeContact(BarterRequest request,long studentId,SharedContact.Type type,String value) throws SQLException {
        try(Connection c=connections.open()) {
            Schema.ensure(c); c.setAutoCommit(false);
            try {
                requirePartner(c,request,studentId);
                // Delete only this student's entry; the partner's entry cannot be overwritten.
                try(PreparedStatement q=c.prepareStatement("DELETE FROM exchange_contacts WHERE request_kind=? AND request_id=? AND student_id=?")) {
                    q.setString(1,contactKind(request)); q.setLong(2,request.id()); q.setLong(3,studentId); q.executeUpdate();
                }
                if(type!=null) try(PreparedStatement q=c.prepareStatement("INSERT INTO exchange_contacts(request_kind,request_id,student_id,contact_type,contact_value) VALUES(?,?,?,?,?)")) {
                    q.setString(1,contactKind(request)); q.setLong(2,request.id()); q.setLong(3,studentId);
                    q.setString(4,type.name()); q.setString(5,value); q.executeUpdate();
                }
                c.commit();
            } catch(SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }
}
