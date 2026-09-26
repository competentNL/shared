package nl.uwv.cnl.shared.util.transaction;

import java.util.concurrent.atomic.LongAdder;

final class EntityChangeCounts {

    private final LongAdder inserts = new LongAdder();
    private final LongAdder updates = new LongAdder();
    private final LongAdder deletes = new LongAdder();

    void inserted() {
        inserts.increment();
    }

    void updated() {
        updates.increment();
    }

    void deleted() {
        deletes.increment();
    }

    long inserts() {
        return inserts.sum();
    }

    long updates() {
        return updates.sum();
    }

    long deletes() {
        return deletes.sum();
    }

    long total() {
        return inserts() + updates() + deletes();
    }
}
