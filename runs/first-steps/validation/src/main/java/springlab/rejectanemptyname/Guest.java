package springlab.rejectanemptyname;

import jakarta.validation.constraints.NotBlank;

public record Guest(@NotBlank String name) {}
