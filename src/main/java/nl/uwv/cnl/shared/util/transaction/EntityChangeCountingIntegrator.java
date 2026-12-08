package nl.uwv.cnl.shared.util.transaction;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.spi.BootstrapContext;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.integrator.spi.Integrator;
import org.hibernate.service.spi.SessionFactoryServiceRegistry;
import org.jspecify.annotations.NonNull;

@Slf4j
public final class EntityChangeCountingIntegrator implements Integrator {

    @Override
    public void integrate(@NonNull Metadata metadata, @NonNull BootstrapContext bootstrapContext, SessionFactoryImplementor sessionFactory) {
        log.info("Registering Hibernate entity-change listeners");

        EventListenerRegistry registry = sessionFactory.getServiceRegistry().getService(EventListenerRegistry.class);

        EntityChangeCountingListener listener = new EntityChangeCountingListener();

        if (registry != null) {
            registry.appendListeners(EventType.POST_INSERT, listener);
            registry.appendListeners(EventType.POST_UPDATE, listener);
            registry.appendListeners(EventType.POST_DELETE, listener);
        } else {
            log.warn("No event listener registry!");
        }
    }

    @Override
    public void disintegrate(@NonNull SessionFactoryImplementor sessionFactory, @NonNull SessionFactoryServiceRegistry serviceRegistry) {
        // Nothing to do.
    }
}
