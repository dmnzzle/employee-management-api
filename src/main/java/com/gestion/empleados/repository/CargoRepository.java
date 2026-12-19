package com.gestion.empleados.repository;

import com.gestion.empleados.entity.Cargo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CargoRepository extends JpaRepository<Cargo, Long> {

    @Query("select c from Cargo c join fetch c.departamento d order by d.nombre, c.nombre")
    List<Cargo> consultarTodos();

    @Query("select c from Cargo c join fetch c.departamento d where d.id = :departamentoId order by c.nombre")
    List<Cargo> consultarPorDepartamento(@Param("departamentoId") Long departamentoId);

    Optional<Cargo> findByDepartamentoIdAndNombreIgnoreCase(Long departamentoId, String nombre);

    boolean existsByDepartamentoId(Long departamentoId);
}
