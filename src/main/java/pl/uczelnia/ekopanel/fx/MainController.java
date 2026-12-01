package pl.uczelnia.ekopanel.fx;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Orientation;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import pl.uczelnia.ekopanel.io.GusCsvPackageReader;
import pl.uczelnia.ekopanel.model.Indicator;
import pl.uczelnia.ekopanel.model.Observation;
import pl.uczelnia.ekopanel.model.Region;
import pl.uczelnia.ekopanel.model.Statistics;
import pl.uczelnia.ekopanel.service.ChangeCalculator;
import pl.uczelnia.ekopanel.service.Numbers;
import pl.uczelnia.ekopanel.service.ObservationService;
import pl.uczelnia.ekopanel.service.StatisticsService;

/**
 * Kontroler głównego okna (main-view.fxml).
 * Uwaga: nie importujemy javafx.scene.layout.* — klasa javafx.scene.layout.Region
 * kolidowałaby z rekordem domenowym pl.uczelnia.ekopanel.model.Region.
 */
public class MainController {

    // ---------------------------------------------------------------- widok: szkielet (Zad. 2.2)
    @FXML private BorderPane root;
    @FXML private Label statusLabel;
    @FXML private MenuBar menuBar;
    @FXML private TilePane kpiPane;
    @FXML private TabPane tabs;
    @FXML private SplitPane dataSplit;
    @FXML private VBox chartBox;
    @FXML private VBox calculatorBox;
    @FXML private VBox loadingOverlay;

    // ---------------------------------------------------------------- pasek filtra (Zad. 2.2, etap 4)
    @FXML private ComboBox<Indicator> filterIndicatorCombo;
    @FXML private TextField filterField;
    @FXML private Button importButton;

    // ---------------------------------------------------------------- karty KPI (Zad. 2.3)
    @FXML private MetricCard countCard;
    @FXML private MetricCard meanCard;
    @FXML private MetricCard medianCard;
    @FXML private MetricCard sdCard;

    // ---------------------------------------------------------------- menu motywu (Zad. 2.4)
    @FXML private RadioMenuItem systemThemeItem;
    @FXML private RadioMenuItem lightThemeItem;
    @FXML private RadioMenuItem darkThemeItem;

    // ---------------------------------------------------------------- formularz (Zad. 2.4, etap 2)
    @FXML private TextField yearField;
    @FXML private ComboBox<Region> regionCombo;
    @FXML private ComboBox<Indicator> indicatorCombo;
    @FXML private TextField valueField;
    @FXML private CheckBox includedBox;
    @FXML private Button deleteButton;

    // ---------------------------------------------------------------- tabela (Zad. 2.4, etap 3)
    @FXML private TableView<Observation> table;
    @FXML private TableColumn<Observation, Integer> yearCol;
    @FXML private TableColumn<Observation, String> regionCodeCol;
    @FXML private TableColumn<Observation, String> regionNameCol;
    @FXML private TableColumn<Observation, String> indicatorCol;
    @FXML private TableColumn<Observation, BigDecimal> valueCol;
    @FXML private TableColumn<Observation, String> unitCol;
    @FXML private TableColumn<Observation, Boolean> includedCol;

    // ---------------------------------------------------------------- wykres (Zad. 2.7, etap 2)
    @FXML private ComboBox<Indicator> chartIndicatorCombo;
    @FXML private LineChart<Number, Number> rateChart;
    @FXML private NumberAxis yearAxis;
    @FXML private NumberAxis valueAxis;

    // ---------------------------------------------------------------- kalkulator (Zad. 2.7, etap 3)
    @FXML private TextField startRateField;
    @FXML private TextField endRateField;
    @FXML private Label calcResultLabel;

    // ---------------------------------------------------------------- stan i usługi
    private ObservationService service;
    private ThemeManager themeManager;

    private final ObservableList<Observation> masterRows = FXCollections.observableArrayList();
    private final FilteredList<Observation> filtered = new FilteredList<>(masterRows, r -> true);
    private final SortedList<Observation> sorted = new SortedList<>(filtered);
    private final Map<String, Region> regionsByCode = new HashMap<>();
    private final Map<String, Indicator> indicatorsByCode = new HashMap<>();
    private final StatisticsService statisticsService = new StatisticsService();
    private final ChangeCalculator changeCalculator = new ChangeCalculator();
    private final NumberFormat nf = createDecimalFormat();

    /** id edytowanego rekordu; null oznacza tryb nowej obserwacji. */
    private Long editedId = null;

    private record LoadedBatch(List<Region> regions, List<Indicator> indicators, List<Observation> observations) {}

    // =================================================================== inicjalizacja

    private static NumberFormat createDecimalFormat() {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.of("pl", "PL"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format;
    }

    /** Format do pól edycji: bez separatora tysięcy (np. 6980,00), aby Numbers.parseDecimal go przyjął. */
    private static String formatForEdit(BigDecimal value) {
        return value == null ? ""
                : value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    @FXML
    private void initialize() {
        countCard.setMetric("—", "Brak danych");
        meanCard.setMetric("—", "Brak danych");
        medianCard.setMetric("—", "Brak danych");
        sdCard.setMetric("—", "Brak danych");

        // Łańcuch ObservableList -> FilteredList -> SortedList
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        yearCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().year()));
        regionCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().regionCode()));
        regionNameCol.setCellValueFactory(c -> {
            Region r = regionsByCode.get(c.getValue().regionCode());
            return new SimpleStringProperty(r != null ? r.name() : c.getValue().regionCode());
        });
        indicatorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().indicatorCode()));
        valueCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().value()));
        unitCol.setCellValueFactory(c -> {
            Indicator ind = indicatorsByCode.get(c.getValue().indicatorCode());
            return new SimpleStringProperty(ind != null ? ind.unit() : "");
        });
        includedCol.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().included()));

        configureInlineEditing();

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
            if (newRow != null) fillForm(newRow);
        });
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        filterIndicatorCombo.valueProperty().addListener((o, oldV, newV) -> updateFilter());
        filterField.textProperty().addListener((o, oldV, newV) -> updateFilter());
        chartIndicatorCombo.valueProperty().addListener((o, oldV, newV) -> refreshChart());
        // Lata na osi X bez separatora tysięcy (domyślnie polski format dałby "2 020").
        yearAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override public String toString(Number n) { return n == null ? "" : String.valueOf(n.intValue()); }
            @Override public Number fromString(String s) { return Integer.valueOf(s.strip()); }
        });

        root.widthProperty().addListener((obs, oldW, newW) -> updateSplitOrientation(newW.doubleValue()));
    }

    /** Zad. 2.5, etap 5: edycja w miejscu kolumn Analiza (CheckBox) i Wartość (TextField). */
    private void configureInlineEditing() {
        table.setEditable(true);
        valueCol.setEditable(true);
        includedCol.setEditable(true);

        includedCol.setCellFactory(col -> new TableCell<>() {
            private final CheckBox checkBox = new CheckBox();
            {
                checkBox.setOnAction(e -> {
                    if (getIndex() < 0 || getIndex() >= getTableView().getItems().size()) return;
                    Observation old = getTableView().getItems().get(getIndex());
                    service.save(new Observation(old.id(), old.year(), old.regionCode(),
                            old.indicatorCode(), old.value(), checkBox.isSelected()));
                    masterRows.setAll(service.findAllObservations());
                    refreshSummary();
                    refreshChart();
                });
            }

            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setSelected(item);
                    setGraphic(checkBox);
                }
            }
        });

        valueCol.setCellFactory(col -> new TableCell<>() {
            private final TextField editor = new TextField();
            {
                editor.setOnAction(e -> {
                    try {
                        commitEdit(Numbers.parseDecimal(editor.getText()));
                    } catch (IllegalArgumentException ex) {
                        showError(ex.getMessage());
                    }
                });
            }

            @Override public void startEdit() {
                super.startEdit();
                if (getItem() != null) {
                    editor.setText(formatForEdit(getItem()));
                    setText(null);
                    setGraphic(editor);
                    editor.selectAll();
                    editor.requestFocus();
                }
            }

            @Override public void cancelEdit() {
                super.cancelEdit();
                setGraphic(null);
                setText(getItem() == null ? null : nf.format(getItem()));
            }

            @Override protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); }
                else if (isEditing()) { editor.setText(formatForEdit(item)); setText(null); setGraphic(editor); }
                else { setGraphic(null); setText(nf.format(item)); }
            }
        });

        valueCol.setOnEditCommit(event -> {
            Observation old = event.getRowValue();
            try {
                service.save(new Observation(old.id(), old.year(), old.regionCode(),
                        old.indicatorCode(), event.getNewValue(), old.included()));
                masterRows.setAll(service.findAllObservations());
                refreshSummary();
                refreshChart();
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
                table.refresh();
            }
        });
    }

    public void setService(ObservationService service) {
        this.service = service;
        reloadDictionaries();
        if (service.findAllObservations().isEmpty()) {
            service.save(new Observation(null, 2024, "PL82", "UNEMP_RATE", new BigDecimal("6.10"), true));
        }
        masterRows.setAll(service.findAllObservations());
        updateFilter();
        statusLabel.setText("Gotowe. Rekordów w pamięci: " + masterRows.size() + ".");
    }

    public void setThemeManager(ThemeManager themeManager) {
        this.themeManager = themeManager;
        switch (themeManager.getMode()) {
            case LIGHT -> lightThemeItem.setSelected(true);
            case DARK -> darkThemeItem.setSelected(true);
            case SYSTEM -> systemThemeItem.setSelected(true);
        }
    }

    /** Odświeża mapy słownikowe i listy rozwijane po starcie oraz po imporcie pakietu CSV. */
    private void reloadDictionaries() {
        List<Region> regions = service.findAllRegions();
        List<Indicator> indicators = service.findAllIndicators();

        regionsByCode.clear();
        for (Region r : regions) {
            regionsByCode.put(r.code(), r);
        }
        indicatorsByCode.clear();
        for (Indicator ind : indicators) {
            indicatorsByCode.put(ind.code(), ind);
        }

        regionCombo.getItems().setAll(regions);
        regions.stream().filter(r -> "PL82".equals(r.code())).findFirst()
                .ifPresentOrElse(regionCombo::setValue, () -> regionCombo.getSelectionModel().selectFirst());

        indicatorCombo.getItems().setAll(indicators);
        indicators.stream().filter(i -> "UNEMP_RATE".equals(i.code())).findFirst()
                .ifPresentOrElse(indicatorCombo::setValue, () -> indicatorCombo.getSelectionModel().selectFirst());

        // Filtr: pozycja null = "Wszystkie wskaźniki"
        List<Indicator> filterOptions = new ArrayList<>();
        filterOptions.add(null);
        filterOptions.addAll(indicators);
        filterIndicatorCombo.getItems().setAll(filterOptions);
        filterIndicatorCombo.setButtonCell(new AllIndicatorsCell());
        filterIndicatorCombo.setCellFactory(cb -> new AllIndicatorsCell());
        indicators.stream().filter(i -> "UNEMP_RATE".equals(i.code())).findFirst()
                .ifPresent(filterIndicatorCombo::setValue);

        chartIndicatorCombo.getItems().setAll(indicators);
        indicators.stream().filter(i -> "UNEMP_RATE".equals(i.code())).findFirst()
                .ifPresentOrElse(chartIndicatorCombo::setValue, () -> chartIndicatorCombo.getSelectionModel().selectFirst());
    }

    /** Komórka listy filtra wyświetlająca null jako "Wszystkie wskaźniki". */
    private static final class AllIndicatorsCell extends ListCell<Indicator> {
        @Override protected void updateItem(Indicator item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty ? null : (item == null ? "Wszystkie wskaźniki" : item.toString()));
        }
    }

    // =================================================================== menu Widok / Plik / Pomoc

    @FXML private void onShowDataTab() { tabs.getSelectionModel().select(0); }
    @FXML private void onShowChartTab() { tabs.getSelectionModel().select(1); }
    @FXML private void onShowCalculatorTab() { tabs.getSelectionModel().select(2); }
    @FXML private void onExit() { Platform.exit(); }

    @FXML
    private void onAbout() {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.initOwner(root.getScene().getWindow());
        info.setTitle("O programie EkoPanel");
        info.setHeaderText("EkoPanel — Bank Danych Lokalnych GUS");
        info.setContentText("Trzy encje: Region, Indicator, Observation.\nŚrodowisko: JDK "
                + System.getProperty("java.version") + ", JavaFX 27.");
        if (themeManager != null) themeManager.styleDialog(info);
        info.showAndWait();
    }

    @FXML
    private void onThemeChange() {
        if (themeManager == null) return;
        if (lightThemeItem.isSelected()) themeManager.setMode(ThemeMode.LIGHT);
        else if (darkThemeItem.isSelected()) themeManager.setMode(ThemeMode.DARK);
        else themeManager.setMode(ThemeMode.SYSTEM);
    }

    // =================================================================== CRUD (Zad. 2.5)

    private void fillForm(Observation obs) {
        editedId = obs.id();
        yearField.setText(String.valueOf(obs.year()));
        Region reg = regionsByCode.get(obs.regionCode());
        if (reg != null) regionCombo.setValue(reg);
        Indicator ind = indicatorsByCode.get(obs.indicatorCode());
        if (ind != null) indicatorCombo.setValue(ind);
        valueField.setText(formatForEdit(obs.value()));
        includedBox.setSelected(obs.included());
    }

    private void showError(String message) {
        statusLabel.setText("Błąd: " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.initOwner(root.getScene().getWindow());
        alert.setHeaderText("Błąd danych");
        if (themeManager != null) themeManager.styleDialog(alert);
        alert.showAndWait();
    }

    @FXML
    private void onEditSelected() {
        Observation selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            fillForm(selected);
            valueField.requestFocus();
        }
    }

    @FXML
    private void onNew() {
        editedId = null;
        table.getSelectionModel().clearSelection();
        yearField.setText("2025");
        valueField.setText("5,80");
        includedBox.setSelected(true);
        statusLabel.setText("Tryb nowej obserwacji.");
    }

    @FXML
    private void onSave() {
        try {
            int year;
            try {
                year = Integer.parseInt(yearField.getText().strip());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Rok musi być liczbą całkowitą.");
            }
            Region region = regionCombo.getValue();
            Indicator indicator = indicatorCombo.getValue();
            if (region == null || indicator == null) {
                throw new IllegalArgumentException("Należy wybrać województwo oraz wskaźnik GUS.");
            }
            BigDecimal value = Numbers.parseDecimal(valueField.getText());
            service.save(new Observation(editedId, year, region.code(),
                    indicator.code(), value, includedBox.isSelected()));
            masterRows.setAll(service.findAllObservations());
            updateFilter();
            editedId = null;
            table.getSelectionModel().clearSelection();
            statusLabel.setText("Zapisano obserwację.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    @FXML
    private void onDelete() {
        Observation selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Usunąć obserwację " + selected.year() + " / "
                        + selected.regionCode() + " / " + selected.indicatorCode() + "?");
        confirm.initOwner(root.getScene().getWindow());
        confirm.setTitle("Potwierdzenie usunięcia");
        confirm.setHeaderText(null);
        if (themeManager != null) themeManager.styleDialog(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            service.delete(selected.id());
            masterRows.setAll(service.findAllObservations());
            updateFilter();
            onNew();
            statusLabel.setText("Usunięto obserwację.");
        }
    }

    // =================================================================== filtr i karty KPI

    private void updateFilter() {
        Indicator selectedInd = filterIndicatorCombo.getValue();
        String query = filterField.getText() == null ? ""
                : filterField.getText().strip().toLowerCase(Locale.ROOT);

        filtered.setPredicate(obs -> {
            if (selectedInd != null && !obs.indicatorCode().equals(selectedInd.code())) {
                return false;
            }
            if (query.isEmpty()) {
                return true;
            }
            Region r = regionsByCode.get(obs.regionCode());
            String regName = r != null ? r.name().toLowerCase(Locale.ROOT) : "";
            return obs.regionCode().toLowerCase(Locale.ROOT).contains(query)
                    || regName.contains(query);
        });
        refreshSummary();
        refreshChart();
    }

    private void refreshSummary() {
        Statistics stats = statisticsService.calculate(filtered);
        Indicator selectedInd = filterIndicatorCombo.getValue();

        if (stats.count() == 0) {
            countCard.setMetric("0", "Widocznych wierszy: " + filtered.size());
            meanCard.setMetric("—", "Brak danych");
            medianCard.setMetric("—", "Brak danych");
            sdCard.setMetric("—", "Brak danych");
            return;
        }

        countCard.setMetric("N = " + stats.count(), "Widocznych wierszy: " + filtered.size());
        if (selectedInd == null) {
            meanCard.setMetric("—", "Wybierz jeden wskaźnik");
            medianCard.setMetric("—", "Wybierz jeden wskaźnik");
            sdCard.setMetric("—", "Wybierz jeden wskaźnik");
            return;
        }

        boolean percent = "%".equals(selectedInd.unit());
        String valUnit = percent ? " %" : " " + selectedInd.unit();
        String sdUnit = percent ? " p.p." : " " + selectedInd.unit();

        meanCard.setMetric(nf.format(stats.mean()) + valUnit, selectedInd.code());
        medianCard.setMetric(nf.format(stats.median()) + valUnit,
                "Min: " + nf.format(stats.min()) + " · Max: " + nf.format(stats.max()));
        String sdText = stats.sampleSd() == null ? "—" : nf.format(stats.sampleSd()) + sdUnit;
        sdCard.setMetric(sdText, "d = " + nf.format(stats.meanAbsDeviation()) + sdUnit);
    }

    // =================================================================== wykres (Zad. 2.7)

    private void refreshChart() {
        if (rateChart == null || chartIndicatorCombo == null) return;
        Indicator ind = chartIndicatorCombo.getValue();
        if (ind == null) {
            rateChart.getData().clear();
            return;
        }
        valueAxis.setLabel("Wartość [" + ind.unit() + "]");
        String query = filterField.getText() == null ? ""
                : filterField.getText().strip().toLowerCase(Locale.ROOT);

        Map<String, List<Observation>> byRegion = new TreeMap<>();
        int minYear = Integer.MAX_VALUE;
        int maxYear = Integer.MIN_VALUE;

        for (Observation obs : masterRows) {
            if (!obs.included() || obs.value() == null || !ind.code().equals(obs.indicatorCode())) {
                continue;
            }
            Region r = regionsByCode.get(obs.regionCode());
            String regName = r != null ? r.name().toLowerCase(Locale.ROOT) : "";
            if (!query.isEmpty() && !obs.regionCode().toLowerCase(Locale.ROOT).contains(query)
                    && !regName.contains(query)) {
                continue;
            }
            byRegion.computeIfAbsent(obs.regionCode(), k -> new ArrayList<>()).add(obs);
            minYear = Math.min(minYear, obs.year());
            maxYear = Math.max(maxYear, obs.year());
        }

        if (minYear <= maxYear) {
            yearAxis.setLowerBound(minYear);
            yearAxis.setUpperBound(Math.max(maxYear, minYear + 1));
        }

        List<XYChart.Series<Number, Number>> seriesList = new ArrayList<>();
        for (var entry : byRegion.entrySet()) {
            Region r = regionsByCode.get(entry.getKey());
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            series.setName(r != null ? r.toString() : entry.getKey());
            entry.getValue().stream()
                    .sorted(Comparator.comparingInt(Observation::year))
                    .forEach(o -> series.getData().add(new XYChart.Data<>(o.year(), o.value())));
            seriesList.add(series);
        }
        rateChart.getData().setAll(seriesList);
    }

    @FXML
    private void onShowOnChart() {
        Observation selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Indicator ind = indicatorsByCode.get(selected.indicatorCode());
            if (ind != null) chartIndicatorCombo.setValue(ind);
            filterField.setText(selected.regionCode());
        }
        tabs.getSelectionModel().select(1);
    }

    // =================================================================== import CSV w tle (Zad. 2.7)

    @FXML
    private void onImport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Wybierz plik obserwacji GUS BDL (CSV)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Pliki CSV", "*.csv"));
        Path dataDir = Path.of("data");
        if (Files.isDirectory(dataDir)) {
            chooser.setInitialDirectory(dataDir.toFile());
        }
        File selectedFile = chooser.showOpenDialog(root.getScene().getWindow());
        if (selectedFile == null) {
            return;
        }
        Path obsPath = selectedFile.toPath();

        Task<LoadedBatch> task = new Task<>() {
            @Override
            protected LoadedBatch call() throws Exception {
                GusCsvPackageReader reader = new GusCsvPackageReader();
                Path parent = obsPath.getParent();
                List<Region> regs = (parent != null && Files.exists(parent.resolve("regions.csv")))
                        ? reader.readRegions(parent.resolve("regions.csv"))
                        : service.findAllRegions();
                List<Indicator> inds = (parent != null && Files.exists(parent.resolve("indicators.csv")))
                        ? reader.readIndicators(parent.resolve("indicators.csv"))
                        : service.findAllIndicators();

                Map<String, Region> regMap = new HashMap<>();
                regs.forEach(r -> regMap.put(r.code(), r));
                Map<String, Indicator> indMap = new HashMap<>();
                inds.forEach(i -> indMap.put(i.code(), i));

                List<Observation> obs = reader.readObservations(obsPath, regMap, indMap);
                return new LoadedBatch(regs, inds, obs);
            }
        };

        task.setOnRunning(e -> {
            loadingOverlay.setVisible(true);
            loadingOverlay.setManaged(true);
            statusLabel.setText("Wczytywanie pakietu GUS…");
        });
        task.setOnSucceeded(e -> {
            loadingOverlay.setVisible(false);
            loadingOverlay.setManaged(false);
            LoadedBatch batch = task.getValue();
            try {
                service.replaceDataset(batch.regions(), batch.indicators(), batch.observations());
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
                return;
            }
            reloadDictionaries();
            masterRows.setAll(service.findAllObservations());
            updateFilter();
            onNew();
            statusLabel.setText("Wczytano " + batch.observations().size() + " obserwacji ("
                    + batch.regions().size() + " regionów, " + batch.indicators().size() + " wskaźniki).");
        });
        task.setOnFailed(e -> {
            loadingOverlay.setVisible(false);
            loadingOverlay.setManaged(false);
            Throwable ex = task.getException();
            showError(ex != null ? ex.getMessage() : "Błąd importu pakietu CSV.");
        });

        Thread worker = new Thread(task, "gus-csv-import");
        worker.setDaemon(true);
        worker.start();
    }

    // =================================================================== kalkulator (Zad. 2.7)

    @FXML
    private void onCalculate() {
        try {
            BigDecimal start = Numbers.parseDecimal(startRateField.getText());
            BigDecimal end = Numbers.parseDecimal(endRateField.getText());
            BigDecimal diff = changeCalculator.difference(start, end);
            BigDecimal rel = changeCalculator.relativeChange(start, end);
            BigDecimal idx = changeCalculator.dynamicsIndex(start, end);
            String diffSign = diff.signum() > 0 ? "+" : "";
            String relSign = rel.signum() > 0 ? "+" : "";
            calcResultLabel.setText("Przyrost: " + diffSign + formatForEdit(diff)
                    + "; tempo zmian: " + relSign + nf.format(rel)
                    + " %; indeks dynamiki: " + nf.format(idx) + " %");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    // =================================================================== okno szczegółów (Zad. 2.6)

    @FXML
    private void onShowRegionDetails() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/region-details.fxml"));
            Parent dialogRoot = loader.load();

            Observation selectedRow = table.getSelectionModel().getSelectedItem();
            Region region = selectedRow != null
                    ? regionsByCode.get(selectedRow.regionCode())
                    : regionCombo.getValue();
            if (region == null) {
                showError("Brak wybranego województwa.");
                return;
            }
            List<Observation> regionObs = service.findAllObservations().stream()
                    .filter(o -> region.code().equals(o.regionCode()))
                    .toList();
            RegionDetailsController controller = loader.getController();
            controller.setRegionData(region, service.findAllIndicators(), regionObs);

            Stage dialog = new Stage();
            dialog.setTitle("Szczegóły regionu: " + region.name());
            dialog.initOwner(root.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            Scene dialogScene = new Scene(dialogRoot, 760, 440);
            if (themeManager != null) {
                themeManager.registerScene(dialogScene);
                dialog.setOnHidden(ev -> themeManager.unregisterScene(dialogScene));
            } else {
                dialogScene.getStylesheets().setAll(root.getScene().getStylesheets());
            }
            dialog.setScene(dialogScene);
            dialog.showAndWait();
        } catch (IOException ex) {
            showError("Nie udało się otworzyć okna szczegółów: " + ex.getMessage());
        }
    }

    // =================================================================== responsywność (Zad. 2.8)

    private void updateSplitOrientation(double width) {
        if (width < 760 && dataSplit.getOrientation() != Orientation.VERTICAL) {
            dataSplit.setOrientation(Orientation.VERTICAL);
            dataSplit.setDividerPositions(0.45);
        } else if (width >= 760 && dataSplit.getOrientation() != Orientation.HORIZONTAL) {
            dataSplit.setOrientation(Orientation.HORIZONTAL);
            dataSplit.setDividerPositions(0.32);
        }
    }
}
