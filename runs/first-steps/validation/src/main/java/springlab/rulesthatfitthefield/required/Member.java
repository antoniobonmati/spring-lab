package springlab.rulesthatfitthefield.required;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record Member(
        @NotBlank @Size(min = 2, max = 30) String name,
        @NotBlank @Email String email,
        @NotNull @Min(16) Integer age) {}
