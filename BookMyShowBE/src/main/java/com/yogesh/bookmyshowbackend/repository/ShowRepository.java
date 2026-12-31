package com.yogesh.bookmyshowbackend.repository;

import com.yogesh.bookmyshowbackend.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show,Long> {

    boolean existsByMovieIdAndTheatreIdAndStartAt(Long movieId, Long theatreId, LocalDateTime startAt);

    @Query("select s from Show s join fetch s.movie m join fetch s.theatre t " +
            "where s.active = true and m.active = true and lower(t.city) = lower(:city) " +
            "and s.startAt >= :from and s.startAt < :to " +
            "and (:movieId is null or m.id = :movieId) order by s.startAt")
    List<Show> findActiveShows(@Param("city") String city, @Param("from") LocalDateTime from,
                               @Param("to") LocalDateTime to, @Param("movieId") Long movieId);
}
