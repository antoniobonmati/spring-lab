package springlab.rejectanemptyname.buildit;

import jakarta.validation.constraints.NotBlank;

public record NewBook(@NotBlank String title, int pages) {}
