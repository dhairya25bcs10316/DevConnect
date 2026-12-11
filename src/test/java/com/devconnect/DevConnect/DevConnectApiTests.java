package com.devconnect.DevConnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:api-test;DB_CLOSE_DELAY=-1")
class DevConnectApiTests {
    @LocalServerPort
    private int port;

    @Autowired
    private JsonMapper json;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void developerAndProjectWorkflow() throws Exception {
        JsonNode skill = request("POST", "/skills", """
                {"name":"Java","category":"Language"}
                """, 201);
        long skillId = skill.get("skillId").asLong();
        request("POST", "/skills", "{\"name\":\"java\",\"category\":\"Language\"}", 409);
        assertEquals(1, request("GET", "/skills", null, 200).size());

        String body = """
                {"name":"Owner","email":"owner@example.test","phoneNumber":"10001","bio":"Backend developer",
                "city":"Delhi","yearsOfExperience":2,"gitHubUrl":"https://github.com/test-owner",
                "skillIds":[%d,%d],"developerId":999,"createdAt":"2000-01-01T00:00:00"}
                """.formatted(skillId, skillId);
        JsonNode owner = request("POST", "/developers", body, 201);
        long ownerId = owner.get("developerId").asLong();
        assertNotEquals(999, ownerId);
        assertFalse(owner.get("createdAt").asText().startsWith("2000"));
        assertEquals(1, owner.get("skillIds").size());
        assertFalse(owner.has("ownedProjects"));
        assertFalse(owner.has("enrolledProjects"));
        request("POST", "/developers", body, 409);
        request("POST", "/developers", body.replace("owner@example.test", "different@example.test"), 409);
        request("POST", "/developers", body.replace("owner@example.test", "different@example.test")
                .replace("10001", "10002"), 409);
        assertEquals(1, request("GET", "/developers", null, 200).size());
        assertEquals(1, request("GET", "/developers/search?skill=jAvA", null, 200).size());
        assertEquals(0, request("GET", "/developers/search?skill=Rust", null, 200).size());

        JsonNode member = request("POST", "/developers", """
                {"name":"Member","email":"member@example.test","phoneNumber":"20001","bio":"Contributor",
                "skillIds":[%d]}
                """.formatted(skillId), 201);
        long memberId = member.get("developerId").asLong();
        request("PATCH", "/developers/" + memberId, "{\"email\":\"OWNER@example.test\"}", 409);
        assertEquals("member@example.test", request("GET", "/developers/" + memberId, null, 200).get("email").asText());

        JsonNode patched = request("PATCH", "/developers/" + ownerId, "{\"city\":\"Mumbai\",\"name\":null}", 200);
        assertEquals("Owner", patched.get("name").asText());
        assertEquals("Mumbai", patched.get("city").asText());
        assertEquals(owner.get("createdAt"), patched.get("createdAt"));
        assertEquals(owner.get("skillIds"), patched.get("skillIds"));
        JsonNode replaced = request("PUT", "/developers/" + ownerId, """
                {"name":"Owner updated","email":"owner@example.test","phoneNumber":"10001","bio":"Updated"}
                """, 200);
        assertTrue(replaced.get("city").isNull());
        assertTrue(replaced.get("gitHubUrl").isNull());
        assertTrue(replaced.get("skillIds").isEmpty());
        assertEquals(owner.get("createdAt"), replaced.get("createdAt"));

        JsonNode project = request("POST", "/projects", """
                {"title":"DevConnect","description":"API","status":"OPEN","ownerId":%d,
                "members":[{"developerId":%d,"memberRole":"CONTRIBUTOR"}]}
                """.formatted(ownerId, memberId), 201);
        long projectId = project.get("projectId").asLong();
        assertFalse(project.has("owner"));
        assertEquals(ownerId, project.get("ownerId").asLong());
        assertEquals(1, request("GET", "/projects", null, 200).size());
        assertEquals(project, request("GET", "/projects/" + projectId, null, 200));
        assertEquals(1, request("GET", "/projects/developer/" + ownerId, null, 200).size());
        assertEquals(1, request("GET", "/projects/developer/" + memberId, null, 200).size());
        assertEquals(1, request("GET", "/projects/search?skill=JAVA", null, 200).size());
        assertEquals(0, request("GET", "/projects/search?skill=Rust", null, 200).size());

        JsonNode projectPatch = request("PATCH", "/projects/" + projectId,
                "{\"title\":\"New title\",\"description\":null}", 200);
        assertEquals("API", projectPatch.get("description").asText());
        assertEquals(project.get("members"), projectPatch.get("members"));
        assertEquals(project.get("createdAt"), projectPatch.get("createdAt"));
        request("PATCH", "/projects/" + projectId, """
                {"members":[{"developerId":%d,"memberRole":"CONTRIBUTOR"},
                {"developerId":%d,"memberRole":"MENTOR"}]}
                """.formatted(memberId, memberId), 409);
        request("PATCH", "/projects/" + projectId,
                "{\"ownerId\":999999}", 404);
        assertEquals(ownerId, request("GET", "/projects/" + projectId, null, 200).get("ownerId").asLong());

        JsonNode roleChange = request("PATCH", "/projects/" + projectId,
                "{\"members\":[{\"developerId\":%d,\"memberRole\":\"MENTOR\"}]}".formatted(memberId), 200);
        assertEquals(project.get("members").get(0).get("joinedAt"), roleChange.get("members").get(0).get("joinedAt"));
        assertEquals("MENTOR", roleChange.get("members").get(0).get("memberRole").asText());
        request("PATCH", "/developers/" + ownerId,
                "{\"skillIds\":[%d]}".formatted(skillId), 200);
        assertEquals(1, request("GET", "/projects/search?skill=java", null, 200).size());

        JsonNode fullProject = request("PUT", "/projects/" + projectId, """
                {"title":"Replacement","description":"Done","status":"COMPLETED","ownerId":%d}
                """.formatted(memberId), 200);
        assertTrue(fullProject.get("members").isEmpty());
        assertEquals(project.get("createdAt"), fullProject.get("createdAt"));
        assertEquals(0, request("GET", "/projects/developer/" + ownerId, null, 200).size());
        request("PATCH", "/projects/" + projectId,
                "{\"members\":[{\"developerId\":%d,\"memberRole\":\"ADMIN\"}]}".formatted(ownerId), 200);
        assertEquals(1, request("GET", "/projects/developer/" + ownerId, null, 200).size());
        request("PATCH", "/projects/" + projectId, "{\"members\":[]}", 200);
        assertEquals(0, request("GET", "/projects/developer/" + ownerId, null, 200).size());

        request("DELETE", "/projects/" + projectId, null, 204);
        request("GET", "/projects/" + projectId, null, 404);
        request("DELETE", "/projects/" + projectId, null, 404);
    }

    @Test
    void rejectsInvalidInputsAndReportsMissingResources() throws Exception {
        request("GET", "/developers/999999", null, 404);
        request("GET", "/projects/999999", null, 404);
        request("GET", "/projects/developer/999999", null, 404);
        request("PUT", "/developers/999999", "{}", 404);
        request("PATCH", "/developers/999999", "{}", 404);
        request("PUT", "/projects/999999", "{}", 404);
        request("PATCH", "/projects/999999", "{}", 404);
        request("GET", "/developers/search", null, 400);
        request("GET", "/projects/search", null, 400);
        request("POST", "/developers", "{}", 400);
        request("POST", "/developers", """
                {"name":"Invalid","email":"invalid@example.test","phoneNumber":"99999","bio":"Test",
                "skillIds":[999999]}
                """, 404);
        request("POST", "/developers", """
                {"name":"Invalid","email":"invalid@example.test","phoneNumber":"99999","bio":"Test",
                "yearsOfExperience":-1}
                """, 400);
        request("POST", "/projects", "{}", 400);
        request("POST", "/projects", """
                {"title":"Invalid","description":"Test","status":"OPEN","ownerId":999999}
                """, 404);
        request("POST", "/projects", "{\"status\":\"INVALID\"}", 400);
        request("POST", "/skills", "{}", 400);
    }

    private JsonNode request(String method, String path, String body, int expected) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? null : json.readTree(response.body());
    }
}
