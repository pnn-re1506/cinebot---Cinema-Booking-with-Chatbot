package com.cinebot.auth.api;

import com.cinebot.user.domain.PasswordRules;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** D-028 password rule. The field error code is the annotation name. */
@Documented
@Constraint(validatedBy = PasswordPolicyValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordPolicy {

    String message() default "PasswordPolicy";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    int min() default PasswordRules.MIN_LENGTH;

    int max() default PasswordRules.MAX_LENGTH;
}
