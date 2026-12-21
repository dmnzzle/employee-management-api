package com.gestion.empleados.repository;

import com.gestion.empleados.entity.HistorialEmpleado;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialEmpleadoRepository extends JpaRepository<HistorialEmpleado, Long> {

    /** Trae también la cuenta que hizo cada cambio, en una sola consulta. */
    @EntityGraph(attributePaths = "usuario")
    List<HistorialEmpleado> findByEmpleadoIdOrderByFechaAscIdAsc(Long empleadoId);

    void deleteByEmpleadoId(Long empleadoId);
}
