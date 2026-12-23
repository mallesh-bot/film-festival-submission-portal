package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record FilmmakerProfileCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 2000) String bio,
        Set<@NotBlank @Size(max = 50) String> tags) {
}
