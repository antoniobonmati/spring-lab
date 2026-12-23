package springlab.saywhatwaswrong.buildit;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NewBook(
        @NotBlank(message = "A book needs a title") String title,
        @NotNull @Min(1) Integer pages) {}
