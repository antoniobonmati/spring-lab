package springlab.rulesthatfitthefield.optional;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record Member(
        @Size(min = 2, max = 30) String name,
        @Email String email,
        @Min(16) Integer age) {}
