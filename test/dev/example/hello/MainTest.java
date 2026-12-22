package dev.example.hello;

import dev.jpm.api.client.Results;
import dev.jpm.api.json.Jsonc;
import dev.jpm.api.model.Project;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @SuppressWarnings("unchecked")
    private static Project project() {
        String load = """
                { "dir": "/p", "name": "shop", "version": "1.0.0", "workspace": true,
                  "modules": [{ "name": "core", "version": "1.0.0", "dir": "/p/core" }, { "name": "app", "version": "1.2.0", "dir": "/p/app" }] }
                """;
        return Results.project((Map<String, Object>) Jsonc.parse(load));
    }

    @Test
    void greetsEveryModule() {
        assertEquals(
                "jpm says hello to core 1.0.0\njpm says hello to app 1.2.0\n",
                Main.greetings(project(), new Main.Options(List.of(), "jpm", false)));
        assertEquals(
                List.of(
                        Map.of("module", "core", "greeting", "ann says hello to core 1.0.0"),
                        Map.of("module", "app", "greeting", "ann says hello to app 1.2.0")),
                Jsonc.parse(Main.greetings(project(), new Main.Options(List.of(), "ann", true))));
    }

    @Test
    void greetsTheModulesNamed() {
        assertEquals(
                "jpm says hello to app 1.2.0\n",
                Main.greetings(project(), new Main.Options(List.of("app"), "jpm", false)));
        assertThrows(
                IllegalArgumentException.class,
                () -> Main.greetings(project(), new Main.Options(List.of("web"), "jpm", false)));
    }

    @Test
    void parsesItsOptions() {
        assertEquals(new Main.Options(List.of(), "ann", true), Main.parse(List.of("--name", "ann", "--json")));
        assertNull(Main.parse(List.of("--help")));
        assertThrows(IllegalArgumentException.class, () -> Main.parse(List.of("--name")));
        assertThrows(IllegalArgumentException.class, () -> Main.parse(List.of("--loud")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void theManifestDeclaresWhatMainAccepts() throws IOException {
        Map<String, Object> manifest = (Map<String, Object>) Jsonc.parse(Files.readString(Path.of("project.jsonc")));
        Map<String, Object> extension = (Map<String, Object>) manifest.get("extension");
        Map<String, Object> hello =
                (Map<String, Object>) ((Map<String, Object>) extension.get("commands")).get("hello");
        assertEquals(List.of("java:" + Main.class.getName()), hello.get("run"));
        Map<String, Map<String, Object>> options = (Map<String, Map<String, Object>>) hello.get("options");
        for (Map.Entry<String, Map<String, Object>> e : options.entrySet()) {
            List<String> call = e.getValue().containsKey("argument") ? List.of(e.getKey(), "x") : List.of(e.getKey());
            assertTrue(Main.parse(call) != null, e.getKey());
        }
        assertEquals(List.of("core"), Main.parse(List.of("core")).modules());
    }
}
