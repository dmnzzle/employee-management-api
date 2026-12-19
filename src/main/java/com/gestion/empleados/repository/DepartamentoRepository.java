package com.gestion.empleados.repository;

import com.gestion.empleados.entity.Departamento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {

    List<Departamento> findAllByOrderByNombreAsc();

    Optional<Departamento> findByNombreIgnoreCase(String nombre);
}
