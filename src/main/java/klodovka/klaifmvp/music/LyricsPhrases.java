package klodovka.klaifmvp.music;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.music.TimedLyrics.Word;

public final class LyricsPhrases {

    public static List<Phrase> group(TimedLyrics timedLyrics) {
        ArrayList<Phrase> phrases = new ArrayList();
        var words = timedLyrics.words();
        int var3 = 0;
        while (var3 < words.size()) {
            ArrayList<Word> words2 = new ArrayList();
            Word word = (Word) words.get(var3++);
            words2.add(word);
            StringBuilder textBuilder = new StringBuilder(word.text());
            long end = word.end();
            while (var3 < words.size() && 
                textBuilder.length() + 1 + ((Word) words.get(var3)).text()
                .length() <= 38 && 
                !timedLyrics.beginsLine(((Word) words.get(var3)).start()) && 
                ((Word) words.get(var3)).start() - end <= 100L && 
                ((Word) words.get(var3)).end() - word.start() <= 6000L && 
                !textBuilder.toString()
                .matches(".*[.!?;]$")) {
                Word word2 = (Word) words.get(var3++);
                words2.add(word2);
                textBuilder.append(' ').append(word2.text());
                end = word2.end();
            }
            phrases.add(new Phrase(new Word(word.start(), end, textBuilder.toString()), List.copyOf(words2)));
        }
        return List.copyOf(phrases);
    }

    public static float flight(long var0, long var2) {
        float var4 = Math.clamp((float) var0 / (float) Math.max(1L, var2), 0.0F, 1.0F);
        return var4 * var4 * var4 * (var4 * (var4 * 6.0F - 15.0F) + 10.0F);
    }

    public record Phrase(Word line, List<Word> words) {
    }
}
