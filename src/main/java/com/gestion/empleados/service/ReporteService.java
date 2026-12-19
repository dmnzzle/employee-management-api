package com.gestion.empleados.service;

import com.gestion.empleados.dto.RangoAntiguedad;
import com.gestion.empleados.dto.ResumenCargo;
import com.gestion.empleados.dto.ResumenDepartamento;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Usa SQL directo: PostgreSQL agrupa y calcula sin traer cada empleado a la aplicación. */
@Service
public class ReporteService {

    private static final String POR_DEPARTAMENTO = """
            WITH resumen AS (
                SELECT d.id,
                       d.nombre,
                       COUNT(DISTINCT c.id)                                AS cargos,
                       COUNT(e.id) FILTER (WHERE e.fecha_retiro IS NULL)   AS activos,
                       COUNT(e.id) FILTER (WHERE e.fecha_retiro IS NOT NULL) AS retirados,
                       SUM(e.salario) FILTER (WHERE e.fecha_retiro IS NULL) AS nomina,
                       ROUND(AVG(e.salario) FILTER (WHERE e.fecha_retiro IS NULL), 2) AS promedio
                FROM departamentos d
                LEFT JOIN cargos c ON c.departamento_id = d.id
                LEFT JOIN empleados e ON e.cargo_id = c.id
                GROUP BY d.id, d.nombre
            )
            SELECT id, nombre, cargos, activos, retirados, nomina, promedio,
                   ROUND(100 * nomina / SUM(nomina) OVER (), 1) AS participacion
            FROM resumen
            ORDER BY nomina DESC NULLS LAST, nombre
            """;

    private static final String POR_CARGO = """
            SELECT c.id, c.nombre, d.nombre AS departamento, c.salario_minimo, c.salario_maximo,
                   COUNT(e.id)              AS activos,
                   ROUND(AVG(e.salario), 2) AS promedio,
                   ROUND(CAST(PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY e.salario) AS NUMERIC), 2) AS mediana
            FROM cargos c
            JOIN departamentos d ON d.id = c.departamento_id
            LEFT JOIN empleados e ON e.cargo_id = c.id AND e.fecha_retiro IS NULL
            GROUP BY c.id, d.nombre
            ORDER BY d.nombre, c.nombre
            """;

    private static final String ANTIGUEDAD = """
            SELECT r.rango, COUNT(e.id) AS empleados
            FROM (VALUES (1, 'Menos de 1 año', 0, 1),
                         (2, 'De 1 a 3 años', 1, 3),
                         (3, 'De 3 a 5 años', 3, 5),
                         (4, '5 años o más', 5, 200)) AS r (orden, rango, desde, hasta)
            LEFT JOIN empleados e
                   ON e.fecha_retiro IS NULL
                  AND GREATEST(EXTRACT(YEAR FROM AGE(CAST(:hoy AS DATE), e.fecha_ingreso)), 0) >= r.desde
                  AND GREATEST(EXTRACT(YEAR FROM AGE(CAST(:hoy AS DATE), e.fecha_ingreso)), 0) < r.hasta
            GROUP BY r.orden, r.rango
            ORDER BY r.orden
            """;

    private final JdbcClient sql;
    private final Clock reloj;

    public ReporteService(JdbcClient sql, Clock reloj) {
        this.sql = sql;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<ResumenDepartamento> porDepartamento() {
        return sql.sql(POR_DEPARTAMENTO).query((fila, numero) -> new ResumenDepartamento(
                fila.getLong("id"), fila.getString("nombre"), fila.getLong("cargos"),
                fila.getLong("activos"), fila.getLong("retirados"), fila.getBigDecimal("nomina"),
                fila.getBigDecimal("promedio"), fila.getBigDecimal("participacion"))).list();
    }

    @Transactional(readOnly = true)
    public List<ResumenCargo> porCargo() {
        return sql.sql(POR_CARGO).query((fila, numero) -> new ResumenCargo(
                fila.getLong("id"), fila.getString("nombre"), fila.getString("departamento"),
                fila.getLong("activos"), fila.getBigDecimal("salario_minimo"), fila.getBigDecimal("salario_maximo"),
                fila.getBigDecimal("promedio"), fila.getBigDecimal("mediana"))).list();
    }

    @Transactional(readOnly = true)
    public List<RangoAntiguedad> antiguedad() {
        return sql.sql(ANTIGUEDAD).param("hoy", LocalDate.now(reloj)).query((fila, numero) ->
                new RangoAntiguedad(fila.getString("rango"), fila.getLong("empleados"))).list();
    }
}
