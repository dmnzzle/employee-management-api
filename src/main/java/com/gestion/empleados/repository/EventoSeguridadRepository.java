package com.gestion.empleados.repository;

import com.gestion.empleados.entity.EventoSeguridad;
import com.gestion.empleados.entity.TipoEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoSeguridadRepository extends JpaRepository<EventoSeguridad, Long> {

    Page<EventoSeguridad> findByTipo(TipoEvento tipo, Pageable pagina);

    Page<EventoSeguridad> findByCuentaId(Long cuentaId, Pageable pagina);

    Page<EventoSeguridad> findByTipoAndCuentaId(TipoEvento tipo, Long cuentaId, Pageable pagina);
}
