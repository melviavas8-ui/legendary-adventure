package klodovka.klaifmvp.discord;

import com.sun.jna.Structure;
import java.util.List;

public final class DiscordRichPresence extends Structure {

    public int instance;

    public String partyPrivacy;

    public String smallImageKey;

    public int partyMax;

    public String spectateSecret;

    public String largeImageText;

    public String button_url_1;

    public String details;

    public long startTimestamp;

    public String button_label_1;

    public String button_url_2;

    public String button_label_2;

    public String partyId;

    public String matchSecret;

    public int partySize;

    public String largeImageKey;

    public String smallImageText;

    public long endTimestamp;

    public String joinSecret;

    public String state;

    DiscordRichPresence() {
        this.setStringEncoding("UTF-8");
    }

    protected List<String> getFieldOrder() {
        return List.of(
            "state", 
            "details", 
            "startTimestamp", 
            "endTimestamp", 
            "largeImageKey", 
            "largeImageText", 
            "smallImageKey", 
            "smallImageText", 
            "partyId", 
            "partySize", 
            "partyMax", 
            "partyPrivacy", 
            "matchSecret", 
            "joinSecret", 
            "spectateSecret", 
            "button_label_1", 
            "button_url_1", 
            "button_label_2", 
            "button_url_2", 
            "instance");
    }
}
