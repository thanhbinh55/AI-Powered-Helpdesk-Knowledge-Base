package vn.edu.hcmus.helpdesk.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects the authenticated {@link ActorPrincipal} into Spring MVC Controller parameters.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentActor {
    /**
     * When true (default), throws HTTP 401 UNAUTHORIZED if no authenticated actor is present.
     */
    boolean required() default true;
}
