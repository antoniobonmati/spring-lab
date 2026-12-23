package springlab.saywhatwaswrong;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record Member(
        @NotBlank String name,
        @NotNull @Min(16) Integer age) {}
