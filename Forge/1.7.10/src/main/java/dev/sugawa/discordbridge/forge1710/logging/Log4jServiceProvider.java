package dev.sugawa.discordbridge.forge1710.logging;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.apache.logging.log4j.LogManager;
import org.slf4j.ILoggerFactory;
import org.slf4j.IMarkerFactory;
import org.slf4j.Logger;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.BasicMDCAdapter;
import org.slf4j.helpers.BasicMarkerFactory;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;
import org.slf4j.spi.MDCAdapter;
import org.slf4j.spi.SLF4JServiceProvider;

/** 追加のLog4j実装を持ち込まず, Forgeの既存Log4jへcoreのログを渡す. */
public final class Log4jServiceProvider implements SLF4JServiceProvider {
    private final ConcurrentMap<String, Logger> loggers = new ConcurrentHashMap<>();
    private final ILoggerFactory factory = name -> loggers.computeIfAbsent(name, Adapter::new);
    private final IMarkerFactory markers = new BasicMarkerFactory();
    private final MDCAdapter mdc = new BasicMDCAdapter();

    @Override
    public ILoggerFactory getLoggerFactory() {
        return factory;
    }

    @Override
    public IMarkerFactory getMarkerFactory() {
        return markers;
    }

    @Override
    public MDCAdapter getMDCAdapter() {
        return mdc;
    }

    @Override
    public String getRequestedApiVersion() {
        return "2.0.99";
    }

    @Override
    public void initialize() {}

    private static final class Adapter extends LegacyAbstractLogger {
        private static final long serialVersionUID = 1L;
        private final org.apache.logging.log4j.Logger delegate;

        /** Forgeで同じ名前のロガーを取得する. */
        Adapter(String name) {
            this.name = name;
            delegate = LogManager.getLogger(name);
        }

        @Override
        public boolean isTraceEnabled() {
            return delegate.isTraceEnabled();
        }

        @Override
        public boolean isDebugEnabled() {
            return delegate.isDebugEnabled();
        }

        @Override
        public boolean isInfoEnabled() {
            return delegate.isInfoEnabled();
        }

        @Override
        public boolean isWarnEnabled() {
            return delegate.isWarnEnabled();
        }

        @Override
        public boolean isErrorEnabled() {
            return delegate.isErrorEnabled();
        }

        @Override
        protected String getFullyQualifiedCallerName() {
            return Adapter.class.getName();
        }

        @Override
        protected void handleNormalizedLoggingCall(
                Level level, Marker marker, String message, Object[] arguments, Throwable failure) {
            FormattingTuple formatted = MessageFormatter.arrayFormat(message, arguments, failure);
            switch (level) {
                case TRACE -> delegate.trace(formatted.getMessage(), formatted.getThrowable());
                case DEBUG -> delegate.debug(formatted.getMessage(), formatted.getThrowable());
                case INFO -> delegate.info(formatted.getMessage(), formatted.getThrowable());
                case WARN -> delegate.warn(formatted.getMessage(), formatted.getThrowable());
                case ERROR -> delegate.error(formatted.getMessage(), formatted.getThrowable());
            }
        }
    }
}
