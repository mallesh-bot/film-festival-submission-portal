package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class FilmmakerProfileService {

    private final FilmmakerProfileRepository profiles;

    public FilmmakerProfileService(FilmmakerProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        checkEmailIsFree(request.email(), null);
        FilmmakerProfile profile = new FilmmakerProfile();
        profile.setName(request.name());
        profile.setEmail(request.email().toLowerCase(Locale.ROOT));
        profile.setBio(request.bio() == null ? "" : request.bio());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    public List<FilmmakerProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        FilmmakerProfile profile = getProfile(id);
        checkEmailIsFree(request.email(), id);
        profile.setName(request.name());
        profile.setEmail(request.email().toLowerCase(Locale.ROOT));
        profile.setBio(request.bio());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    // a null field means "not supplied", so the old value stays
    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        FilmmakerProfile profile = getProfile(id);
        if (request.email() != null) {
            checkEmailIsFree(request.email(), id);
            profile.setEmail(request.email().toLowerCase(Locale.ROOT));
        }
        if (request.name() != null) {
            profile.setName(request.name());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio());
        }
        if (request.tags() != null) {
            profile.setTags(Tags.normalize(request.tags()));
        }
        return save(profile);
    }

    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(tag.strip()).stream().map(this::toResponse).toList();
    }

    private FilmmakerProfile getProfile(Long id) {
        return profiles.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile " + id + " not found"));
    }

    private void checkEmailIsFree(String email, Long ownId) {
        profiles.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw emailConflict();
                });
    }

    private FilmmakerProfileResponse save(FilmmakerProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            // two requests can pass the email check together, then the unique constraint stops the second
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already used by another profile");
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getBio(), new TreeSet<>(profile.getTags()));
    }
}
