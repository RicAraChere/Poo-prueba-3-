package com.araya.reyes.supermaxchord.controller;

import com.araya.reyes.supermaxchord.dao.InstrumentosDaoException;
import com.araya.reyes.supermaxchord.database.ConexionDB;
import com.araya.reyes.supermaxchord.model.Bajo;
import com.araya.reyes.supermaxchord.model.Guitarra;
import com.araya.reyes.supermaxchord.model.Instrumento;
import com.araya.reyes.supermaxchord.repository.InstrumentosRepository;
import com.araya.reyes.supermaxchord.repository.InstrumentosRepositoryImpl;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public class InstrumentosController {

    @FXML private Circle luzRoja;
    @FXML private Circle luzAmarilla;
    @FXML private Circle luzVerde;
    @FXML private Label lblEstadoOracle;

    @FXML private ComboBox<String> cbCategoria;
    @FXML private TextField txtDescripcion;
    @FXML private TextField txtAnio;
    @FXML private TextField txtPrecio;
    @FXML private CheckBox chkUsado;

    @FXML private Label lblTipoGuitarra;
    @FXML private ComboBox<String> cbTipoGuitarra;
    @FXML private CheckBox chkCuerdasDobles;

    @FXML private Label lblTipoBajo;
    @FXML private ComboBox<String> cbTipoBajo;
    @FXML private CheckBox chkEsActivo;

    @FXML private Label lblModo;
    @FXML private Button btnGuardar;
    @FXML private Button btnEliminar;

    @FXML private TextField txtBuscarId;
    @FXML private TableView<Instrumento> tableInstrumentos;
    @FXML private TableColumn<Instrumento, Long> colId;
    @FXML private TableColumn<Instrumento, String> colCategoria;
    @FXML private TableColumn<Instrumento, String> colDescripcion;
    @FXML private TableColumn<Instrumento, Integer> colAnio;
    @FXML private TableColumn<Instrumento, Double> colPrecio;
    @FXML private TableColumn<Instrumento, String> colDetalle;
    @FXML private TableColumn<Instrumento, String> colReliquia;

    private final InstrumentosRepository repository = new InstrumentosRepositoryImpl();
    private final ObservableList<Instrumento> listaInstrumentos = FXCollections.observableArrayList();
    private Instrumento instrumentoSeleccionado = null;

    @FXML
    public void initialize() {
        cbCategoria.setItems(FXCollections.observableArrayList("Guitarra", "Bajo"));
        cbCategoria.setValue("Guitarra");
        cbTipoGuitarra.setItems(FXCollections.observableArrayList(Guitarra.OPCIONES_TIPO));
        cbTipoBajo.setItems(FXCollections.observableArrayList(Bajo.OPCIONES_TIPO));

        onCambiarCategoria();
        btnEliminar.setDisable(true);
        configurarColumnas();
        verificarConexionOracle();
        cargarTabla();

        tableInstrumentos.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                cargarEnFormulario(newSel);
            }
        });
    }

    private void verificarConexionOracle() {
        luzRoja.setFill(Color.web("#555555"));
        luzAmarilla.setFill(Color.web("#f1c40f"));
        luzVerde.setFill(Color.web("#555555"));
        lblEstadoOracle.setText("Conectando...");

        try (Connection conn = ConexionDB.getConnection()) {
            if (conn != null && !conn.isClosed()) {
                ConexionDB.crearTablaInstrumentos(conn);
                luzAmarilla.setFill(Color.web("#555555"));
                luzVerde.setFill(Color.web("#2ecc71"));
                lblEstadoOracle.setText("Oracle Conectado");
            }
        } catch (SQLException e) {
            luzAmarilla.setFill(Color.web("#555555"));
            luzRoja.setFill(Color.web("#e74c3c"));
            lblEstadoOracle.setText("Sin Conexión");
        }
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("tipoInstrumento"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colAnio.setCellValueFactory(new PropertyValueFactory<>("anioFabricacion"));
        colPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colReliquia.setCellValueFactory(new PropertyValueFactory<>("reliquia"));

        colDetalle.setCellValueFactory(cellData -> {
            Instrumento inst = cellData.getValue();
            if (inst instanceof Guitarra g) {
                String dobles = g.isCuerdasDobles() ? "Cuerdas dobles" : "Simples";
                return new SimpleStringProperty(g.getTipoGuitarra() + " (" + dobles + ")");
            } else if (inst instanceof Bajo b) {
                String activo = b.isEsActivo() ? "Activo" : "Pasivo";
                return new SimpleStringProperty(b.getTipoBajo() + " (" + activo + ")");
            }
            return new SimpleStringProperty("");
        });
    }

    @FXML
    private void onCambiarCategoria() {
        boolean esGuitarra = "Guitarra".equals(cbCategoria.getValue());

        lblTipoGuitarra.setVisible(esGuitarra);
        lblTipoGuitarra.setManaged(esGuitarra);
        cbTipoGuitarra.setVisible(esGuitarra);
        cbTipoGuitarra.setManaged(esGuitarra);
        chkCuerdasDobles.setVisible(esGuitarra);
        chkCuerdasDobles.setManaged(esGuitarra);

        lblTipoBajo.setVisible(!esGuitarra);
        lblTipoBajo.setManaged(!esGuitarra);
        cbTipoBajo.setVisible(!esGuitarra);
        cbTipoBajo.setManaged(!esGuitarra);
        chkEsActivo.setVisible(!esGuitarra);
        chkEsActivo.setManaged(!esGuitarra);
    }

    @FXML
    private void guardarInstrumento() {
        try {
            if (instrumentoSeleccionado == null) {
                Instrumento nuevo = construirDesdeFormulario(null);
                repository.guardar(nuevo);
                mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Instrumento guardado en Oracle.");
            } else {
                Long id = instrumentoSeleccionado.getId();
                Instrumento actualizado = construirDesdeFormulario(id);
                if (confirmar("Confirmar actualización", "¿Desea actualizar el instrumento ID " + id + "?")) {
                    repository.actualizar(id, actualizado);
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Instrumento actualizado correctamente.");
                } else {
                    return;
                }
            }
            limpiarFormulario();
            cargarTabla();
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Dato inválido", "Año y Precio deben ser valores numéricos válidos.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Validación", e.getMessage());
        } catch (InstrumentosDaoException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de Base de Datos", e.getMessage());
        }
    }

    @FXML
    private void eliminarInstrumento() {
        if (instrumentoSeleccionado == null) return;

        if (confirmar("Confirmar eliminación", "¿Seguro que desea eliminar el ID " + instrumentoSeleccionado.getId() + "?")) {
            try {
                repository.eliminar(instrumentoSeleccionado.getId());
                mostrarAlerta(Alert.AlertType.INFORMATION, "Eliminado", "Instrumento eliminado correctamente.");
                limpiarFormulario();
                cargarTabla();
            } catch (InstrumentosDaoException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar", e.getMessage());
            }
        }
    }

    @FXML
    private void buscarPorId() {
        String textoId = txtBuscarId.getText();
        if (textoId == null || textoId.trim().isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campo vacío", "Ingrese un ID para buscar.");
            return;
        }
        try {
            long id = Long.parseLong(textoId.trim());
            Optional<Instrumento> encontrado = repository.obtenerPorId(id);
            if (encontrado.isPresent()) {
                listaInstrumentos.setAll(encontrado.get());
                tableInstrumentos.setItems(listaInstrumentos);
                cargarEnFormulario(encontrado.get());
            } else {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sin resultados", "No existe instrumento con ID " + id);
            }
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "ID inválido", "El ID debe ser un número entero.");
        } catch (InstrumentosDaoException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    @FXML
    private void cargarTabla() {
        try {
            listaInstrumentos.setAll(repository.obtenerTodos());
            tableInstrumentos.setItems(listaInstrumentos);
            txtBuscarId.clear();
        } catch (InstrumentosDaoException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar datos", e.getMessage());
        }
    }

    @FXML
    private void limpiarFormulario() {
        instrumentoSeleccionado = null;
        lblModo.setText("Modo: Nuevo Instrumento");
        btnGuardar.setText("Guardar Instrumento");
        btnEliminar.setDisable(true);

        cbCategoria.setValue("Guitarra");
        onCambiarCategoria();
        txtDescripcion.clear();
        txtAnio.clear();
        txtPrecio.clear();
        chkUsado.setSelected(false);
        cbTipoGuitarra.setValue(null);
        chkCuerdasDobles.setSelected(false);
        cbTipoBajo.setValue(null);
        chkEsActivo.setSelected(false);
        tableInstrumentos.getSelectionModel().clearSelection();
    }

    private void cargarEnFormulario(Instrumento inst) {
        instrumentoSeleccionado = inst;
        lblModo.setText("Modo: Editando ID #" + inst.getId());
        btnGuardar.setText("Actualizar Instrumento");
        btnEliminar.setDisable(false);

        txtDescripcion.setText(inst.getDescripcion());
        txtAnio.setText(String.valueOf(inst.getAnioFabricacion()));
        txtPrecio.setText(String.valueOf(inst.getPrecio()));
        chkUsado.setSelected(inst.isUsado());

        if (inst instanceof Guitarra g) {
            cbCategoria.setValue("Guitarra");
            onCambiarCategoria();
            cbTipoGuitarra.setValue(g.getTipoGuitarra());
            chkCuerdasDobles.setSelected(g.isCuerdasDobles());
        } else if (inst instanceof Bajo b) {
            cbCategoria.setValue("Bajo");
            onCambiarCategoria();
            cbTipoBajo.setValue(b.getTipoBajo());
            chkEsActivo.setSelected(b.isEsActivo());
        }
    }

    private Instrumento construirDesdeFormulario(Long id) {
        if (cbCategoria.getValue() == null) {
            throw new IllegalArgumentException("Debe seleccionar una categoría.");
        }
        if (txtDescripcion.getText() == null || txtDescripcion.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción es obligatoria.");
        }
        if (txtAnio.getText() == null || txtAnio.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("El año de fabricación es obligatorio.");
        }
        if (txtPrecio.getText() == null || txtPrecio.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("El precio es obligatorio.");
        }

        String descripcion = txtDescripcion.getText().trim();
        int anio = Integer.parseInt(txtAnio.getText().trim());
        double precio = Double.parseDouble(txtPrecio.getText().trim());
        boolean usado = chkUsado.isSelected();

        if ("Guitarra".equals(cbCategoria.getValue())) {
            return new Guitarra(id, usado, descripcion, anio, precio,
                    chkCuerdasDobles.isSelected(), cbTipoGuitarra.getValue());
        } else {
            return new Bajo(id, usado, descripcion, anio, precio,
                    chkEsActivo.isSelected(), cbTipoBajo.getValue());
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private boolean confirmar(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }
}