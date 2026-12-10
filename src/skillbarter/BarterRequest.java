package skillbarter;

/** Skill names and teaching levels are snapshots, so history survives skill edits. */
public record BarterRequest(long id, long senderId, long receiverId,
        String senderName, String receiverName, Status status,
        String senderSkill, String receiverSkill,
        Skill.Level senderLevel, Skill.Level receiverLevel, boolean legacy) {
    public BarterRequest(long id, long senderId, long receiverId, String senderName,
                         String receiverName, Status status) {
        this(id, senderId, receiverId, senderName, receiverName, status,
             null, null, Skill.Level.NOT_SET, Skill.Level.NOT_SET, true);
    }
    public enum Status { PENDING, ACCEPTED, REJECTED }
}
