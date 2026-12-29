package io.commercestacksolutions.commons.dataaccess.meta;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an entity field whose allowed values are supplied dynamically by Spring beans
 * implementing {@link #beanType()} (or {@link #beanTypeName()}).
 *
 * <p>At application startup, {@code MetaInfoRegistryConfig} resolves the target bean type,
 * queries the Spring {@code ApplicationContext} for matching {@link EnumTypeValueRegistry} or
 * {@link EnumTypeValueDefinition} beans, and populates the {@code enumValues} map in the entity's
 * {@link io.commercestacksolutions.commons.web.rest.MetaInfo}. This allows the frontend to
 * populate a dynamic dropdown from the API's {@code $meta} response.</p>
 *
 * <p>Use {@link #beanType()} when the definition interface is on the compile classpath of the
 * module owning the entity, or {@link #beanTypeName()} when an application extends a platform
 * entity via CDF and keeps its domain definition interface in the application module.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface MetaDynamicEnum {

    /**
     * The Spring bean type whose registered beans provide the allowed values for this field.
     */
    Class<?> beanType() default Void.class;

    /**
     * Fully qualified class name of the Spring bean type, resolved dynamically at runtime.
     * Used when a consuming application extends a platform entity via CDF without coupling
     * the platform module to application-specific domain types.
     */
    String beanTypeName() default "";
}
