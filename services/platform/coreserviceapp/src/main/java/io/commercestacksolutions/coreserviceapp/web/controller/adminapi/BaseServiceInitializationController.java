package io.commercestacksolutions.coreserviceapp.web.controller.adminapi;

import io.commercestacksolutions.commons.service.setup.AbstractSetupDataImporter;
import io.commercestacksolutions.commons.service.setup.SelectiveDataImportManager;
import io.commercestacksolutions.commons.service.setup.SetupDataImporter;
import io.commercestacksolutions.coreserviceapp.config.security.BaseAuthorizationContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Extensible base controller for the Service Data Initialization API
 * ({@code GET /preview} and {@code POST /load}), following the Open-Closed Principle.
 *
 * <p>Uses {@code @permissionSecurityService.hasPermissionForAction('ServiceInitialization', 'write')}
 * so the permission prefix is resolved dynamically from the application's
 * {@code ApiContextResolver} (e.g. {@code priceprovider.admin:ServiceInitialization:write} or
 * {@code productdataprovider.admin:ServiceInitialization:write}).</p>
 *
 * <p>Subclasses annotate themselves with {@code @RestController} and
 * {@code @RequestMapping("/admin/api/service-initialization")}, provide the preview file lists /
 * directories, and implement {@link #executeLoad(boolean, boolean)} using either
 * {@link #executeAsyncLoad(SelectiveDataImportManager, boolean, boolean)},
 * {@link #executeSyncLoad(List, boolean, boolean)}, or custom import logic.</p>
 */
@Tag(name = "ServiceInitialization", description = "Service data initialization API")
public abstract class BaseServiceInitializationController {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @Operation(summary = "Get preview of data files", responses = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved file list")
    })
    @PreAuthorize("@permissionSecurityService.hasExactPermissionInCurrentContext('ServiceInitialization:write')")
    @GetMapping("/preview")
    public ResponseEntity<Map<String, Object>> getDataFilesPreview() {
        Map<String, Object> preview = new LinkedHashMap<>();
        preview.put("essentialFiles", getEssentialDataFiles());
        preview.put("sampleFiles", getSampleDataFiles());
        preview.put("essentialDataDirectory", getEssentialDataDirectory());
        preview.put("sampleDataDirectory", getSampleDataDirectory());
        return ResponseEntity.ok(preview);
    }

    @Operation(summary = "Load service data",
            description = "Loads the selected essential and/or sample service initialization data.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Data loaded successfully (synchronous mode)"),
                    @ApiResponse(responseCode = "201", description = "Data loading started successfully (asynchronous mode)"),
                    @ApiResponse(responseCode = "400", description = "Invalid request - at least one data type must be selected")
            })
    @PreAuthorize("@permissionSecurityService.hasExactPermissionInCurrentContext('ServiceInitialization:write')")
    @PostMapping("/load")
    public ResponseEntity<Map<String, String>> loadData(
            @RequestParam(name = "essential", required = false, defaultValue = "false") boolean essential,
            @RequestParam(name = "sample", required = false, defaultValue = "false") boolean sample) {

        if (!essential && !sample) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "At least one data type (essential or sample) must be selected"));
        }

        return executeLoad(essential, sample);
    }

    protected abstract List<String> getEssentialDataFiles();

    protected abstract List<String> getSampleDataFiles();

    protected abstract String getEssentialDataDirectory();

    protected abstract String getSampleDataDirectory();

    /**
     * Extension hook executing the requested essential and/or sample data import.
     * Subclasses may delegate to {@link #executeAsyncLoad(SelectiveDataImportManager, boolean, boolean)}
     * or {@link #executeSyncLoad(List, boolean, boolean)}, or supply custom behavior.
     */
    protected abstract ResponseEntity<Map<String, String>> executeLoad(boolean essential, boolean sample);

    /**
     * Reusable asynchronous import execution returning HTTP 201 with {@code status: "accepted"}.
     */
    protected ResponseEntity<Map<String, String>> executeAsyncLoad(
            SelectiveDataImportManager dataImportManager,
            boolean essential,
            boolean sample) {
        try {
            dataImportManager.loadDataAsync(essential, sample);
            String dataTypes = describeDataTypes(essential, sample);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "status", "accepted",
                    "message", "Data loading started in background for " + dataTypes + ". Check server logs for progress."));
        } catch (Exception e) {
            logger.error("Error starting asynchronous service data load", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", "Error starting data load: " + e.getMessage()));
        }
    }

    /**
     * Reusable synchronous import execution running all importers in priority order under
     * bootstrap authorization mode and force-load, returning HTTP 200 with {@code status: "success"}.
     */
    protected ResponseEntity<Map<String, String>> executeSyncLoad(
            List<SetupDataImporter> dataImporters,
            boolean essential,
            boolean sample) {
        List<SetupDataImporter> sorted = dataImporters.stream()
                .sorted(Comparator.comparingInt(SetupDataImporter::getPriority))
                .toList();
        BaseAuthorizationContext.enableBootstrapMode();
        AbstractSetupDataImporter.setForceLoad(true);
        try {
            if (essential) {
                sorted.forEach(SetupDataImporter::loadEssentialData);
            }
            if (sample) {
                sorted.forEach(SetupDataImporter::loadSampleData);
            }
        } catch (RuntimeException e) {
            logger.error("Error loading service data", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "status", "error",
                    "message", "Error loading data: " + e.getMessage()));
        } finally {
            AbstractSetupDataImporter.clearForceLoad();
            BaseAuthorizationContext.disableBootstrapMode();
        }
        String dataTypes = describeDataTypes(essential, sample);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Data loading completed for " + dataTypes + "."));
    }

    /**
     * Helper listing all {@code .json} files in the given directory sorted alphabetically.
     */
    protected List<String> listJsonFiles(String directory) {
        Path dir = Path.of(directory);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.list(dir)) {
            return paths
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            logger.warn("Cannot list initialize directory {}", dir, e);
            return List.of();
        }
    }

    protected String describeDataTypes(boolean essential, boolean sample) {
        if (essential && sample) {
            return "essential and sample data";
        }
        return essential ? "essential data" : "sample data";
    }
}
