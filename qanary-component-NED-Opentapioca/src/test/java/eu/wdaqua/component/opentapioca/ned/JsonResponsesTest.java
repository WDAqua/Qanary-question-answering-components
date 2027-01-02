package eu.wdaqua.component.opentapioca.ned;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;

/**
 * The JSON written by the component's web layer: the Gson tree of {@code /fetch} is written with
 * Gson, the actuator's health response keeps its format for the Qanary pipeline (Spring Boot
 * Admin).
 */
@SpringBootTest(classes = Application.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class JsonResponsesTest {

	private static final String OPENTAPIOCA_ANSWER = "{\"annotations\":[{\"start\":21,\"end\":27,"
			+ "\"tags\":[{\"rank\":0.93,\"id\":\"Q64\",\"label\":\"Berlin\"}]}]}";

	/** stands in for the OpenTapioca API */
	private static HttpServer openTapioca;

	@Autowired
	private RestTestClient restTestClient;

	@BeforeAll
	static void startOpenTapioca() throws IOException {
		openTapioca = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		openTapioca.createContext("/api", exchange -> {
			byte[] body = OPENTAPIOCA_ANSWER.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(body);
			}
		});
		openTapioca.start();
	}

	@AfterAll
	static void stopOpenTapioca() {
		openTapioca.stop(0);
	}

	@Test
	void fetchReturnsTheAnnotationsOfOpenTapiocaAsJson() {
		String endpoint = "http://127.0.0.1:" + openTapioca.getAddress().getPort() + "/api";
		String body = restTestClient.post()
				.uri("/fetch?myQuestion={question}&endpoint={endpoint}", "What is the capital Berlin?", endpoint)
				.exchange()
				.expectStatus().isOk()
				.expectBody(String.class).returnResult().getResponseBody();

		JsonArray annotations = JsonParser.parseString(body).getAsJsonArray();
		assertEquals(1, annotations.size());
		JsonObject tag = annotations.get(0).getAsJsonObject().getAsJsonArray("tags").get(0).getAsJsonObject();
		assertEquals("Q64", tag.get("id").getAsString());
	}

	@Test
	void actuatorHealthKeepsItsJsonFormat() {
		String body = restTestClient.get().uri("/actuator/health")
				// the media types Spring Boot Admin asks for
				.header(HttpHeaders.ACCEPT,
						"application/vnd.spring-boot.actuator.v3+json,application/vnd.spring-boot.actuator.v2+json,application/json")
				.exchange()
				.expectBody(String.class).returnResult().getResponseBody();

		JsonElement status = JsonParser.parseString(body).getAsJsonObject().get("status");
		assertTrue(status.isJsonPrimitive(), () -> "status must be a plain string, got: " + body);
	}
}
