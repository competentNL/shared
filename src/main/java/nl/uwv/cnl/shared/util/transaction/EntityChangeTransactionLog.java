package nl.uwv.cnl.shared.util.transaction;

import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
public final class EntityChangeTransactionLog {

    private static final Object RESOURCE_KEY = EntityChangeTransactionLog.class.getName() + ".counts";

    private EntityChangeTransactionLog() {
    }

    public static void incrementInsert() {
        getOrCreate().inserted();
    }

    public static void incrementUpdate() {
        getOrCreate().updated();
    }

    public static void incrementDelete() {
        getOrCreate().deleted();
    }

    private static EntityChangeCounts getOrCreate() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("Entity mutation observed without active Spring transaction");
            return new EntityChangeCounts();
        }

        EntityChangeCounts existing =
                (EntityChangeCounts) TransactionSynchronizationManager.getResource(RESOURCE_KEY);

        if (existing != null) {
            return existing;
        }

        EntityChangeCounts counts = new EntityChangeCounts();
        TransactionSynchronizationManager.bindResource(RESOURCE_KEY, counts);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {
                        try {
                            if (status == STATUS_COMMITTED) {
                                log.info(
                                        "JPA transaction committed: inserts={}, updates={}, deletes={}, total={}",
                                        counts.inserts(),
                                        counts.updates(),
                                        counts.deletes(),
                                        counts.total()
                                );
                            } else {
                                log.warn(
                                        "JPA transaction rolled back: inserts={}, updates={}, deletes={}, total={}",
                                        counts.inserts(),
                                        counts.updates(),
                                        counts.deletes(),
                                        counts.total()
                                );
                            }
                        } finally {
                            TransactionSynchronizationManager.unbindResourceIfPossible(RESOURCE_KEY);
                        }
                    }
                }
        );

        return counts;
    }
}
