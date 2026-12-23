package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record FilmEntryReplaceRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull @Size(max = 2000) String synopsis,
        @NotNull Set<@NotBlank @Size(max = 50) String> tags,
        @NotNull Long ownerId) {
}
