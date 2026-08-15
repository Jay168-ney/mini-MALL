package com.minimall.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatService chatService;
    private final ObjectMapper objectMapper;

    // userId → session
    private static final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.put(userId, session);
            log.info("Chat WS connected: userId={}", userId);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long userId = (Long) session.getAttributes().get("userId");
        String username = (String) session.getAttributes().get("username");
        if (userId == null) return;

        String userMessage = message.getPayload();
        log.debug("Chat message from userId={}: {}", userId, userMessage);

        // Stream AI response back (chat() blocks until the stream is complete)
        chatService.chat(userId, username, userMessage, (chunk) -> {
            try {
                if (session.isOpen()) {
                    synchronized (session) {
                        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(
                                Map.of("type", "chunk", "content", chunk))));
                    }
                }
            } catch (Exception e) {
                log.error("Failed to send WS message", e);
            }
        });

        // End-of-stream signal so the client can close the typing indicator / finalize the answer
        try {
            if (session.isOpen()) {
                synchronized (session) {
                    session.sendMessage(new TextMessage(
                            objectMapper.writeValueAsString(Map.of("type", "done"))));
                }
            }
        } catch (Exception e) {
            log.error("Failed to send done frame", e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.values().removeIf(s -> s.getId().equals(session.getId()));
        log.info("Chat WS disconnected: {}", session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("Chat WS error: {}", exception.getMessage());
        sessions.values().removeIf(s -> s.getId().equals(session.getId()));
    }
}
