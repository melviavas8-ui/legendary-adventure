package klodovka.klaifmvp.irc;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.irc.IrcMessageParser.Event;

final class IrcPreview {

    private final List<Event> messages = new ArrayList<>();

    private long revision;

    private final String self;

    static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("daamky.irc.demo", "false"));

    static final List<String> FRIENDS = List.of("sarcHIK123", "sladostb", "VovanDirka");

    private void add(String role, String author, String recipient, String text) {
        if (this.messages.size() >= 500) {
            this.messages.removeFirst();
        }
        this.messages.add(new Event(role, author, recipient, text, System.currentTimeMillis(), !recipient.isEmpty()));
        this.revision++;
    }

    String self() {
        return this.self;
    }

    void send(String recipient, String var2) {
        this.add("User", this.self, recipient, var2.strip());
    }

    IrcPreview(String self) {
        this.self = self;
        this.add("Designer", "sarcHIK123", "", "Иногда хочется просто зайти в мир, включить любимую музыку и никуда не спешить. Сегодня как раз такой вечер.");
        this.add("Owner", "sladostb", "", "Давайте соберёмся у озера. Я нашёл красивое место для дома: рядом лес, горы и закат прямо над водой.");
        this.add("User", "VovanDirka", "", "Я с вами! Возьму дерево и фонари. Только оставьте мне место для маленькой террасы :)");
        this.add("Designer", "sarcHIK123", "", "Договорились. Построим мост до другого берега и потом посмотрим, куда ведёт тропинка за деревней.");
        this.add("Designer", "sarcHIK123", self, "Привет! Посмотри, как теперь смотрится чат. Хочется, чтобы он был спокойным и не отвлекал от игры.");
        this.add("User", self, "sarcHIK123", "Мне нравится. Особенно сиреневый акцент и эти маленькие аватары сверху.");
        this.add("Designer", "sarcHIK123", self, "Да, осталось проверить длинные сообщения и плавность прокрутки. Напиши что-нибудь — посмотрим вместе.");
        this.add("Owner", "sladostb", self, "Ты сегодня будешь в игре? Мы собираемся закончить дом возле озера.");
        this.add("User", self, "sladostb", "Скоро зайду. Что принести с собой?");
        this.add("Owner", "sladostb", self, "Возьми фонари и немного стекла. А ещё выбери место для своей комнаты — второй этаж пока свободен.");
        this.add("User", "VovanDirka", self, "Нашёл деревню за горами! Тут кузница и очень красивый вид на долину.");
        this.add("User", self, "VovanDirka", "Отлично, давай после стройки сходим туда вместе.");
        this.add("User", "VovanDirka", self, "Договорились. Я пока оставлю указатели вдоль дороги, чтобы мы точно не потерялись.");
    }

    long revision() {
        return this.revision;
    }

    List<Event> messages() {
        return List.copyOf(this.messages);
    }

    int avatar(String var1) {
        for (int index = 0; index < FRIENDS.size(); index++) {
            if (FRIENDS.get(index).equalsIgnoreCase(var1)) {
                return index;
            }
        }
        return 6;
    }
}
