package com.minimall.chat;

import com.minimall.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        // Extract token from query param: ws://host/ws/chat?token=xxx
        String query = request.getURI().getQuery();
        if (!StringUtils.hasText(query)) return false;

        String token = null;
        for (String param : query.split("&")) {
            if (param.startsWith("token=")) {
                token = param.substring(6);
                break;
            }
        }

        if (!StringUtils.hasText(token) || !jwtTokenProvider.validateToken(token)) {
            return false;
        }

        try {
            Claims claims = jwtTokenProvider.parseToken(token);
            // Reject refresh tokens — only access tokens may establish a session.
            if ("refresh".equals(claims.get("type", String.class))) {
                log.warn("WebSocket auth rejected: refresh token used");
                return false;
            }
            attributes.put("userId", Long.parseLong(claims.getSubject()));
            attributes.put("username", claims.get("username", String.class));
            return true;
        } catch (Exception e) {
            log.warn("WebSocket auth failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
