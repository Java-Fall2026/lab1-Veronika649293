package ua.shelter.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import ua.shelter.model.CareSchedule;

/**
 * Validates cross-field date invariants on {@link CareSchedule} and binds violations to specific fields.
 */
public class SchedulePeriodValidator implements ConstraintValidator<ValidSchedulePeriod, CareSchedule> {

    @Override
    public boolean isValid(CareSchedule schedule, ConstraintValidatorContext context) {
        if (schedule == null || schedule.getStartDate() == null) {
            return true;
        }
        if (schedule.getEndDate() != null && schedule.getEndDate().isBefore(schedule.getStartDate())) {
            bindViolationToField(context, "endDate");
            return false;
        }
        if (schedule.getAnimal() != null
                && schedule.getAnimal().getBirthDate() != null
                && schedule.getStartDate().isBefore(schedule.getAnimal().getBirthDate())) {
            bindViolationToField(context, "startDate");
            return false;
        }
        return true;
    }

    private void bindViolationToField(ConstraintValidatorContext context, String fieldName) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(fieldName)
                .addConstraintViolation();
    }
}