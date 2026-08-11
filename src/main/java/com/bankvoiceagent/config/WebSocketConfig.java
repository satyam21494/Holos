package com.bankvoiceagent.config;

import com.bankvoiceagent.websocket.BankMediaStreamHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final BankMediaStreamHandler bankMediaStreamHandler;

    public WebSocketConfig(BankMediaStreamHandler bankMediaStreamHandler) {
        this.bankMediaStreamHandler = bankMediaStreamHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(bankMediaStreamHandler, "/media-stream")
                .setAllowedOrigins("*");
    }
}
