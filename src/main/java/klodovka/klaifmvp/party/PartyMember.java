package klodovka.klaifmvp.party;

public record PartyMember(String username, double x, double y, double z, float health, boolean online) {

    public boolean finite() {
        return this.username != null && 
            !this.username.isBlank() && 
            Double.isFinite(this.x) && 
            Double.isFinite(this.y) && 
            Double.isFinite(this.z) && 
            Float.isFinite(this.health);
    }
}
