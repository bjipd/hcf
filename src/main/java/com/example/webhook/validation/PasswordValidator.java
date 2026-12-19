
package com.example.webhook.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator
        implements ConstraintValidator<ValidPassword, String> {

    @Override
    public boolean isValid(
        String password,
        ConstraintValidatorContext context
    ) {

        if (password == null) {
            return true;
        }

        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        return byteLength >= 8 && byteLength <= 72;
    }
}
