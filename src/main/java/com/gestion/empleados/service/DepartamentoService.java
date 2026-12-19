package com.gestion.empleados.service;

import com.gestion.empleados.dto.DepartamentoRequest;
import com.gestion.empleados.dto.DepartamentoResponse;
import com.gestion.empleados.entity.Departamento;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.repository.CargoRepository;
import com.gestion.empleados.repository.DepartamentoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartamentoService {

    private final DepartamentoRepository departamentos;
    private final CargoRepository cargos;

    public DepartamentoService(DepartamentoRepository departamentos, CargoRepository cargos) {
        this.departamentos = departamentos;
        this.cargos = cargos;
    }

    @Transactional(readOnly = true)
    public List<DepartamentoResponse> consultar() {
        return departamentos.findAllByOrderByNombreAsc().stream().map(DepartamentoResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public DepartamentoResponse obtener(Long id) {
        return DepartamentoResponse.desde(buscar(id));
    }

    @Transactional
    public DepartamentoResponse crear(DepartamentoRequest datos) {
        String nombre = datos.nombre().trim();
        exigirNombreLibre(nombre, null);
        return DepartamentoResponse.desde(
                departamentos.save(new Departamento(nombre, Textos.opcional(datos.descripcion()))));
    }

    @Transactional
    public DepartamentoResponse actualizar(Long id, DepartamentoRequest datos) {
        Departamento departamento = buscar(id);
        String nombre = datos.nombre().trim();
        exigirNombreLibre(nombre, id);
        departamento.actualizar(nombre, Textos.opcional(datos.descripcion()));
        return DepartamentoResponse.desde(departamento);
    }

    @Transactional
    public void eliminar(Long id) {
        Departamento departamento = buscar(id);
        if (cargos.existsByDepartamentoId(id)) {
            throw new ReglaNegocioException("El departamento tiene cargos. Elimínelos o muévalos primero");
        }
        departamentos.delete(departamento);
    }

    Departamento buscar(Long id) {
        return departamentos.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("un departamento", id));
    }

    private void exigirNombreLibre(String nombre, Long idPropio) {
        departamentos.findByNombreIgnoreCase(nombre)
                .filter(existente -> !existente.getId().equals(idPropio))
                .ifPresent(existente -> {
                    throw new ReglaNegocioException("Ya existe un departamento con ese nombre");
                });
    }
}
