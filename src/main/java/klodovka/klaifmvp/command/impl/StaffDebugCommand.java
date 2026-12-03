package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.StaffCheckerRWModule;

public final class StaffDebugCommand extends Command {

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            StaffCheckerRWModule enabled = ModuleManager.INSTANCE.getEnabled(StaffCheckerRWModule.class);
            if (enabled == null) {
                ChatMessages.error("Сначала включи StaffCheckerRW.");
                return 0;
            } else {
                try {
                    ChatMessages.info("Диагностика стаффа сохранена: " + enabled.exportDiagnostics());
                    return 1;
                } catch (RuntimeException | IOException failure) {
                    ChatMessages.error("Не удалось сохранить диагностику стаффа: " + failure.getClass().getSimpleName());
                    return 0;
                }
            }
        });
    }

    public StaffDebugCommand() {
        super("staffdebug", "Сохраняет локальную диагностику поиска стаффа");
    }
}
