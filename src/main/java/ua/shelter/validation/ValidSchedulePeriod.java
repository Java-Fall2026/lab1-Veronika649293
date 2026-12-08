package ua.shelter.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Cross-field validation constraint ensuring that a care schedule's end date
 * is not earlier than its start date and start date is not before the animal's birth date.
 */
@Documented
@Constraint(validatedBy = SchedulePeriodValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSchedulePeriod {

    String message() default "Дата завершення розкладу не може бути раніше за дату початку або дату народження тварини";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}