package com.foundit.client;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

@Slf4j
public class NotificationClient {

    private static final String API_URL = "http://localhost:8080";
    private static final String WS_URL = "ws://localhost:8081/ws";

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            log.error("Использование: NotificationClient <email> <password>");
            return;
        }
        String email = args[0];
        String password = args[1];

        long backoffMs = 1000;
        while (true) {
            try {
                String token = login(email, password);
                log.info("Вход выполнен: {}", email);

                CompletableFuture<Void> closed = new CompletableFuture<>();
                HTTP.newWebSocketBuilder()
                        .buildAsync(URI.create(WS_URL + "?token=" + token), new Listener(closed))
                        .join();
                log.info("Подключено к {}. Ожидание уведомлений...", WS_URL);
                backoffMs = 1000;

                closed.join();
                log.info("Соединение закрыто");
            } catch (Exception e) {
                log.error("Ошибка: {}", rootMessage(e));
            }
            log.info("Повторное подключение через {} c", backoffMs / 1000);
            Thread.sleep(backoffMs);
            backoffMs = Math.min(backoffMs * 2, 15000);
        }
    }

    private static String login(String email, String password) throws Exception {
        String body = MAPPER.writeValueAsString(new LoginBody(email, password));
        HttpRequest request = HttpRequest.newBuilder(URI.create(API_URL + "/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Логин не удался, HTTP " + response.statusCode()
                    + ": " + response.body());
        }
        return MAPPER.readTree(response.body()).path("accessToken").asString();
    }

    private record LoginBody(String email, String password) {}

    private static class Listener implements WebSocket.Listener {
        private final CompletableFuture<Void> closed;
        private final StringBuilder buffer = new StringBuilder();

        Listener(CompletableFuture<Void> closed) {
            this.closed = closed;
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                print(buffer.toString());
                buffer.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            closed.complete(null);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            log.error("Ошибка WebSocket: {}", rootMessage(error));
            closed.complete(null);
        }
    }

    private static void print(String json) {
        try {
            JsonNode n = MAPPER.readTree(json);
            log.info("Новое уведомление: тип={}, матч={}, сообщение={}",
                    n.path("type").asString(),
                    n.path("matchId").asString(),
                    n.path("message").asString());
        } catch (Exception e) {
            log.warn("Не удалось разобрать сообщение: {}", json, e);
        }
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getMessage();
    }
}