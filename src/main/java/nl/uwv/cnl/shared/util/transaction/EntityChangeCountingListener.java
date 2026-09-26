package nl.uwv.cnl.shared.util.transaction;

import org.hibernate.event.spi.*;

public final class EntityChangeCountingListener
        implements PostInsertEventListener, PostUpdateEventListener, PostDeleteEventListener {

    @Override
    public void onPostInsert(PostInsertEvent event) {
        EntityChangeTransactionLog.incrementInsert();
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        EntityChangeTransactionLog.incrementUpdate();
    }

    @Override
    public void onPostDelete(PostDeleteEvent event) {
        EntityChangeTransactionLog.incrementDelete();
    }
}