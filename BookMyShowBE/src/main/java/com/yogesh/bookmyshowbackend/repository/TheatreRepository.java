package com.yogesh.bookmyshowbackend.repository;

import com.yogesh.bookmyshowbackend.entity.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TheatreRepository extends JpaRepository<Theatre,Long> {
    @Query("select distinct t.city from Theatre t order by t.city")
    List<String> findDistinctCities();

    List<Theatre> findByCityIgnoreCaseOrderByName(String city);

    Optional<Theatre> findByNameAndCity(String name, String city);
}
