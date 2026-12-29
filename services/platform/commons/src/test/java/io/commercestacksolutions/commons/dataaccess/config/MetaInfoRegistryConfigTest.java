package io.commercestacksolutions.commons.dataaccess.config;

import io.commercestacksolutions.commons.dataaccess.meta.EntityMetaInfoRegistry;
import io.commercestacksolutions.commons.dataaccess.meta.EnumTypeValueDefinition;
import io.commercestacksolutions.commons.dataaccess.meta.EnumTypeValueRegistry;
import io.commercestacksolutions.commons.dataaccess.meta.MetaDynamicEnum;
import io.commercestacksolutions.commons.web.rest.MetaInfo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetaInfoRegistryConfigTest {

    public interface SampleModeDefinition extends EnumTypeValueDefinition<String> {
    }

    static class SampleModeRegistry extends EnumTypeValueRegistry<String, SampleModeDefinition> {
        SampleModeRegistry() {
            super(List.of(() -> "MODE_A", () -> "MODE_B"), s -> s);
        }
    }

    static class EntityWithClassNameEnum {
        @MetaDynamicEnum(beanTypeName = "io.commercestacksolutions.commons.dataaccess.config.MetaInfoRegistryConfigTest$SampleModeDefinition")
        private String mode;
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void resolvesDynamicEnumValuesUsingBeanTypeName() {
        EntityMetaInfoRegistry registry = new EntityMetaInfoRegistry();
        ApplicationContext appContext = mock(ApplicationContext.class);
        EntityManager entityManager = mock(EntityManager.class);
        Metamodel metamodel = mock(Metamodel.class);
        EntityType entityType = mock(EntityType.class);

        when(entityManager.getMetamodel()).thenReturn(metamodel);
        when(metamodel.getEntities()).thenReturn(Set.of(entityType));
        when(entityType.getJavaType()).thenReturn(EntityWithClassNameEnum.class);
        when(appContext.getClassLoader()).thenReturn(getClass().getClassLoader());
        when(appContext.getBeansOfType(EnumTypeValueRegistry.class))
                .thenReturn(Map.of("sampleModeRegistry", new SampleModeRegistry()));

        MetaInfoRegistryConfig config = new MetaInfoRegistryConfig(registry, appContext, entityManager);
        config.registerEntityMetaInfos();

        MetaInfo metaInfo = registry.getMetaInfo(EntityWithClassNameEnum.class);
        assertNotNull(metaInfo);
        assertNotNull(metaInfo.getEnumValues());
        assertEquals(Set.of("MODE_A", "MODE_B"), Set.copyOf(metaInfo.getEnumValues().get("mode")));
    }
}
