package skillbarter;

/** One voluntarily shared contact per student per accepted exchange. */
public record SharedContact(long studentId, Type type, String value) {
    public enum Type {
        EMAIL("Email"), PHONE("Phone"), MEETING_LINK("Meeting link");
        private final String label;
        Type(String label) { this.label=label; }
        public String toString() { return label; }
    }
    public static String validate(Type type, String raw) {
        String value=raw==null?"":raw.strip();
        if(type==null || value.isEmpty() || value.length()>300 || value.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Enter contact details (up to 300 characters).");
        if(type==Type.EMAIL && !value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Enter a valid email address.");
        if(type==Type.PHONE && (!value.matches("[+0-9 ()-]+") || value.replaceAll("[^0-9]", "").length()<7 || value.replaceAll("[^0-9]", "").length()>15))
            throw new IllegalArgumentException("Enter a phone number with 7-15 digits; a country code is welcome.");
        if(type==Type.MEETING_LINK) {
            try {
                var uri=new java.net.URI(value);
                if(!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || uri.getHost()==null || uri.getUserInfo()!=null)
                    throw new IllegalArgumentException();
            } catch(Exception ex) { throw new IllegalArgumentException("Enter a full meeting link beginning with https:// or http://."); }
        }
        return value;
    }
}
