package com.sumpositive.common.validation;

import com.sumpositive.common.constants.AppConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;
import java.util.regex.Pattern;

public class ProjectKeyValidator implements ConstraintValidator<ValidProjectKey, String> {

    private static final Pattern PROJECT_KEY_PATTERN = Pattern.compile(AppConstants.PROJECT_KEY_REGEX);

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true; // Let @NotBlank handle null/empty checks
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return PROJECT_KEY_PATTERN.matcher(normalized).matches();
    }
}