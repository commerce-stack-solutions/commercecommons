package io.commercestacksolutions.coreserviceapp.web.controller.adminapi;

import io.commercestacksolutions.commons.service.setup.SelectiveDataImportManager;
import io.commercestacksolutions.commons.service.setup.SetupDataImporter;
import io.commercestacksolutions.coreserviceapp.config.security.BaseAuthorizationContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BaseServiceInitializationControllerTest {

    @Test
    void previewReturnsFilesAndDirectories(@TempDir Path tempDir) throws Exception {
        Path essentialDir = Files.createDirectory(tempDir.resolve("essential"));
        Path sampleDir = Files.createDirectory(tempDir.resolve("sample"));
        Files.writeString(essentialDir.resolve("B.json"), "{}");
        Files.writeString(essentialDir.resolve("A.json"), "{}");
        Files.writeString(essentialDir.resolve("README.txt"), "ignore");
        Files.writeString(sampleDir.resolve("Sample.json"), "{}");

        String baseFolder = tempDir.toString() + "/";
        BaseServiceInitializationController controller = new BaseServiceInitializationController() {
            @Override
            protected List<String> getEssentialDataFiles() {
                return listJsonFiles(getEssentialDataDirectory());
            }

            @Override
            protected List<String> getSampleDataFiles() {
                return listJsonFiles(getSampleDataDirectory());
            }

            @Override
            protected String getEssentialDataDirectory() {
                return baseFolder + "essential/";
            }

            @Override
            protected String getSampleDataDirectory() {
                return baseFolder + "sample/";
            }

            @Override
            protected ResponseEntity<Map<String, String>> executeLoad(boolean essential, boolean sample) {
                return ResponseEntity.ok(Map.of("status", "success"));
            }
        };

        ResponseEntity<Map<String, Object>> response = controller.getDataFilesPreview();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(List.of("A.json", "B.json"), response.getBody().get("essentialFiles"));
        assertEquals(List.of("Sample.json"), response.getBody().get("sampleFiles"));
        assertEquals(baseFolder + "essential/", response.getBody().get("essentialDataDirectory"));
        assertEquals(baseFolder + "sample/", response.getBody().get("sampleDataDirectory"));
    }

    @Test
    void rejectsLoadWhenNeitherEssentialNorSampleSelected() {
        BaseServiceInitializationController controller = new SyncController(List.of());
        ResponseEntity<Map<String, String>> response = controller.loadData(false, false);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("error", response.getBody().get("status"));
    }

    @Test
    void executesSyncImportersInPriorityOrderWithBootstrapMode() {
        List<String> order = new ArrayList<>();
        SetupDataImporter second = new RecordingImporter(20, "second", order);
        SetupDataImporter first = new RecordingImporter(10, "first", order);

        SyncController controller = new SyncController(List.of(second, first));
        ResponseEntity<Map<String, String>> response = controller.loadData(true, true);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("success", response.getBody().get("status"));
        assertEquals(List.of("first:essential:bootstrap=true", "second:essential:bootstrap=true",
                "first:sample:bootstrap=true", "second:sample:bootstrap=true"), order);
        assertFalse(BaseAuthorizationContext.isBootstrapMode());
    }

    @Test
    void executesAsyncLoadAndReturns201Accepted() {
        SelectiveDataImportManager manager = mock(SelectiveDataImportManager.class);
        AsyncController controller = new AsyncController(manager);

        ResponseEntity<Map<String, String>> response = controller.loadData(true, false);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("accepted", response.getBody().get("status"));
        verify(manager).loadDataAsync(true, false);
    }

    @Test
    void endpointsUseDynamicPermissionSecurityServiceExpression() throws Exception {
        Method preview = BaseServiceInitializationController.class.getMethod("getDataFilesPreview");
        Method load = BaseServiceInitializationController.class.getMethod("loadData", boolean.class, boolean.class);

        PreAuthorize previewAuth = preview.getAnnotation(PreAuthorize.class);
        PreAuthorize loadAuth = load.getAnnotation(PreAuthorize.class);
        assertNotNull(previewAuth);
        assertNotNull(loadAuth);
        assertTrue(previewAuth.value().contains("hasExactPermissionInCurrentContext('ServiceInitialization:write')"));
        assertTrue(loadAuth.value().contains("hasExactPermissionInCurrentContext('ServiceInitialization:write')"));
    }

    private static class SyncController extends BaseServiceInitializationController {
        private final List<SetupDataImporter> importers;

        SyncController(List<SetupDataImporter> importers) {
            this.importers = importers;
        }

        @Override
        protected List<String> getEssentialDataFiles() {
            return List.of();
        }

        @Override
        protected List<String> getSampleDataFiles() {
            return List.of();
        }

        @Override
        protected String getEssentialDataDirectory() {
            return "essential/";
        }

        @Override
        protected String getSampleDataDirectory() {
            return "sample/";
        }

        @Override
        protected ResponseEntity<Map<String, String>> executeLoad(boolean essential, boolean sample) {
            return executeSyncLoad(importers, essential, sample);
        }
    }

    private static class AsyncController extends BaseServiceInitializationController {
        private final SelectiveDataImportManager manager;

        AsyncController(SelectiveDataImportManager manager) {
            this.manager = manager;
        }

        @Override
        protected List<String> getEssentialDataFiles() {
            return List.of();
        }

        @Override
        protected List<String> getSampleDataFiles() {
            return List.of();
        }

        @Override
        protected String getEssentialDataDirectory() {
            return "essential/";
        }

        @Override
        protected String getSampleDataDirectory() {
            return "sample/";
        }

        @Override
        protected ResponseEntity<Map<String, String>> executeLoad(boolean essential, boolean sample) {
            return executeAsyncLoad(manager, essential, sample);
        }
    }

    private static class RecordingImporter implements SetupDataImporter {
        private final int priority;
        private final String name;
        private final List<String> log;

        RecordingImporter(int priority, String name, List<String> log) {
            this.priority = priority;
            this.name = name;
            this.log = log;
        }

        @Override
        public void loadEssentialData() {
            log.add(name + ":essential:bootstrap=" + BaseAuthorizationContext.isBootstrapMode());
        }

        @Override
        public void loadSampleData() {
            log.add(name + ":sample:bootstrap=" + BaseAuthorizationContext.isBootstrapMode());
        }

        @Override
        public int getPriority() {
            return priority;
        }
    }
}
