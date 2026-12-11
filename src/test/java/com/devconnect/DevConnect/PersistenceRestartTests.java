package com.devconnect.DevConnect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceRestartTests {
    @TempDir
    Path directory;

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void recordsAndRelationshipsSurviveApplicationRestart() throws Exception {
        long developerId;
        long projectId;
        JsonNode developer;
        JsonNode project;
        try (var app = start()) {
            int port = app.getWebServer().getPort();
            JsonNode skill = request(port, "POST", "/skills", "{\"name\":\"SQL\",\"category\":\"Database\"}", 201);
            developer = request(port, "POST", "/developers", """
                    {"name":"Persistent","email":"persistent@example.test","phoneNumber":"50001","bio":"Data",
                    "skillIds":[%d]}
                    """.formatted(skill.get("skillId").asLong()), 201);
            developerId = developer.get("developerId").asLong();
            developer = request(port, "PATCH", "/developers/" + developerId, "{\"city\":\"Pune\"}", 200);
            project = request(port, "POST", "/projects", """
                    {"title":"Persistent project","description":"Restart test","status":"OPEN","ownerId":%d,
                    "members":[{"developerId":%d,"memberRole":"OWNER"}]}
                    """.formatted(developerId, developerId), 201);
            projectId = project.get("projectId").asLong();
            project = request(port, "PATCH", "/projects/" + projectId, "{\"status\":\"IN_PROGRESS\"}", 200);
        }
        try (var app = start()) {
            int port = app.getWebServer().getPort();
            assertEquals(developer, request(port, "GET", "/developers/" + developerId, null, 200));
            assertEquals(project, request(port, "GET", "/projects/" + projectId, null, 200));
            assertEquals(1, request(port, "GET", "/projects/developer/" + developerId, null, 200).size());
            assertEquals(1, request(port, "GET", "/projects/search?skill=sql", null, 200).size());
            assertEquals(1, request(port, "GET", "/developers/search?skill=SQL", null, 200).size());
        }
    }

    private ServletWebServerApplicationContext start() {
        return (ServletWebServerApplicationContext) new SpringApplicationBuilder(DevConnectApplication.class)
                .run("--server.port=0", "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("database").toString().replace('\\', '/'),
                        "--spring.datasource.username=sa", "--spring.datasource.password=", "--spring.main.banner-mode=off");
    }

    private JsonNode request(int port, String method, String path, String body, int expected) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), response.body());
        return json.readTree(response.body());
    }
}
