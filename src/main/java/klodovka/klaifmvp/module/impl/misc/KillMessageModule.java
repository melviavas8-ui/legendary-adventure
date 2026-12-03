package klodovka.klaifmvp.module.impl.misc;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KillMessageModule extends Module {

    public final BooleanSetting clientTag;

    private static final long RESPONSE_WINDOW_MS = 5000L;

    private final Random random;

    private static final int DEATH_STATUS = 3;

    private final Deque<ChatAttempt> recentMessages = new ArrayDeque<>();

    private int lastKillMessage;

    private static final int TOTEM_STATUS = 35;

    private final Set<String> deadPlayers;

    private static final Logger LOGGER = LoggerFactory.getLogger(KillMessageModule.class);

    public final NumberSetting delay;

    private static final long KILL_AFTER_DUEL_DELAY_MS = 1800L;

    private static final List<String> TOTEM_POP_MESSAGES = List.of(
        "!{name}, эй даун че тотемы жмешь как баба -ez сосни хуйца", 
        "!{name}, але пидорас че тотемы теряешь -ez матуху твою ебал", 
        "!{name}, слышь еблан че тотемы жмешь -ez сосни хуец", 
        "!{name}, эй дебил че тотемы теряешь -ez хуй тебе в глотку", 
        "!{name}, слышь утырок че тотемы жмешь -ez мамка твоя в афк", 
        "!{name}, але даун минус тотем -ez сосни давай", 
        "!{name}, слышь пидор че тотем попнул -ez иди бате пососи", 
        "!{name}, эй петух минус {count}-й тотем -ez язык твой в жопу засунул", 
        "!{name}, але уебок че тотемы жмешь -ez мамку твою выебал", 
        "!{name}, слышь даун минус тотем -ez мамка твоя шлюха", 
        "!{name}, эй утырок че тотем проебал -ez батю твоего ебал", 
        "!{name}, але дебил че тотемы теряешь -ez маму те ебал пидор", 
        "!{name}, эй даун че тотемы жмешь -ez батя твой гей", 
        "!{name}, але пидорас минус тотем -ez язык твой в узел завязал", 
        "!{name}, слышь петух че тотем сдул -ez мать твою ебал", 
        "!{name}, еба тя расплющило жирнич", 
        "!{name}, Теперь я - Ютубер Омлет (◣_◢)", 
        "!{name}, FIX KD NN DOGGO", 
        "!{name}, Я играю на лайфхакерском конфиге от Шока (◣_◢)", 
        "!{name}, нищий улетел", 
        "!{name}, ХАХАХАХАХХАХА НИЩИЙ УЛЕТЕЛ (◣_◢)", 
        "!{name}, Желток в деле! Белок на пределе! (◣_◢)", 
        "!{name}, who (кто) you (ты) ватофак мен))", 
        "!{name}, better buy the superior hack!", 
        "!{name}, земля те землей хуй до чиста еденицей отлетел))", 
        "!{name}, 8====={Headshot beath]==0", 
        "!{name}, cya @ dog", 
        "!{name}, Я играю на вкуснейшем конфиге от Сладости", 
        "!{name}, как ты на пк накопил даже не знаю )))))))))", 
        "!{name}, ● Loading derank... ] 99.9%", 
        "!{name}, LIFEEEEHAAAACK BITCH!!! (◣_◢)", 
        "!{name}, AHAHAHHAAH (◣_◢)", 
        "!{name}, а у вас походу умирать это семейное)", 
        "!{name}, чао персик дозревай", 
        "!{name}, долбаеб иди башмачки в сундучок школьный собирай", 
        "!{name}, ботинок ебаный чо слетел", 
        "!{name}, братик маме привет передай", 
        "!{name}, не противник", 
        "!{name}, а ты че клоун???", 
        "!{name}, ты че там отлетел то?", 
        "!{name}, упал хуета ебаная , но в боди забрал да похуй все равно упал", 
        "!{name}, *DEAD* ливай с хвх (", 
        "!{name}, до связи башмак", 
        "!{name}, нищета глупейшая играть учись", 
        "!{name}, опущен сын твари", 
        "!{name}, сразу видно кфг иссуе мб конфиг у меня прикупишь ?", 
        "!{name}, животное аддон скачай а то падаешь", 
        "!{name}, сука не позорься и ливни", 
        "!{name}, улетел тапочек ебаный", 
        "!{name}, единицей свалился фуфлыжник", 
        "!{name}, зачем ты играешь тут безмозглый", 
        "!{name}, откисай сочняра", 
        "!{name}, свежий кабанчик", 
        "!{name}, до связи на подскоке кабанчик", 
        "!{name}, скажи маме сухарики купить долбаеб", 
        "!{name}, алло это скорая? тут такая ситуация парню который упал нужна скорая)", 
        "!{name}, ало ты мапу лузаешь дура очнись", 
        "!{name}, тяжело с кряком????", 
        "!{name}, ЕБУЧЕСТЬ ВТОРОГО РАЗРЯДА ВЫДВИЖЕНЕЦ ОТКИС", 
        "!{name}, але а противники то где???", 
        "!{name}, ты по легиту играешь ?", 
        "!{name}, ХУЕПРЫГАЛО ТУСОВОЧНОЕ КУДА ПОЛЕТЕЛО", 
        "!{name}, iq?", 
        "!{name}, ты то куда лезешь сын фантомного стационарного спец изолированого металлформовочного механизма", 
        "!{name}, Держи ✈ и лети нахуй !", 
        "!{name}, слишком сочный для daamky.technologies", 
        "!{name}, сьебался нахуй таракан усатый", 
        "!{name}, нахуй ты упал иди вставай и на завод", 
        "!{name}, не по сезону шуршишь фраер", 
        "!{name}, ИЗИ ЧМО ЕБАНОЕ", 
        "!{name}, ливай блять не позорься", 
        "!{name}, АХАХА УЛЕТЕЛ ЧМОШНИК", 
        "!{name}, 1 МАТЬ ЖАЛЬ", 
        "!{name}, на завод иди", 
        "!{name}, не не он опять упал на колени", 
        "!{name}, вставай заебал , завтра в школу", 
        "!{name}, гет гуд гет иди нахуй", 
        "!{name}, ну нет почему он ложится когда я прохожу", 
        "!{name}, у тебя ник нейм адео?", 
        "!{name}, парень тебе ник придумать?", 
        "!{name}, такой тупой :(", 
        "!{name}, нет нет этот крякер такой смешной", 
        "!{name}, приобрети мой кфг клоун", 
        "!{name}, ещё раз позови к себе на бекап", 
        "!{name}, ник нейм дориан(", 
        "!{name}, не пиши мне", 
        "!{name}, жаль конечно что против тебя играю, но куда деваться", 
        "!{name}, единичкой упал", 
        "!{name}, сынок зачем тебе это ?", 
        "!{name}, мне можно", 
        "!{name}, ты меня так заебал , ливни уже", 
        "!{name}, ничему жизнь не учит (", 
        "!{name}, я не понял, ты такой жирный потому что дошики каждый день жрешь?", 
        "!{name}, братка го я тебе бекап позову", 
        "!{name}, толстяк даже пройти спокойно не может", 
        "!{name}, все хуево братка, прикупи конфиг санчеза или виртуала хз", 
        "!{name}, изи", 
        "!{name}, АХАХА ПОШЕЛ НАХУЙ", 
        "!{name}, Иди посмотри nolove там ты научишься играть хотя бы долбоёб ебаный", 
        "!{name}, улетел в казахстан", 
        "!{name}, боже тебе не надоело быть мёртвым??", 
        "!{name}, owned by ХВХ ПОДМЫШКИ");

    public final BooleanSetting onTotemPop;

    private static final String CLIENT_TAG = " daamky_dlc";

    private String pendingKillName;

    private long lastMessageAt;

    public final BooleanSetting onKill = this.register(new BooleanSetting("On Kill", true));

    private int lastTotemMessage;

    private final Map<String, Integer> totemPops;

    private static final List<String> KILL_MESSAGES = List.of(
        "!{name}, еба тя расплющило жирнич", 
        "!{name}, Теперь я - Ютубер Омлет (◣_◢)", 
        "!{name}, FIX KD NN DOGGO", 
        "!{name}, Я играю на лайфхакерском конфиге от Шока (◣_◢)", 
        "!{name}, нищий улетел", 
        "!{name}, ХАХАХАХАХХАХА НИЩИЙ УЛЕТЕЛ (◣_◢)", 
        "!{name}, Желток в деле! Белок на пределе! (◣_◢)", 
        "!{name}, who (кто) you (ты) ватофак мен))", 
        "!{name}, better buy the superior hack!", 
        "!{name}, земля те землей хуй до чиста еденицей отлетел))", 
        "!{name}, 8====={Headshot beath]==0", 
        "!{name}, cya @ dog", 
        "!{name}, Я играю на вкуснейшем конфиге от Сладости", 
        "!{name}, как ты на пк накопил даже не знаю )))))))))", 
        "!{name}, THIS IS OMLEEEEEEET (◣◢)", 
        "!{name}, ● Loading derank... ] 99.9%", 
        "!{name}, LIFEEEEHAAAACK BITCH!!! (◣_◢)", 
        "!{name}, AHAHAHHAAH (◣_◢)", 
        "!{name}, а у вас походу умирать это семейное)", 
        "!{name}, чао персик дозревай", 
        "!{name}, долбаеб иди башмачки в сундучок школьный собирай", 
        "!{name}, ботинок ебаный чо слетел", 
        "!{name}, братик маме привет передай", 
        "!{name}, не противник", 
        "!{name}, а ты че клоун???", 
        "!{name}, ты че там отлетел то?", 
        "!{name}, упал хуета ебаная , но в боди забрал да похуй все равно упал", 
        "!{name}, *DEAD* ливай с хвх (", 
        "!{name}, до связи башмак", 
        "!{name}, нищета глупейшая играть учись", 
        "!{name}, опущен сын твари", 
        "!{name}, сразу видно кфг иссуе мб конфиг у меня прикупишь ?", 
        "!{name}, животное аддон скачай а то падаешь", 
        "!{name}, сука не позорься и ливни", 
        "!{name}, улетел тапочек ебаный", 
        "!{name}, единицей свалился фуфлыжник", 
        "!{name}, зачем ты играешь тут безмозглый", 
        "!{name}, откисай сочняра", 
        "!{name}, свежий кабанчик", 
        "!{name}, до связи на подскоке кабанчик", 
        "!{name}, скажи маме сухарики купить долбаеб", 
        "!{name}, алло это скорая? тут такая ситуация парню который упал нужна скорая)", 
        "!{name}, ало ты мапу лузаешь дура очнись", 
        "!{name}, тяжело с кряком????", 
        "!{name}, ЕБУЧЕСТЬ ВТОРОГО РАЗРЯДА ВЫДВИЖЕНЕЦ ОТКИС", 
        "!{name}, але а противники то где???", 
        "!{name}, ты по легиту играешь ?", 
        "!{name}, ХУЕПРЫГАЛО ТУСОВОЧНОЕ КУДА ПОЛЕТЕЛО", 
        "!{name}, iq?", 
        "!{name}, ты то куда лезешь сын фантомного стационарного спец изолированого металлформовочного механизма", 
        "!{name}, Держи ✈ и лети нахуй !", 
        "!{name}, слишком сочный для daamky.technologies", 
        "!{name}, сьебался нахуй таракан усатый", 
        "!{name}, нахуй ты упал иди вставай и на завод", 
        "!{name}, не по сезону шуршишь фраер", 
        "!{name}, ИЗИ ЧМО ЕБАНОЕ", 
        "!{name}, ливай блять не позорься", 
        "!{name}, АХАХА УЛЕТЕЛ ЧМОШНИК", 
        "!{name}, 1 МАТЬ ЖАЛЬ", 
        "!{name}, на завод иди", 
        "!{name}, не не он опять упал на колени", 
        "!{name}, вставай заебал , завтра в школу", 
        "!{name}, гет гуд гет иди нахуй", 
        "!{name}, ну нет почему он ложится когда я прохожу", 
        "!{name}, у тебя ник нейм адео?", 
        "!{name}, парень тебе ник придумать?", 
        "!{name}, такой тупой :(", 
        "!{name}, нет нет этот крякер такой смешной", 
        "!{name}, приобрети мой кфг клоун", 
        "!{name}, ещё раз позови к себе на бекап", 
        "!{name}, ник нейм дориан(", 
        "!{name}, не пиши мне", 
        "!{name}, жаль конечно что против тебя играю, но куда деваться", 
        "!{name}, единичкой упал", 
        "!{name}, сынок зачем тебе это ?", 
        "!{name}, мне можно", 
        "!{name}, ты меня так заебал , ливни уже", 
        "!{name}, ничему жизнь не учит (", 
        "!{name}, я не понял, ты такой жирный потому что дошики каждый день жрешь?", 
        "!{name}, братка го я тебе бекап позову", 
        "!{name}, толстяк даже пройти спокойно не может", 
        "!{name}, все хуево братка, прикупи конфиг санчеза или виртуала хз", 
        "!{name}, изи", 
        "!{name}, АХАХА ПОШЕЛ НАХУЙ", 
        "!{name}, Иди посмотри nolove там ты научишься играть хотя бы долбоёб ебаный", 
        "!{name}, улетел в казахстан", 
        "!{name}, боже тебе не надоело быть мёртвым??", 
        "!{name}, owned by ХВХ ПОДМЫШКИ", 
        "!{name}, эй даун че в ноги упал -ez бате твоему пососи", 
        "!{name}, але пидорас че в пол лег -ez маму те ебал в щи", 
        "!{name}, слышь уебок че сдох так быстро -ez хуй тебе на язык", 
        "!{name}, эй дебил на спавн улетел -ez мамку твою выебал", 
        "!{name}, але еблан че упал -ez сосни давай пидор", 
        "!{name}, слышь петух упал как тряпка -ez батя твой пидор", 
        "!{name}, эй даун в могилу лег -ez мать твою ебал", 
        "!{name}, але пидорас че на пол лег -ez хуй те в глотку пидор", 
        "!{name}, слышь утырок сдохни нахуй -ez маму те выебал", 
        "!{name}, эй дебил отлетел на спавн -ez сосни у бати своего", 
        "!{name}, але еблан сдох как бомж -ez язык твой нахуй послал пидор", 
        "!{name}, слышь петух че упал -ez мамка твоя шлюха", 
        "!{name}, эй даун че в ноги падаешь -ez хуй тебе в рот", 
        "!{name}, але пидорас откис в щи -ez батю твоего ебал", 
        "!{name}, слышь уебок на спавне посиди -ez мать твою выебал в щи", 
        "!{name}, эй дебил сосни и сдохни -ez сосни пидор ебанный", 
        "!{name}, але еблан отлетел в пол -ez маму те ебал", 
        "!{name}, слышь петух че в пол лег -ez хуй те в язык", 
        "!{name}, эй даун сдох как собака -ez мамка твоя в раунде", 
        "!{name}, але пидорас на респавн иди -ez батя твой гей пидор", 
        "!{name}, слышь утырок упал и не встал -ez мать твою ебал в щи", 
        "!{name}, але еблан че в ноги падаешь -ez маму те выебал", 
        "!{name}, слышь петух лег отдыхать -ez хуй те в рот пидор", 
        "!{name}, эй даун ez kill -ez мать твою ебал");

    public final BooleanSetting onlyTarget;

    private static final long KILL_DELAY_MARGIN_MS = 250L;

    private long messageSequence;

    private long pendingKillDueAt;

    private int pendingKillCount;

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null) {
            if (this.pendingKillName != null && System.currentTimeMillis() >= this.pendingKillDueAt) {
                long var4 = this.lastMessageAt;
                this.sendWhenReady(KILL_MESSAGES, this.pendingKillName, this.pendingKillCount);
                if (this.lastMessageAt != var4 || System.currentTimeMillis() - this.pendingKillDueAt > 5000L) {
                    this.pendingKillName = null;
                }
            }
            for (Player player2 : client.level.players()) {
                if (player2 != player) {
                    String pendingKillName = player2.getGameProfile().name();
                    String var7 = key(pendingKillName);
                    if (player2.isAlive() && player2.getHealth() > 0.0F) {
                        if (player2.getHealth() >= 5.0F) {
                            this.deadPlayers.remove(var7);
                        }
                    } else if (this.onKill.getValue() && !this.deadPlayers.contains(var7)) {
                        this.handleDeath(player, player2, pendingKillName);
                    }
                }
            }
        } else {
            this.clearState();
        }
    }

    public KillMessageModule() {
        super("KillMessage", "Sends a chat message after a kill or totem pop", ModuleCategory.MISC, -1);
        this.onTotemPop = this.register(new BooleanSetting("On Totem Pop", true));
        this.onlyTarget = this.register(new BooleanSetting("Only Target", true));
        this.clientTag = this.register(new BooleanSetting("Client Tag", true));
        this.delay = this.register(new NumberSetting("Message Delay", 1000.0, 200.0, 5000.0, 100.0, " ms"));
        this.totemPops = new HashMap<>();
        this.deadPlayers = new HashSet<>();
        this.random = new Random();
        this.lastTotemMessage = -1;
        this.lastKillMessage = -1;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clearState();
    }

    private boolean isTarget(LocalPlayer player, Player player2) {
        if (!this.onlyTarget.getValue()) {
            return true;
        } else if (AuraModule.target == player2) {
            return true;
        } else {
            AuraModule enabled = AuraModule.getEnabled();
            return enabled != null && enabled.getTarget() == player2 ? true : player.distanceToSqr(player2) <= 64.0;
        }
    }

    private void sendWhenReady(List<String> list, String var2, int var3) {
        long lastMessageAt = System.currentTimeMillis();
        long var6 = (long) this.delay.getValue().doubleValue();
        long var8 = Math.max(3000L, var6) + (list == KILL_MESSAGES ? 250L : 0L);
        if (lastMessageAt - this.lastMessageAt >= var8) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && player.connection != null && !list.isEmpty()) {
                int var12 = list == TOTEM_POP_MESSAGES ? this.lastTotemMessage : this.lastKillMessage;
                int lastTotemMessage;
                if (list.size() > 1 && var12 >= 0) {
                    int var14 = this.random.nextInt(list.size() - 1);
                    lastTotemMessage = var14 >= var12 ? var14 + 1 : var14;
                } else {
                    lastTotemMessage = this.random.nextInt(list.size());
                }
                if (list == TOTEM_POP_MESSAGES) {
                    this.lastTotemMessage = lastTotemMessage;
                } else {
                    this.lastKillMessage = lastTotemMessage;
                }
                String var18 = (String) list.get(lastTotemMessage);
                String text = var18.replace("{name}", var2).replace("{count}", String.valueOf(var3));
                if (list == TOTEM_POP_MESSAGES) {
                    while (text.startsWith("!")) {
                        text = text.substring(1);
                    }
                } else if (!text.startsWith("!")) {
                    text = "!" + text;
                }
                if (this.clientTag.getValue() && !text.endsWith(" daamky_dlc")) {
                    text = text + " daamky_dlc";
                }
                long id = ++this.messageSequence;
                this.recentMessages.removeIf(chatAttempt -> lastMessageAt - chatAttempt.time() > 5000L);
                this.recentMessages.addLast(new ChatAttempt(id, lastMessageAt, text));
                LOGGER.info("[KillMessage] SEND #{} type={} length={} text=\"{}\" unicode=[{}]", new Object[] { id, list == TOTEM_POP_MESSAGES ? "TOTEM" : "KILL", text.length(), text, unicodeSummary(text) });
                player.connection.sendChat(text);
                this.lastMessageAt = lastMessageAt;
            }
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            String string = clientboundSystemChatPacket.content().getString();
            long var4 = System.currentTimeMillis();
            Minecraft.getInstance().execute(() -> this.logChatResponse(string, var4));
        }
        if (event.getPhase() == Phase.PRE && event.getPacket() instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.player != null) {
                byte eventId = clientboundEntityEventPacket.getEventId();
                if (eventId == 35 || eventId == 3) {
                    client.execute(() -> {
                        if (client.level != null && client.player != null) {
                            if (clientboundEntityEventPacket.getEntity(client.level) instanceof Player player && player != client.player) {
                                String pendingKillName = player.getGameProfile().name();
                                if (!FriendManager.INSTANCE.isFriend(pendingKillName) && this.isTarget(client.player, player)) {
                                    String var7x = key(pendingKillName);
                                    if (eventId == 35 && this.onTotemPop.getValue()) {
                                        if (player.isAlive() && player.getHealth() > 0.0F && !this.deadPlayers.contains(var7x)) {
                                            int var8 = this.totemPops.merge(var7x, 1, Integer::sum);
                                            this.sendWhenReady(TOTEM_POP_MESSAGES, pendingKillName, var8);
                                        }
                                    } else if (eventId == 3 && this.onKill.getValue()) {
                                        this.handleDeath(client.player, player, pendingKillName);
                                    }
                                }
                            }
                        }
                    });
                }
            }
        }
    }

    private static String key(String var0) {
        return var0.toLowerCase(Locale.ROOT);
    }

    private void handleDeath(LocalPlayer player, Player player2, String pendingKillName) {
        String var4 = key(pendingKillName);
        if (!this.deadPlayers.contains(var4) && !FriendManager.INSTANCE.isFriend(pendingKillName) && this.isTarget(player, player2)) {
            this.deadPlayers.add(var4);
            int pendingKillCount = this.totemPops.getOrDefault(var4, 0);
            this.pendingKillName = pendingKillName;
            this.pendingKillCount = pendingKillCount;
            this.pendingKillDueAt = System.currentTimeMillis() + 1800L;
            LOGGER.info("[KillMessage] QUEUED KILL name={} dueIn={}ms", pendingKillName, 1800L);
            this.totemPops.remove(var4);
        }
    }

    @Override
    public void onEnable() {
        this.clearState();
        this.lastMessageAt = 0L;
        this.lastTotemMessage = -1;
        this.lastKillMessage = -1;
    }

    @Override
    public void onDisable() {
        this.clearState();
    }

    private void logChatResponse(String var1, long var2) {
        String var4 = var1.toLowerCase(Locale.ROOT);
        if (var4.contains("сообщение не отправлено") || 
            var4.contains("подожди") && 
            var4.contains("сообщением") || 
            var4.contains("недопустим") || 
            var4.contains("запрещённые символ") || 
            var4.contains("запрещенные символ")) {
            LOGGER.warn("[KillMessage] SERVER_RESPONSE text=\"{}\" (time correlation only)", var1);
            boolean var5 = false;
            for (ChatAttempt chatAttempt : this.recentMessages) {
                long var8 = var2 - chatAttempt.time();
                if (var8 >= 0L && var8 <= 5000L) {
                    var5 = true;
                    LOGGER.warn("[KillMessage] CANDIDATE #{} age={}ms text=\"{}\" unicode=[{}]", new Object[] { chatAttempt.id(), var8, chatAttempt.text(), unicodeSummary(chatAttempt.text()) });
                }
            }
            if (!var5) {
                LOGGER.warn("[KillMessage] No KillMessage send in the last {}ms; response may refer to another chat message", 5000L);
            }
        }
    }

    private static String unicodeSummary(String var0) {
        return var0.codePoints()
            .filter(var0x -> var0x > 127 || 
            Character.isISOControl(var0x))
            .distinct()
            .filter(var0x -> (var0x < 1040 || 
            var0x > 1103) && 
            var0x != 1025 && 
            var0x != 1105)
            .mapToObj(var0x -> String.format(Locale.ROOT, "U+%04X(%s)", var0x, Character.getName(var0x)))
            .collect(Collectors.joining(", "));
    }

    private void clearState() {
        this.recentMessages.clear();
        this.totemPops.clear();
        this.deadPlayers.clear();
        this.lastTotemMessage = -1;
        this.lastKillMessage = -1;
        this.pendingKillName = null;
        this.pendingKillCount = 0;
        this.pendingKillDueAt = 0L;
    }

    record ChatAttempt(long id, long time, String text) {
    }
}
