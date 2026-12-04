package com.araya.reyes.supermaxchord.dao;
import com.araya.reyes.supermaxchord.database.ConexionDB;
import com.araya.reyes.supermaxchord.model.Bajo;
import com.araya.reyes.supermaxchord.model.Guitarra;
import com.araya.reyes.supermaxchord.model.Instrumento;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InstrumentosDaoImpl implements InstrumentosDao {
    private static final String LISTAR = "SELECT " +
            "id, usado, descripcion, anio_fabricacion, precio, tipo_instrumento, " +
            "cuerdas_dobles, tipo_guitarra, es_activo, tipo_bajo " +
            "FROM instrumentos ORDER BY id";

    private static final String BUSCAR = "SELECT " +
            "id, usado, descripcion, anio_fabricacion, precio, tipo_instrumento, " +
            "cuerdas_dobles, tipo_guitarra, es_activo, tipo_bajo " +
            "FROM instrumentos WHERE id = ?";

    private static final String CREAR = "INSERT INTO instrumentos (" +
            "usado, descripcion, anio_fabricacion, precio, tipo_instrumento, " +
            "cuerdas_dobles, tipo_guitarra, es_activo, tipo_bajo) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String ACTUALIZAR = "UPDATE instrumentos SET " +
            "usado = ?, descripcion = ?, anio_fabricacion = ?, precio = ?, tipo_instrumento = ?, " +
            "cuerdas_dobles = ?, tipo_guitarra = ?, es_activo = ?, tipo_bajo = ? " +
            "WHERE id = ?";

    private static final String ELIMINAR = "DELETE FROM instrumentos WHERE id = ?";

    @Override
    public List<Instrumento> obtenerTodos() throws InstrumentosDaoException {
        List<Instrumento> lista = new ArrayList<>();
        try (Connection con = ConexionDB.getConnection();
             PreparedStatement ps = con.prepareStatement(LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mostrarInstrumento(rs));
            }
        } catch (SQLException e) {
            throw new InstrumentosDaoException("Error al listar instrumentos: " + e.getMessage());
        }
        return lista;
    }

    @Override
    public Optional<Instrumento> buscarPorId(Long id) throws InstrumentosDaoException {
        try (Connection con = ConexionDB.getConnection();
             PreparedStatement ps = con.prepareStatement(BUSCAR)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mostrarInstrumento(rs));
                }
            }
        } catch (SQLException e) {
            throw new InstrumentosDaoException("Error al buscar instrumento por ID: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public void crear(Instrumento instrumento) throws InstrumentosDaoException {
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(CREAR)) {
            cargarParametros(ps, instrumento);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InstrumentosDaoException("Error al crear instrumento: " + e.getMessage());
        }
    }

    @Override
    public void actualizar(Long id, Instrumento instrumento) throws InstrumentosDaoException {
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(ACTUALIZAR)) {
            cargarParametros(ps, instrumento);
            ps.setLong(10, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InstrumentosDaoException("Error al actualizar instrumento: " + e.getMessage());
        }
    }

    @Override
    public void eliminar(Long id) throws InstrumentosDaoException {
        try (Connection conn = ConexionDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(ELIMINAR)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InstrumentosDaoException("Error al eliminar instrumento: " + e.getMessage());
        }
    }

    private void cargarParametros(PreparedStatement ps, Instrumento inst) throws SQLException {
        ps.setInt(1, inst.isUsado() ? 1 : 0);
        ps.setString(2, inst.getDescripcion());
        ps.setInt(3, inst.getAnioFabricacion());
        ps.setDouble(4, inst.getPrecio());
        ps.setString(5, inst.getTipoInstrumento());

        if (inst instanceof Guitarra g) {
            ps.setInt(6, g.isCuerdasDobles() ? 1 : 0);
            ps.setString(7, g.getTipoGuitarra());
            ps.setNull(8, Types.INTEGER);
            ps.setNull(9, Types.VARCHAR);
        } else if (inst instanceof Bajo b) {
            ps.setNull(6, Types.INTEGER);
            ps.setNull(7, Types.VARCHAR);
            ps.setInt(8, b.isEsActivo() ? 1 : 0);
            ps.setString(9, b.getTipoBajo());
        }
    }

    private Instrumento mostrarInstrumento(ResultSet rs) throws SQLException {
        Long id = rs.getLong("ID");
        String tipo = rs.getString("TIPO_INSTRUMENTO");
        boolean usado = rs.getInt("USADO") == 1;
        String desc = rs.getString("DESCRIPCION");
        int anio = rs.getInt("ANIO_FABRICACION");
        double precio = rs.getDouble("PRECIO");

        if ("GUITARRA".equalsIgnoreCase(tipo)) {
            boolean cuerdasDobles = rs.getInt("CUERDAS_DOBLES") == 1;
            String tipoGuitarra = rs.getString("TIPO_GUITARRA");
            return new Guitarra(id, usado, desc, anio, precio, cuerdasDobles, tipoGuitarra);
        } else {
            boolean esActivo = rs.getInt("ES_ACTIVO") == 1;
            String tipoBajo = rs.getString("TIPO_BAJO");
            return new Bajo(id, usado, desc, anio, precio, esActivo, tipoBajo);
        }
    }
}