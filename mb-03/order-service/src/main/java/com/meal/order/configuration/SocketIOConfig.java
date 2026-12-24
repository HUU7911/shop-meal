package com.meal.order.configuration;

import org.springframework.beans.factory.annotation.Value;
import com.corundumstudio.socketio.SocketIOServer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SocketIOConfig {
    @Bean
    public SocketIOServer socketIOServer(
            @Value("${app.socket.port:8099}") int port,
            @Value("${app.socket.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        com.corundumstudio.socketio.Configuration configuration = new com.corundumstudio.socketio.Configuration();
        configuration.setPort(port);
        configuration.setContext("/socket.io");
        configuration.setOrigin(allowedOrigin);

        return new SocketIOServer(configuration);
    }
}
