package pl.uczelnia.ekopanel.fx;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import pl.uczelnia.ekopanel.model.Indicator;
import pl.uczelnia.ekopanel.model.Observation;
import pl.uczelnia.ekopanel.model.Region;
import pl.uczelnia.ekopanel.model.RegionIndicatorSummary;
import pl.uczelnia.ekopanel.model.Statistics;
import pl.uczelnia.ekopanel.service.StatisticsService;

/** Kontroler modalnego okna szczegółów województwa (region-details.fxml). */
public class RegionDetailsController {
    @FXML private Label headerLabel;
    @FXML private MetricCard unempCard;
    @FXML private MetricCard wageCard;
    @FXML private MetricCard invCard;
    @FXML private TableView<RegionIndicatorSummary> summaryTable;
    @FXML private TableColumn<RegionIndicatorSummary, String> codeCol;
    @FXML private TableColumn<RegionIndicatorSummary, String> nameCol;
    @FXML private TableColumn<RegionIndicatorSummary, String> unitCol;
    @FXML private TableColumn<RegionIndicatorSummary, Long> countCol;
    @FXML private TableColumn<RegionIndicatorSummary, BigDecimal> meanCol;
    @FXML private TableColumn<RegionIndicatorSummary, BigDecimal> minCol;
    @FXML private TableColumn<RegionIndicatorSummary, BigDecimal> maxCol;
    @FXML private Button closeButton;

    private final StatisticsService statisticsService = new StatisticsService();
    private final NumberFormat nf = createFormat();

    private static NumberFormat createFormat() {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.of("pl", "PL"));
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f;
    }

    @FXML
    private void initialize() {
        codeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().indicatorCode()));
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().indicatorName()));
        unitCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().unit()));
        countCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().count()));
        meanCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().mean()));
        minCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().min()));
        maxCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().max()));

        for (TableColumn<RegionIndicatorSummary, BigDecimal> col : List.of(meanCol, minCol, maxCol)) {
            col.setCellFactory(tc -> new TableCell<>() {
                @Override protected void updateItem(BigDecimal item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : (item == null ? "—" : nf.format(item)));
                }
            });
        }
    }

    /** Dane przekazywane z MainController po wczytaniu FXML (wzorzec loader.getController()). */
    public void setRegionData(Region region, List<Indicator> indicators, List<Observation> regionObservations) {
        headerLabel.setText(region.code() + " — " + region.name() + " (Makroregion: " + region.macroregion() + ")");
        updateCard2024(unempCard, "UNEMP_RATE", "%", regionObservations);
        updateCard2024(wageCard, "AVG_WAGE", "PLN", regionObservations);
        updateCard2024(invCard, "INV_PER_CAPITA", "PLN", regionObservations);

        List<RegionIndicatorSummary> rows = new ArrayList<>();
        for (Indicator ind : indicators) {
            List<Observation> indObs = regionObservations.stream()
                    .filter(o -> ind.code().equals(o.indicatorCode()))
                    .toList();
            Statistics st = statisticsService.calculate(indObs);
            rows.add(new RegionIndicatorSummary(region.code(), region.name(),
                    ind.code(), ind.name(), ind.unit(),
                    st.count(), st.mean(), st.min(), st.max()));
        }
        summaryTable.setItems(FXCollections.observableArrayList(rows));
    }

    private void updateCard2024(MetricCard card, String code, String unit, List<Observation> obsList) {
        obsList.stream()
                .filter(o -> code.equals(o.indicatorCode()) && o.year() == 2024 && o.included() && o.value() != null)
                .findFirst()
                .ifPresentOrElse(
                        o -> card.setMetric(nf.format(o.value()) + " " + unit, code + " · rok 2024"),
                        () -> card.setMetric("—", "Brak danych z 2024 r."));
    }

    @FXML
    private void onClose() {
        ((Stage) closeButton.getScene().getWindow()).close();
    }
}
