package nl.uwv.cnl.shared.util.transaction;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;

class EntityChangeTransactionLogTest {

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.getResourceMap().keySet()
                .forEach(TransactionSynchronizationManager::unbindResourceIfPossible);
    }

    @Test
    void logsCountsOnTransactionCommitAndUnbindsResource() {
        Logger logger = (Logger) LoggerFactory.getLogger(EntityChangeTransactionLog.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            TransactionSynchronizationManager.initSynchronization();

            EntityChangeTransactionLog.incrementInsert();
            EntityChangeTransactionLog.incrementInsert();
            EntityChangeTransactionLog.incrementUpdate();
            EntityChangeTransactionLog.incrementDelete();

            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            }

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anyMatch(msg -> msg.contains("JPA transaction committed: inserts=2, updates=1, deletes=1, total=4"));
            assertThat(TransactionSynchronizationManager.getResourceMap()).isEmpty();
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void logsCountsOnTransactionRollbackAndUnbindsResource() {
        Logger logger = (Logger) LoggerFactory.getLogger(EntityChangeTransactionLog.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            TransactionSynchronizationManager.initSynchronization();
            EntityChangeTransactionLog.incrementUpdate();

            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anyMatch(msg -> msg.contains("JPA transaction rolled back: inserts=0, updates=1, deletes=0, total=1"));
            assertThat(TransactionSynchronizationManager.getResourceMap()).isEmpty();
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void warnsWhenMutationOccursOutsideActiveTransaction() {
        Logger logger = (Logger) LoggerFactory.getLogger(EntityChangeTransactionLog.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            EntityChangeTransactionLog.incrementInsert();

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anyMatch(msg -> msg.contains("Entity mutation observed without active Spring transaction"));
        } finally {
            logger.detachAppender(appender);
        }
    }
}
