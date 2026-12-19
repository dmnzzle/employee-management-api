package com.gestion.empleados.service;

import com.gestion.empleados.dto.CargoRequest;
import com.gestion.empleados.dto.CargoResponse;
import com.gestion.empleados.entity.Cargo;
import com.gestion.empleados.entity.Departamento;
import com.gestion.empleados.exception.RecursoNoEncontradoException;
import com.gestion.empleados.exception.ReglaNegocioException;
import com.gestion.empleados.repository.CargoRepository;
import com.gestion.empleados.repository.EmpleadoRepository;
import com.gestion.empleados.security.UsuarioActual;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CargoService {

    private final CargoRepository cargos;
    private final EmpleadoRepository empleados;
    private final DepartamentoService departamentos;

    public CargoService(CargoRepository cargos, EmpleadoRepository empleados, DepartamentoService departamentos) {
        this.cargos = cargos;
        this.empleados = empleados;
        this.departamentos = departamentos;
    }

    @Transactional(readOnly = true)
    public List<CargoResponse> consultar(Long departamentoId, UsuarioActual actual) {
        List<Cargo> encontrados = departamentoId == null
                ? cargos.consultarTodos() : cargos.consultarPorDepartamento(departamentoId);
        return encontrados.stream().map(cargo -> CargoResponse.desde(cargo, actual.gestiona())).toList();
    }

    @Transactional(readOnly = true)
    public CargoResponse obtener(Long id, UsuarioActual actual) {
        return CargoResponse.desde(buscar(id), actual.gestiona());
    }

    @Transactional
    public CargoResponse crear(CargoRequest datos) {
        Departamento departamento = departamentos.buscar(datos.departamentoId());
        String nombre = datos.nombre().trim();
        exigirNombreLibre(departamento, nombre, null);
        return CargoResponse.desde(cargos.save(
                new Cargo(nombre, departamento, datos.salarioMinimo(), datos.salarioMaximo())), true);
    }

    /** Cambiar el departamento de un cargo traslada también a sus empleados. */
    @Transactional
    public CargoResponse actualizar(Long id, CargoRequest datos) {
        Cargo cargo = buscar(id);
        Departamento departamento = departamentos.buscar(datos.departamentoId());
        String nombre = datos.nombre().trim();
        exigirNombreLibre(departamento, nombre, id);
        long fuera = empleados.contarActivosFueraDeBanda(id, datos.salarioMinimo(), datos.salarioMaximo());
        if (fuera > 0) {
            throw new ReglaNegocioException(
                    "La nueva banda salarial deja por fuera a %d empleado(s) activo(s)".formatted(fuera));
        }
        cargo.actualizar(nombre, departamento, datos.salarioMinimo(), datos.salarioMaximo());
        return CargoResponse.desde(cargo, true);
    }

    @Transactional
    public void eliminar(Long id) {
        Cargo cargo = buscar(id);
        if (empleados.existsByCargoId(id)) {
            throw new ReglaNegocioException("El cargo tiene empleados, activos o retirados, y no se puede eliminar");
        }
        cargos.delete(cargo);
    }

    Cargo buscar(Long id) {
        return cargos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("un cargo", id));
    }

    private void exigirNombreLibre(Departamento departamento, String nombre, Long idPropio) {
        cargos.findByDepartamentoIdAndNombreIgnoreCase(departamento.getId(), nombre)
                .filter(existente -> !existente.getId().equals(idPropio))
                .ifPresent(existente -> {
                    throw new ReglaNegocioException("Ese departamento ya tiene un cargo con ese nombre");
                });
    }
}
