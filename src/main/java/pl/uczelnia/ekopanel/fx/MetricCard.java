package pl.uczelnia.ekopanel.fx;

import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Reużywalny komponent karty wskaźnika (wzorzec fx:root).
 * Klasa jest jednocześnie korzeniem i kontrolerem szablonu /fxml/metric-card.fxml.
 */
public class MetricCard extends VBox {
    @FXML private Label titleLabel;
    @FXML private Label valueLabel;
    @FXML private Label subtitleLabel;

    private final StringProperty title = new SimpleStringProperty(this, "title", "");

    public MetricCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/metric-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException ex) {
            throw new UncheckedIOException("Nie udało się wczytać metric-card.fxml", ex);
        }
        setMaxWidth(Double.MAX_VALUE);
        titleLabel.textProperty().bind(title);
    }

    public String getTitle() { return title.get(); }
    public void setTitle(String value) { title.set(value); }
    public StringProperty titleProperty() { return title; }

    public void setMetric(String valueText, String subtitleText) {
        valueLabel.setText(valueText);
        subtitleLabel.setText(subtitleText);
    }
}
