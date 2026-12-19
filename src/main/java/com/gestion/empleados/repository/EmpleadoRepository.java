package com.gestion.empleados.repository;

import com.gestion.empleados.entity.Empleado;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long>, JpaSpecificationExecutor<Empleado> {

    /** Trae el cargo y el departamento en la misma consulta, para no hacer dos más por cada empleado. */
    @Override
    @EntityGraph(attributePaths = {"cargo", "cargo.departamento"})
    Page<Empleado> findAll(Specification<Empleado> filtro, Pageable pageable);

    Optional<Empleado> findByDocumento(String documento);

    Optional<Empleado> findByCorreo(String correo);

    boolean existsByCargoId(Long cargoId);

    @Query("""
            select count(e) from Empleado e
            where e.cargo.id = :cargoId and e.fechaRetiro is null
              and (e.salario < :minimo or e.salario > :maximo)
            """)
    long contarActivosFueraDeBanda(@Param("cargoId") Long cargoId, @Param("minimo") BigDecimal minimo,
                                   @Param("maximo") BigDecimal maximo);
}
