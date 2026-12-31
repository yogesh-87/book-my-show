package com.yogesh.bookmyshowbackend.repository;

import com.yogesh.bookmyshowbackend.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieRepository extends JpaRepository<Movie,Long> {

    List<Movie> findByActiveTrueOrderByTitle();

    Optional<Movie> findByTitle(String title);

    @Query("select distinct m from Show s join s.movie m join s.theatre t " +
            "where s.active = true and m.active = true and lower(t.city) = lower(:city) order by m.title")
    List<Movie> findActiveMoviesByCity(@Param("city") String city);
}
