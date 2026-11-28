package cl.duoc.viviendas.dao;

import cl.duoc.viviendas.conexion.ConexionBD;
import cl.duoc.viviendas.model.Casa;
import cl.duoc.viviendas.model.Departamento;
import cl.duoc.viviendas.model.Vivienda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ViviendaDAOImpl implements ViviendaDAO {

    private static final int TIPO_DEPARTAMENTO = 1;
    private static final int TIPO_CASA = 2;

    private static final String SQL_SELECT =
            "SELECT id, id_tipo, codigo, superficie, habitaciones, piso, "
                    + "gasto_comun_al_dia, estacionamiento, patio FROM vivienda ORDER BY id";

    private static final String SQL_INSERT =
            "INSERT INTO vivienda (id_tipo, codigo, superficie, habitaciones, piso, "
                    + "gasto_comun_al_dia, estacionamiento, patio) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE vivienda SET id_tipo = ?, codigo = ?, superficie = ?, habitaciones = ?, "
                    + "piso = ?, gasto_comun_al_dia = ?, estacionamiento = ?, patio = ? WHERE id = ?";

    private static final String SQL_DELETE = "DELETE FROM vivienda WHERE id = ?";

    @Override
    public List<Vivienda> obtenerTodos() throws PersistenciaException {
        List<Vivienda> viviendas = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                viviendas.add(construirVivienda(rs));
            }
            return viviendas;

        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException(
                    "No se pudieron obtener las viviendas: " + e.getMessage(), e);
        }
    }

    @Override
    public void insertar(Vivienda vivienda) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            asignarParametros(ps, vivienda);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    vivienda.setId(claves.getInt(1));
                }
            }

        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException(
                    "No se pudo insertar la vivienda: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Vivienda vivienda) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {

            asignarParametros(ps, vivienda);
            ps.setInt(9, vivienda.getId());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No se pudo actualizar la vivienda: no existe un registro con id "
                                + vivienda.getId());
            }

        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException(
                    "No se pudo actualizar la vivienda: " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {

            ps.setInt(1, id);

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No se pudo eliminar la vivienda: no existe un registro con id " + id);
            }

        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No se pudo eliminar la vivienda: " + e.getMessage(), e);
        }
    }

    // ---------- Métodos auxiliares ----------

    private Vivienda construirVivienda(ResultSet rs) throws SQLException {
        int idTipo = rs.getInt("id_tipo");
        String codigo = rs.getString("codigo");
        double superficie = rs.getDouble("superficie");
        int habitaciones = rs.getInt("habitaciones");

        Vivienda vivienda;
        if (idTipo == TIPO_DEPARTAMENTO) {
            vivienda = new Departamento(codigo, superficie, habitaciones,
                    rs.getInt("piso"),
                    rs.getBoolean("gasto_comun_al_dia"),
                    rs.getBoolean("estacionamiento"));
        } else if (idTipo == TIPO_CASA) {
            vivienda = new Casa(codigo, superficie, habitaciones, rs.getBoolean("patio"));
        } else {
            throw new SQLException("Tipo de vivienda desconocido: " + idTipo);
        }
        vivienda.setId(rs.getInt("id"));
        return vivienda;
    }

    /** Asigna los parámetros 1 a 8, comunes a INSERT y UPDATE. */
    private void asignarParametros(PreparedStatement ps, Vivienda v) throws SQLException {
        if (v instanceof Departamento d) {
            ps.setInt(1, TIPO_DEPARTAMENTO);
            ps.setString(2, d.getCodigo());
            ps.setDouble(3, d.getSuperficie());
            ps.setInt(4, d.getHabitaciones());
            ps.setInt(5, d.getPiso());
            ps.setBoolean(6, d.isGastoComunAlDia());
            ps.setBoolean(7, d.isEstacionamiento());
            ps.setNull(8, Types.BOOLEAN);
        } else if (v instanceof Casa c) {
            ps.setInt(1, TIPO_CASA);
            ps.setString(2, c.getCodigo());
            ps.setDouble(3, c.getSuperficie());
            ps.setInt(4, c.getHabitaciones());
            ps.setNull(5, Types.INTEGER);
            ps.setNull(6, Types.BOOLEAN);
            ps.setNull(7, Types.BOOLEAN);
            ps.setBoolean(8, c.isPatio());
        } else {
            throw new IllegalArgumentException("tipo de vivienda no soportado");
        }
    }
}