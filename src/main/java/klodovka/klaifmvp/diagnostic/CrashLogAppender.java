package klodovka.klaifmvp.diagnostic;

import java.time.Instant;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

public final class CrashLogAppender extends AbstractAppender {

    public void append(LogEvent event) {
        if (!CrashDiagnostics.isWriting() && event.getLevel().isMoreSpecificThan(Level.INFO)) {
            String var2 = event.getMessage() == null ? "" : event.getMessage().getFormattedMessage();
            CrashLogBuffer.append(Instant.ofEpochMilli(event.getTimeMillis()) + " [" + event.getThreadName() + "/" + event.getLevel() + "] " + event.getLoggerName() + ": ", var2);
            if (event.getLevel().isMoreSpecificThan(Level.ERROR)) {
                if (event.getThrown() != null || event.getLevel() == Level.FATAL || var2.contains("daamky:")) {
                    CrashDiagnostics.recordError(event.getThrown(), event.getLoggerName() + " / " + event.getThreadName() + ": " + var2);
                }
            }
        }
    }

    public static void install() {
        if (LogManager.getContext(false) instanceof LoggerContext loggerContext) {
            CrashLogAppender crashLogAppender = new CrashLogAppender();
            crashLogAppender.start();
            loggerContext.getRootLogger().addAppender(crashLogAppender);
        }
    }

    private CrashLogAppender() {
        super("DaamkyCrashReports", null, null, true, Property.EMPTY_ARRAY);
    }
}
