package klodovka.klaifmvp.music;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimedLyrics {

    private Set<Long> lineStarts = Set.of();

    private static final Pattern WORD_STAMP = Pattern.compile("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>");

    private boolean approximate;

    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]");

    private final List<Word> words;

    public int indexAt(long var1) {
        int var3 = 0;
        int var4 = this.words.size() - 1;
        int var5 = -1;
        while (var3 <= var4) {
            int var6 = var3 + var4 >>> 1;
            if (this.words.get(var6).start <= var1) {
                var5 = var6;
                var3 = var6 + 1;
            } else {
                var4 = var6 - 1;
            }
        }
        return var5 >= 0 && var1 < this.words.get(var5).end ? var5 : -1;
    }

    public TimedLyrics phrases() {
        ArrayList<Word> words = new ArrayList();
        int var2 = 0;
        while (var2 < this.words.size()) {
            Word word = this.words.get(var2++);
            StringBuilder textBuilder = new StringBuilder(word.text);
            long end = word.end;
            while (var2 < this.words.size() && 
                var2 > 0 && 
                textBuilder.length() + this.words.get(var2).text.length() < 25 && 
                this.words.get(var2).start - end <= 80L && 
                this.words.get(var2).end - word.start <= 1600L && 
                !textBuilder.toString()
                .matches(".*[.!?,;:]$")) {
                Word word2 = this.words.get(var2++);
                textBuilder.append(' ').append(word2.text);
                end = word2.end;
            }
            words.add(new Word(word.start, end, textBuilder.toString()));
        }
        TimedLyrics timedLyrics = new TimedLyrics(words);
        timedLyrics.approximate = this.approximate;
        return timedLyrics;
    }

    public boolean beginsLine(long var1) {
        return this.lineStarts.contains(var1);
    }

    private static boolean appendWords(List<Word> words, long var1, long var3, String var5) {
        if (!var5.isBlank() && var3 > var1) {
            String[] values = var5.split("\\s+");
            int var7 = Arrays.stream(values).mapToInt(var0x -> Math.max(2, var0x.codePointCount(0, var0x.length()))).sum();
            int var8 = 0;
            for (String text : values) {
                long start = var1 + (var3 - var1) * var8 / var7;
                var8 += Math.max(2, text.codePointCount(0, text.length()));
                words.add(new Word(start, var1 + (var3 - var1) * var8 / var7, text));
            }
            return values.length > 1;
        } else {
            return false;
        }
    }

    public boolean approximate() {
        return this.approximate;
    }

    public static TimedLyrics plain(String var0, long var1) {
        if (var0 != null && !var0.isBlank() && var0.length() <= 500000 && var1 > 0L) {
            String[] values = var0.strip().split("\\s+");
            ArrayList<Word> words = new ArrayList();
            for (int index = 0; index < values.length; index++) {
                words.add(new Word(var1 * index / values.length, var1 * (index + 1) / values.length, values[index]));
            }
            TimedLyrics timedLyrics = new TimedLyrics(words);
            timedLyrics.approximate = true;
            return timedLyrics;
        } else {
            return empty();
        }
    }

    public static TimedLyrics empty() {
        return new TimedLyrics(List.of());
    }

    public List<Word> words() {
        return this.words;
    }

    public static TimedLyrics parse(String var0, long var1) {
        if (var0 != null && var0.length() <= 500000) {
            ArrayList<Line> lines = new ArrayList();
            Matcher matcher = Pattern.compile("\\[offset:([+-]?\\d+)]", 2).matcher(var0);
            long var5 = matcher.find() ? Long.parseLong(matcher.group(1)) : 0L;
            for (String var10 : var0.split("\\R")) {
                Matcher matcher2 = STAMP.matcher(var10);
                ArrayList<Long> list = new ArrayList();
                int var13;
                for (var13 = 0; matcher2.find(); var13 = matcher2.end()) {
                    String var14 = matcher2.group(3);
                    long var15 = var14 == null ? 0L : Long.parseLong((var14 + "000").substring(0, 3));
                    list.add(Long.parseLong(matcher2.group(1)) * 60000L + Long.parseLong(matcher2.group(2)) * 1000L + var15 - var5);
                }
                String text = var10.substring(var13).strip();
                for (long var16 : list) {
                    lines.add(new Line(Math.max(0L, var16), text));
                }
            }
            lines.sort(Comparator.comparingLong(Line::time));
            ArrayList list2 = new ArrayList();
            HashSet<Long> set = new HashSet();
            boolean approximate = false;
            for (int index = 0; index < lines.size(); index++) {
                Line line = (Line) lines.get(index);
                if (!line.text.isBlank()) {
                    long var31 = index + 1 < lines.size() ? ((Line) lines.get(index + 1)).time : Math.min(var1 > 0L ? var1 : Long.MAX_VALUE, line.time + 4000L);
                    if (var31 > line.time) {
                        int var33 = list2.size();
                        Matcher matcher3 = WORD_STAMP.matcher(line.text);
                        ArrayList<Line> lines2 = new ArrayList();
                        int var17 = 0;
                        long time = line.time;
                        boolean var20;
                        for (var20 = false; matcher3.find(); var17 = matcher3.end()) {
                            var20 = true;
                            String text2 = line.text.substring(var17, matcher3.start()).strip();
                            if (!text2.isEmpty()) {
                                lines2.add(new Line(time, text2));
                            }
                            String var22 = matcher3.group(3);
                            time = Math.max(0L, Long.parseLong(matcher3.group(1)) * 60000L + Long.parseLong(matcher3.group(2)) * 1000L + (var22 == null ? 0L : Long.parseLong((var22 + "000").substring(0, 3))) - var5);
                        }
                        if (var20) {
                            lines2.add(new Line(time, line.text.substring(var17).strip()));
                            for (int index2 = 0; index2 < lines2.size(); index2++) {
                                Line line2 = (Line) lines2.get(index2);
                                long var23 = index2 + 1 < lines2.size() ? ((Line) lines2.get(index2 + 1)).time : var31;
                                approximate |= appendWords(list2, line2.time, Math.min(var31, var23), line2.text);
                            }
                        } else {
                            approximate |= appendWords(list2, line.time, Math.min(var31, line.time + 8000L), line.text);
                        }
                        if (list2.size() > var33) {
                            set.add(((Word) list2.get(var33)).start());
                        }
                    }
                }
            }
            list2.sort(Comparator.comparingLong(Word::start));
            TimedLyrics timedLyrics = new TimedLyrics(list2);
            timedLyrics.approximate = approximate;
            timedLyrics.lineStarts = Set.copyOf(set);
            return timedLyrics;
        } else {
            return empty();
        }
    }

    private TimedLyrics(List<Word> words) {
        this.words = List.copyOf(words);
    }

    record Line(long time, String text) {
    }

    public record Word(long start, long end, String text) {
    }
}
