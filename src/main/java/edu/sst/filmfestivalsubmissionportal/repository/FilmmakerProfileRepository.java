package edu.sst.filmfestivalsubmissionportal.repository;

import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FilmmakerProfileRepository extends JpaRepository<FilmmakerProfile, Long> {

    Optional<FilmmakerProfile> findByEmailIgnoreCase(String email);

    @Query("select distinct p from FilmmakerProfile p join p.tags t where lower(t) = lower(:tag)")
    List<FilmmakerProfile> findDistinctByTag(@Param("tag") String tag);
}
