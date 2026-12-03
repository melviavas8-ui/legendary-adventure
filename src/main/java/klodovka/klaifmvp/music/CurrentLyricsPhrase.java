package klodovka.klaifmvp.music;

import java.util.List;
import klodovka.klaifmvp.music.TimedLyrics.Word;

public record CurrentLyricsPhrase(long start, List<Word> words) {

    public static CurrentLyricsPhrase at(TimedLyrics timedLyrics, long var1) {
        int var3 = timedLyrics.indexAt(var1);
        if (var3 < 0) {
            return null;
        } else {
            var words = timedLyrics.words();
            int var5 = var3;
            int var6 = var3 + 1;
            while (var5 > 0 && 
                !timedLyrics.beginsLine(((Word) words.get(var5)).start()) && 
                ((Word) words.get(var5)).start() - ((Word) words.get(var5 - 1)).end() < 150L && 
                var3 - var5 < 24) {
                var5--;
            }
            while (var6 < words.size() && 
                !timedLyrics.beginsLine(((Word) words.get(var6)).start()) && 
                ((Word) words.get(var6)).start() - ((Word) words.get(var6 - 1)).end() < 150L && 
                var6 - var5 < 32) {
                var6++;
            }
            return new CurrentLyricsPhrase(((Word) words.get(var5)).start(), List.copyOf(words.subList(var5, var6)));
        }
    }
}
