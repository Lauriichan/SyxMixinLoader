package me.lauriichan.songsofsyx.mixin.agent;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;

public final class LogFormatter extends Formatter {

    public static final LogFormatter INSTANCE = new LogFormatter();
    
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("'['yyyy-MM-dd/HH-mm-ss.SSS']'").withZone(ZoneId.systemDefault());

    private LogFormatter() {
        if (INSTANCE != null) {
            throw new UnsupportedOperationException();
        }
    }
    
    @Override
    public String format(LogRecord record) {
        StringBuilder builder = new StringBuilder();
        builder.append(DATE_TIME.format(record.getInstant()));
        builder.append('[').append(record.getLoggerName()).append('/').append(record.getLevel().getName()).append("] ");
        builder.append(record.getMessage()).append("\n");
        if (record.getThrown() != null) {
            StringWriter stringWriter = new StringWriter();
            try (PrintWriter writer = new PrintWriter(stringWriter)) {
                record.getThrown().printStackTrace(writer);
            }
            builder.append(stringWriter.toString()).append("\n");
        }
        return builder.toString();
    }

}
