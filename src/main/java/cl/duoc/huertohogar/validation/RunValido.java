package cl.duoc.huertohogar.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Valida un RUN chileno sin puntos ni guion (ej: 19011029K) con su dígito verificador (módulo 11). */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RunValidator.class)
public @interface RunValido {
    String message() default "RUN inválido: escríbelo sin puntos ni guion y con su dígito verificador (ej: 19011029K)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
