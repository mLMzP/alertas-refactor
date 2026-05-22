package com.lm2a.alertas.repositories;

import com.lm2a.alertas.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    
    List<Usuario> findBySuperiorId(Long superiorId);
    
    @Query("SELECT u.id FROM Usuario u")
    Set<Long> findAllIds();
    
    @Query("SELECT u.id FROM Usuario u WHERE u.hierarchyPath LIKE :pathPattern")
    Set<Long> findIdsByHierarchyPathStartingWith(@Param("pathPattern") String pathPattern);
    
    Optional<Usuario> findByEmail(String email);
}