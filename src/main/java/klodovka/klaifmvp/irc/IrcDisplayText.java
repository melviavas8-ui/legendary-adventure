package klodovka.klaifmvp.irc;

final class IrcDisplayText {

    static String display(String var0) {
        return var0.replace("…", "...")
            .replace("—", " - ")
            .replace('–', '-')
            .replace('‑', '-')
            .replace('−', '-')
            .replace(' ', ' ')
            .replace(' ', ' ')
            .replace("·", " / ")
            .replace("•", " / ")
            .replace('‘', '\'')
            .replace('’', '\'')
            .replace('“', '"')
            .replace('”', '"')
            .replace('«', '"')
            .replace('»', '"');
    }

    private IrcDisplayText() {
    }
}
