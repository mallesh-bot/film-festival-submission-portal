package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.List;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class FilmEntryService {

    private final FilmEntryRepository entries;
    private final FilmmakerProfileRepository profiles;

    public FilmEntryService(FilmEntryRepository entries, FilmmakerProfileRepository profiles) {
        this.entries = entries;
        this.profiles = profiles;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        FilmEntry entry = new FilmEntry();
        entry.setOwner(getOwner(request.ownerId()));
        entry.setTitle(request.title());
        entry.setSynopsis(request.synopsis() == null ? "" : request.synopsis());
        entry.setTags(Tags.normalize(request.tags()));
        return toResponse(entries.save(entry));
    }

    public List<FilmEntryResponse> findAll() {
        return entries.findAll().stream().map(this::toResponse).toList();
    }

    public FilmEntryResponse findById(Long id) {
        return toResponse(getEntry(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        FilmEntry entry = getEntry(id);
        entry.setOwner(getOwner(request.ownerId()));
        entry.setTitle(request.title());
        entry.setSynopsis(request.synopsis());
        entry.setTags(Tags.normalize(request.tags()));
        return toResponse(entries.save(entry));
    }

    // a null field means "not supplied", so the old value stays
    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        FilmEntry entry = getEntry(id);
        if (request.ownerId() != null) {
            entry.setOwner(getOwner(request.ownerId()));
        }
        if (request.title() != null) {
            entry.setTitle(request.title());
        }
        if (request.synopsis() != null) {
            entry.setSynopsis(request.synopsis());
        }
        if (request.tags() != null) {
            entry.setTags(Tags.normalize(request.tags()));
        }
        return toResponse(entries.save(entry));
    }

    public List<FilmEntryResponse> searchByTag(String tag) {
        return entries.findDistinctByTag(tag.strip()).stream().map(this::toResponse).toList();
    }

    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return entries.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private FilmEntry getEntry(Long id) {
        return entries.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing " + id + " not found"));
    }

    private FilmmakerProfile getOwner(Long ownerId) {
        return profiles.findById(ownerId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner " + ownerId + " not found"));
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(entry.getId(), entry.getTitle(), entry.getSynopsis(),
                new TreeSet<>(entry.getTags()), entry.getOwner().getId());
    }
}
