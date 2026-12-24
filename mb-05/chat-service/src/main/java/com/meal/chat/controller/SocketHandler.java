package com.meal.chat.controller;

import com.meal.contract.dto.IntrospectRequest;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.corundumstudio.socketio.annotation.OnConnect;
import com.corundumstudio.socketio.annotation.OnDisconnect;
import com.meal.chat.service.IdentityService;
import com.nimbusds.jwt.SignedJWT;
import java.util.Arrays;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SocketHandler {
    SocketIOServer server;
    IdentityService identityService;

    @OnConnect
    public void clientConnected(SocketIOClient client) {
        String token = client.getHandshakeData().getSingleUrlParam("token");

        if (token == null || token.isBlank()) {
            log.warn("Socket connection rejected: missing token");
            client.disconnect();
            return;
        }

        try {
            var response = identityService.introspect(
                    IntrospectRequest.builder().token(token).build());

            if (response == null || !response.isValid()) {
                log.warn("Socket connection rejected: invalid token");
                client.disconnect();
                return;
            }

            var claims = SignedJWT.parse(token).getJWTClaimsSet();
            String userId = claims.getSubject();
            client.set("userId", userId);

            client.joinRoom("user:" + userId);

            // Nhân viên vào room "staff" để nhận thông báo hàng đợi
            String scope = claims.getStringClaim("scope");
            if (scope != null && Arrays.stream(scope.split("[,\\s]+"))
                    .anyMatch(s -> s.equals("ROLE_STAFF") || s.equals("ROLE_ADMIN"))) {
                client.joinRoom("staff");
            }

            log.info("Client connected: {} (user {})", client.getSessionId(), userId);
        } catch (Exception e) {
            log.error("Socket authentication failed", e);
            client.disconnect();
        }
    }

    @OnDisconnect
    public void clientDisconnected(SocketIOClient client) {
        log.info("Client disConnected: {}", client.getSessionId());
    }

    @PostConstruct
    public void startServer() {
        server.addListeners(this);
        server.start();
        log.info("Socket.IO server started on port {}", server.getConfiguration().getPort());
    }

    @PreDestroy
    public void stopServer() {
        server.stop();
        log.info("Socket server stoped");
    }
}