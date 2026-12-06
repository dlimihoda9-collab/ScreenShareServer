
package com.screenshare.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
@RestController
public class Server {

    public static void main(String[] args) {
        SpringApplication.run(Server.class, args);
    }

    @GetMapping("/")
    public String home() {
        return "ScreenShareServer is running!";
    }

    @Configuration
    @EnableWebSocket
    static class WebSocketConfig implements WebSocketConfigurer {

        @Override
        public void registerWebSocketHandlers(
                WebSocketHandlerRegistry registry) {

            registry.addHandler(new RelayHandler(), "/ws")
                    .setAllowedOriginPatterns("*");
        }
    }

    static class RelayHandler extends AbstractWebSocketHandler {

        private static final Set<WebSocketSession> clients =
                ConcurrentHashMap.newKeySet();

        @Override
        public void afterConnectionEstablished(
                WebSocketSession session) {

            clients.add(session);

            System.out.println("Client connected: " + session.getId());
        }

        @Override
        protected void handleBinaryMessage(
                WebSocketSession sender,
                BinaryMessage message) throws IOException {

            for (WebSocketSession client : clients) {

                if (client.isOpen()
                        && !client.getId().equals(sender.getId())) {

                    synchronized (client) {
                        if (client.isOpen()) {
                            client.sendMessage(
                                new BinaryMessage(
                                    message.getPayload().asReadOnlyBuffer()
                                )
                            );
                        }
                    }
                }
            }
        }

        @Override
        public void afterConnectionClosed(
                WebSocketSession session,
                org.springframework.web.socket.CloseStatus status) {

            clients.remove(session);

            System.out.println("Client disconnected: "
                    + session.getId());
        }
    }
}
