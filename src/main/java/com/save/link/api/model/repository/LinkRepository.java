package com.save.link.api.model.repository;

import com.save.link.api.model.entity.Link;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<List<Link>> findByDescURLContainingAndUser_Id(String filter, Long idUsuario);

    boolean existsByDescURL(String descURL);

    Optional<Link> findByIdAndUser_Id(Long id, Long idUsuario);
}
