package klodovka.klaifmvp.i18n;

import java.util.Map;

public final class OptionTranslations {

    private static final Map<String, String> RU_TO_EN = Map.ofEntries(
        Map.entry("Ищет вагонетки с сундуком под картой и складывает ключи в /ec", "Searches for minecart chests under the world and deposits keys into /ec"), 
        Map.entry("Ищет древние обломки в аду под бедроком и добывает их", "Searches for ancient debris under nether bedrock and mines them"), 
        Map.entry("Тики", "Ticks"), 
        Map.entry("Задержка шага", "Step Delay"), 
        Map.entry("Пауза отката", "Rollback Pause"), 
        Map.entry("Складывать в /ec", "Deposit To /ec"), 
        Map.entry("Золотые яблоки", "Golden Apples"), 
        Map.entry("Зачарованные яблоки", "Enchanted Golden Apples"), 
        Map.entry("Карты-ключи (Бирки)", "Key Card (Nametag)"), 
        Map.entry("Возврат при выключении", "Return On Disable"), 
        Map.entry("Уведомления в чат", "Chat Notify"), 
        Map.entry("Профиль", "Profile"), 
        Map.entry("Подписка", "Subscription"), 
        Map.entry("Не указана", "Not specified"), 
        Map.entry("Данные аккаунта недоступны", "Account details unavailable"), 
        Map.entry("Вид ClickGUI", "ClickGUI layout"), 
        Map.entry("Как открывается меню модулей", "Choose how the module menu opens"), 
        Map.entry("Колонки категорий по экрану", "Category columns across the screen"), 
        Map.entry("Окно с категориями слева", "Window with categories on the left"), 
        Map.entry("Тема", "Theme"), 
        Map.entry("Акцентный цвет меню", "Menu accent color"), 
        Map.entry("Тёмный", "Dark"), 
        Map.entry("Светлый", "Light"), 
        Map.entry("Анимация фона", "Background animation"), 
        Map.entry("Язык интерфейса", "Interface language"), 
        Map.entry("Применяется в CS Gui и DropDown", "Applies to CS Gui and DropDown"), 
        Map.entry("Поиск модуля", "Search modules"), 
        Map.entry("Нет", "None"), 
        Map.entry("Бинд", "Bind"), 
        Map.entry("Сбросить настройки", "Reset settings"), 
        Map.entry("Только криты", "Only criticals"), 
        Map.entry("Бить только при падении", "Attack only while falling"), 
        Map.entry("Криты при прыжке, обычные удары на земле", "Crits when jumping, normal hits on ground"), 
        Map.entry("Плавно возвращать взгляд после потери цели", "Smoothly restore view after losing target"), 
        Map.entry("Случайно менять момент готовности удара", "Randomize attack timing"), 
        Map.entry("Разрешать удары сквозь препятствия", "Allow attacks through walls"), 
        Map.entry("Использовать топор против щита", "Use an axe against shields"), 
        Map.entry("Опускать свой щит перед ударом", "Lower your shield before attacking"), 
        Map.entry("Настройки", "Settings"), 
        Map.entry("Настройки AutoBuy", "AutoBuy settings"), 
        Map.entry("Включить Parser", "Enable parser"), 
        Map.entry("Выключить Parser", "Disable parser"), 
        Map.entry("Все", "All"), 
        Map.entry("Броня", "Armor"), 
        Map.entry("Талисманы", "Talismans"), 
        Map.entry("Сферы", "Spheres"), 
        Map.entry("Зелья", "Potions"), 
        Map.entry("Донат зелья", "Donor potions"), 
        Map.entry("Расходники", "Consumables"), 
        Map.entry("Оружие & Инструменты", "Weapons & Tools"), 
        Map.entry("Разное", "Other"), 
        Map.entry("Ещё", "More"), 
        Map.entry("Поиск", "Search"), 
        Map.entry("История покупок", "Purchase history"), 
        Map.entry("Ничего не найдено", "Nothing found"), 
        Map.entry("до", "up to"), 
        Map.entry("Очистить", "Clear"), 
        Map.entry("История покупок пуста", "Purchase history is empty"), 
        Map.entry("Предмет", "Item"), 
        Map.entry("[Ошибка] ", "[Error] "), 
        Map.entry("Сервер", "Server"), 
        Map.entry("Цены и названия лотов под выбранный сервер", "Prices and listings for the selected server"), 
        Map.entry("Автоматическая покупка выбранных предметов", "Automatically buy selected items"), 
        Map.entry("Парсер аукциона", "Auction parser"), 
        Map.entry("Обновлять и перелистывать лоты", "Refresh and browse listings"), 
        Map.entry("Звук при покупке", "Purchase sound"), 
        Map.entry("Звуковой сигнал после покупки предмета", "Play a sound after buying an item"), 
        Map.entry("Показывать название и стоимость купленного предмета", "Show purchased item and price"), 
        Map.entry("Закрывать аукцион", "Close auction"), 
        Map.entry("Закрывать окно после покупки", "Close the window after purchase"), 
        Map.entry("Задержка покупки", "Purchase delay"), 
        Map.entry("Учитывать прочность (без починки)", "Check durability (without Mending)"), 
        Map.entry("Не покупать предметы с низкой прочностью", "Skip low durability items"), 
        Map.entry("Мин. прочность (без починки)", "Min. durability (without Mending)"), 
        Map.entry("Менять анархию", "Switch anarchy server"), 
        Map.entry("Каждые 7 минут менять анархию и открывать /ah", "Switch server and open /ah every 7 minutes"), 
        Map.entry("Авто-парсинг каждые 5 мин", "Auto parse every 5 min"), 
        Map.entry("Периодически обновлять цены", "Update prices periodically"), 
        Map.entry("Процент парсера", "Parser percentage"), 
        Map.entry("Подробная информация о работе в чате", "Detailed activity in chat"), 
        Map.entry("Турбо-режим", "Turbo mode"), 
        Map.entry("Ускоренная отправка кликов", "Send clicks faster"), 
        Map.entry("Мгновенная реакция", "Instant reaction"), 
        Map.entry("Реагировать на появление лота сразу", "React as soon as an item appears"), 
        Map.entry("Авто-обновление", "Auto refresh"), 
        Map.entry("Обновлять страницу аукциона", "Refresh the auction page"), 
        Map.entry("Случайная задержка кликов", "Random click delay"), 
        Map.entry("Сообщать о покупках", "Report purchases"), 
        Map.entry("Показывать сообщение о покупке в чате", "Show purchases in chat"), 
        Map.entry("Проверка покупки", "Purchase verification"), 
        Map.entry("Проверять результат покупки", "Verify purchase result"), 
        Map.entry("Логи отказов", "Rejection log"), 
        Map.entry("Записывать отклонённые лоты", "Log rejected listings"), 
        Map.entry("Конфиги", "Configs"), 
        Map.entry("Новый конфиг", "New config"), 
        Map.entry("Название конфига", "Config name"), 
        Map.entry("Сохранить", "Save"), 
        Map.entry("Из облака", "From cloud"), 
        Map.entry("Облако пока не подключено", "Cloud is not connected yet"), 
        Map.entry("Загрузить по коду", "Load by code"), 
        Map.entry("не в облаке", "local only"), 
        Map.entry("Да?", "Yes?"), 
        Map.entry("В облако", "To cloud"), 
        Map.entry("Загрузить", "Load"), 
        Map.entry("Сохранённых конфигов пока нет", "No saved configs yet"), 
        Map.entry("Локальный конфиг", "Local config"), 
        Map.entry("Косметика", "Cosmetics"), 
        Map.entry("Шляпы", "Hats"), 
        Map.entry("Крылья", "Wings"), 
        Map.entry("Рюкзаки", "Backpacks"), 
        Map.entry("Плащи", "Capes"), 
        Map.entry("Питомцы", "Pets"), 
        Map.entry("3D скины", "3D skins"), 
        Map.entry("Очки", "Glasses"), 
        Map.entry("На себя", "Self"), 
        Map.entry("На друзей", "Friends"), 
        Map.entry("На остальных", "Others"), 
        Map.entry("ГЛАВНОЕ", "MAIN"), 
        Map.entry("ОБЩЕЕ", "GENERAL"), 
        Map.entry("ПРОЧЕЕ", "OTHER"), 
        Map.entry("Включено", "Enabled"), 
        Map.entry("Поиск в категории", "Search category"), 
        Map.entry("Тут пока-что пусто :(", "Nothing here yet :("), 
        Map.entry("Предпросмотр", "Preview"), 
        Map.entry("Предпросмотр в игре", "In-game preview"), 
        Map.entry("Показывать косметику", "Show cosmetics"), 
        Map.entry("Конфиг сохранён", "Config saved"), 
        Map.entry("Конфиг удалён", "Config deleted"), 
        Map.entry("Конфиг загружен", "Config loaded"), 
        Map.entry("Не удалось удалить конфиг", "Could not delete config"), 
        Map.entry("Не удалось загрузить конфиг", "Could not load config"), 
        Map.entry("Не удалось открыть папку конфигов", "Could not open config folder"), 
        Map.entry("Имя: 1-32 символа, латиница, цифры, _ или -", "Name: 1-32 Latin letters, numbers, _ or -"), 
        Map.entry("100% (по минимальной цене)", "100% (at minimum price)"));

    private static final Map<String, String> EN_TO_RU = Map.ofEntries(
        Map.entry("Ticks", "Тики"), 
        Map.entry("Step Delay", "Задержка шага"), 
        Map.entry("Rollback Pause", "Пауза отката"), 
        Map.entry("Deposit To /ec", "Складывать в /ec"), 
        Map.entry("Golden Apple", "Золотые яблоки"), 
        Map.entry("Golden Apples", "Золотые яблоки"), 
        Map.entry("Enchanted Gapple", "Зачарованные яблоки"), 
        Map.entry("Enchanted Golden Apple", "Зачарованные яблоки"), 
        Map.entry("Key Card (Nametag)", "Карты-ключи (Бирки)"), 
        Map.entry("Key Card (Бирка)", "Карты-ключи (Бирки)"), 
        Map.entry("Return On Disable", "Возврат при выключении"), 
        Map.entry("Chat Notify", "Уведомления в чат"), 
        Map.entry("Combat", "Бой"), 
        Map.entry("Movement", "Движение"), 
        Map.entry("Visuals", "Визуал"), 
        Map.entry("Player", "Игрок"), 
        Map.entry("Misc", "Разное"), 
        Map.entry("PVE", "ПВЕ"));

    private OptionTranslations() {
    }

    public static String display(String var0) {
        if (var0 == null) {
            return "";
        } else if (Language.isRussian()) {
            return EN_TO_RU.getOrDefault(var0, var0);
        } else {
            String var1 = RU_TO_EN.get(var0);
            if (var1 != null) {
                return var1;
            } else if (var0.matches("\\d+ модулей")) {
                return var0.replace(" модулей", " modules");
            } else if (var0.matches("\\d+ предметов · выбран [01]")) {
                return var0.replace(" предметов · выбран ", " items · selected ");
            } else if (var0.matches("\\d+ конфигов · локальное хранение")) {
                return var0.replace(" конфигов · локальное хранение", " configs · stored locally");
            } else if (var0.startsWith("Осталось ") && var0.endsWith(" дней")) {
                return var0.replace("Осталось ", "Remaining: ").replace(" дней", " days");
            } else if (var0.startsWith("до ")) {
                return "until " + var0.substring(3);
            } else if (var0.startsWith("История покупок · ")) {
                return var0.replace("История покупок · ", "Purchase history · ").replace(" покупок", " purchases");
            } else {
                int var2 = var0.indexOf(" · ");
                if (var2 > 0 && var0.endsWith(" включено")) {
                    String orDefault = RU_TO_EN.getOrDefault(var0.substring(0, var2), var0.substring(0, var2));
                    return orDefault + var0.substring(var2).replace(" из ", " of ").replace(" включено", " enabled");
                } else if (var0.matches("\\d+ мс")) {
                    return var0.replace(" мс", " ms");
                } else if (var0.endsWith("% · с починкой - любая прочность")) {
                    return var0.replace(" · с починкой - любая прочность", " · any durability with Mending");
                } else if (var0.contains("% от мин. цены (дешевле на ")) {
                    return var0.replace("% от мин. цены (дешевле на ", "% of minimum price (cheaper by ");
                } else if (var0.startsWith("Продавец: ")) {
                    return var0.replace("Продавец: ", "Seller: ");
                } else if (var0.startsWith("[Ошибка] ")) {
                    return var0.replace("[Ошибка] ", "[Error] ");
                } else {
                    return var0.startsWith("Нажми ещё раз, чтобы удалить «") ? var0.replace("Нажми ещё раз, чтобы удалить «", "Click again to delete “")
                        .replace("»", "”") : var0;
                }
            }
        }
    }
}
