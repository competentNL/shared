package nl.uwv.cnl.shared.util;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingAspectTest {

    @Test
    void testIsLoggingEnabledFor_whenClassesNotConfigured() {
        LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect();
        // classes is null
        aspect.init();
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
        
        // classes is empty
        ReflectionTestUtils.setField(aspect, "classes", Collections.emptyList());
        aspect.init();
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
        
        // classes is single empty string
        ReflectionTestUtils.setField(aspect, "classes", Collections.singletonList(""));
        aspect.init();
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
        
        ReflectionTestUtils.setField(aspect, "classes", Collections.singletonList("   "));
        aspect.init();
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
    }

    @Test
    void testIsLoggingEnabledFor_whenClassesConfigured() {
        LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect();
        ReflectionTestUtils.setField(aspect, "classes", Arrays.asList("LoggingAspectTest", "nl.uwv.cnl.shared.util.LoggingAspect"));
        aspect.init();
        
        // matches simple name
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
        
        // matches fully qualified name
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspect.class));
        
        // does not match other classes
        assertFalse(aspect.isLoggingEnabledFor(String.class));
    }

    @Test
    void testIsLoggingEnabledFor_whenWildcardConfigured() {
        LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect();
        ReflectionTestUtils.setField(aspect, "classes", Arrays.asList("*AspectTest", "nl.uwv.cnl.shared.util.*"));
        aspect.init();
        
        // matches wildcard simple name suffix (*AspectTest)
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspectTest.class));
        
        // matches package wildcard (nl.uwv.cnl.shared.util.*)
        assertTrue(aspect.isLoggingEnabledFor(LoggingAspect.class));
        
        // does not match because String is in java.lang
        assertFalse(aspect.isLoggingEnabledFor(String.class));
    }

    @Test
    void testIsLoggingEnabledFor_whenInnerClassWildcardConfigured() {
        LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect(
                0, Collections.singletonList("*$ClassWithLogging"));
        aspect.init();

        assertTrue(aspect.isLoggingEnabledFor(ClassWithLogging.class));
        assertFalse(aspect.isLoggingEnabledFor(ClassWithoutLoggingByDefault.class));
    }

    @Test
    void testMethodCallLoggingAspectDefaultSizeOmitsResult() {
        Logger logger = (Logger) LoggerFactory.getLogger(LoggingAspect.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect();
            aspect.init();

            ClassWithLogging target = new ClassWithLogging();
            AspectJProxyFactory factory = new AspectJProxyFactory(target);
            factory.addAspect(aspect);
            ClassWithLogging proxy = factory.getProxy();

            proxy.defaultLoggedMethod();

            assertTrue(listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("defaultLoggedMethod()")
                            && event.getFormattedMessage().contains(" - took ")));
            assertFalse(listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("result:")));
        } finally {
            logger.detachAppender(listAppender);
        }
    }

    @Test
    void testMethodCallLoggingAspectValueParameter() {
        Logger logger = (Logger) LoggerFactory.getLogger(LoggingAspect.class);
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);

        try {
            LoggingAspect.MethodCallLoggingAspect aspect = new LoggingAspect.MethodCallLoggingAspect();
            ReflectionTestUtils.setField(aspect, "size", 100);
            aspect.init();

            // Scenario 1: Class has @LogMethodCall
            ClassWithLogging target1 = new ClassWithLogging();
            AspectJProxyFactory factory1 = new AspectJProxyFactory(target1);
            factory1.addAspect(aspect);
            ClassWithLogging proxy1 = factory1.getProxy();

            // Should log defaultLoggedMethod
            listAppender.list.clear();
            proxy1.defaultLoggedMethod();
            boolean logged1 = listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("defaultLoggedMethod"));
            assertTrue(logged1, "defaultLoggedMethod should be logged");

            // Should NOT log explicitlyNotLoggedMethod
            listAppender.list.clear();
            proxy1.explicitlyNotLoggedMethod();
            boolean logged2 = listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("explicitlyNotLoggedMethod"));
            assertFalse(logged2, "explicitlyNotLoggedMethod should NOT be logged");

            // Scenario 2: Class has @LogMethodCall(false)
            ClassWithoutLoggingByDefault target2 = new ClassWithoutLoggingByDefault();
            AspectJProxyFactory factory2 = new AspectJProxyFactory(target2);
            factory2.addAspect(aspect);
            ClassWithoutLoggingByDefault proxy2 = factory2.getProxy();

            // Should NOT log defaultNotLoggedMethod
            listAppender.list.clear();
            proxy2.defaultNotLoggedMethod();
            boolean logged3 = listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("defaultNotLoggedMethod"));
            assertFalse(logged3, "defaultNotLoggedMethod should NOT be logged");

            // Should log explicitlyLoggedMethod
            listAppender.list.clear();
            proxy2.explicitlyLoggedMethod();
            boolean logged4 = listAppender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("explicitlyLoggedMethod"));
            assertTrue(logged4, "explicitlyLoggedMethod should be logged");

        } finally {
            logger.detachAppender(listAppender);
        }
    }

    @LogMethodCall
    public static class ClassWithLogging {
        public void defaultLoggedMethod() {}

        @LogMethodCall(false)
        public void explicitlyNotLoggedMethod() {}
    }

    @LogMethodCall(false)
    public static class ClassWithoutLoggingByDefault {
        public void defaultNotLoggedMethod() {}

        @LogMethodCall(true)
        public void explicitlyLoggedMethod() {}
    }
}
