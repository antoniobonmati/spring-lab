package springlab.rulesthatfitthefield.buildit;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NewBook(
        @NotBlank @Size(max = 100) String title,
        @NotNull @Min(1) Integer pages) {}
