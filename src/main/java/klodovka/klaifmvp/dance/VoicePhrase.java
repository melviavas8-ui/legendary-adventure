package klodovka.klaifmvp.dance;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public enum VoicePhrase {

    KISS("kiss", "Киси-киси мяу-мяу", 2.998667F),
    KING("king", "Короля не убить", 1.4F),
    PEPE("pepe", "Пепе, шнейне, фа", 4.85F),
    TRALALA("tralala", "Тралалеро тралала", 1.73F),
    SAHUR("sahur", "Тун-тун сахур", 1.45F),
    OLD_GOD_HERE("old_god_here", "Старый бог здесь", 10.097167F),
    OLD_GOD_BALLS("old_god_balls", "Сломал яички", 4.92F),
    OLD_GOD_SHUT_UP("old_god_shut_up", "Да закрой ебало", 5.524917F);

    // $VF: synthetic field
    public final String id;

    public final float duration;

    public final String title;

    public final SoundEvent sound;

    public static VoicePhrase byId(String var0) {
        for (VoicePhrase voicePhrase : values()) {
            if (voicePhrase.id.equals(var0)) {
                return voicePhrase;
            }
        }
        return null;
    }

    private VoicePhrase(String id, String title, float duration) {
        this.id = id;
        this.title = title;
        this.duration = duration;
        this.sound = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:phrase." + id));
    }
}
