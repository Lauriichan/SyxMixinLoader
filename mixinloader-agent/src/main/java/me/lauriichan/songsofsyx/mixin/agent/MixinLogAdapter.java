package me.lauriichan.songsofsyx.mixin.agent;

import java.util.logging.Logger;

import org.spongepowered.asm.logging.Level;
import org.spongepowered.asm.logging.LoggerAdapterAbstract;

public final class MixinLogAdapter extends LoggerAdapterAbstract {

    private static final java.util.logging.Level FATAL = java.util.logging.Level.SEVERE;
    private static final java.util.logging.Level ERROR = java.util.logging.Level.SEVERE;
    private static final java.util.logging.Level WARN = java.util.logging.Level.WARNING;
    private static final java.util.logging.Level INFO = java.util.logging.Level.INFO;
    private static final java.util.logging.Level DEBUG = java.util.logging.Level.FINE;
    private static final java.util.logging.Level TRACE = java.util.logging.Level.FINER;

    private static final java.util.logging.Level[] LEVELS = {
        FATAL,
        ERROR,
        WARN,
        INFO,
        DEBUG,
        TRACE
    };

    private final Logger logger;

    protected MixinLogAdapter(String name) {
        super(name);
        this.logger = name == null || name.isBlank() ? Logger.getGlobal() : Logger.getLogger(name);
    }

    @Override
    public String getType() {
        return "java.util.logging Log Adapter";
    }

    @Override
    public void catching(Level level, Throwable t) {
        this.warn("Catching {}: {}", t.getClass().getName(), t.getMessage(), t);
    }

    @Override
    public void debug(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(DEBUG, formatted.getMessage());
        } else {
            this.logger.log(DEBUG, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void debug(String message, Throwable t) {
        this.logger.log(DEBUG, message, t);
    }

    @Override
    public void error(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(ERROR, formatted.getMessage());
        } else {
            this.logger.log(ERROR, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void error(String message, Throwable t) {
        this.logger.log(ERROR, message, t);
    }

    @Override
    public void fatal(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(FATAL, formatted.getMessage());
        } else {
            this.logger.log(FATAL, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void fatal(String message, Throwable t) {
        this.logger.log(FATAL, message, t);
    }

    @Override
    public void info(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(INFO, formatted.getMessage());
        } else {
            this.logger.log(INFO, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void info(String message, Throwable t) {
        this.logger.log(INFO, message, t);
    }

    @Override
    public void log(Level level, String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(LEVELS[level.ordinal()], formatted.getMessage());
        } else {
            this.logger.log(LEVELS[level.ordinal()], formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void log(Level level, String message, Throwable t) {
        this.logger.log(LEVELS[level.ordinal()], message, t);
    }

    @Override
    public <T extends Throwable> T throwing(T t) {
        this.warn("Throwing {}: {}", t.getClass().getName(), t.getMessage(), t);
        return t;
    }

    @Override
    public void trace(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(TRACE, formatted.getMessage());
        } else {
            this.logger.log(TRACE, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void trace(String message, Throwable t) {
        this.logger.log(TRACE, message, t);
    }

    @Override
    public void warn(String message, Object... params) {
        FormattedMessage formatted = new FormattedMessage(message, params);
        if (formatted.hasThrowable()) {
            this.logger.log(WARN, formatted.getMessage());
        } else {
            this.logger.log(WARN, formatted.getMessage(), formatted.getThrowable());
        }
    }

    @Override
    public void warn(String message, Throwable t) {
        this.logger.log(WARN, message, t);
    }

}
