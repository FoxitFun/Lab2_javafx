package pl.uczelnia.ekopanel.fx;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import pl.uczelnia.ekopanel.repository.MemoryObservationRepository;
import pl.uczelnia.ekopanel.service.ObservationService;

/**
 * Klasa startowa aplikacji JavaFX (uruchamiana przez Maven: javafx:run).
 * Wczytuje widok główny z FXML, wstrzykuje serwis do kontrolera i podpina menedżer motywów.
 */
public class FxApp extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-view.fxml"));
        Parent root = loader.load();

        ObservationService service = new ObservationService(new MemoryObservationRepository());
        MainController controller = loader.getController();
        controller.setService(service);

        Scene scene = new Scene(root, 1080, 720);
        ThemeManager themeManager = new ThemeManager();
        themeManager.registerScene(scene);
        controller.setThemeManager(themeManager);

        stage.setTitle("EkoPanel — GUS BDL");
        stage.setMinWidth(480);
        stage.setMinHeight(360);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
