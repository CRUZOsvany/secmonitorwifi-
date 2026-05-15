package mx.itc.secmonitor.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

/**
 * Configura WebSocket con STOMP para enviar eventos en tiempo real
 * desde el servidor al navegador sin que el cliente tenga que hacer
 * polling (más eficiente que setInterval + fetch).
 *
 * Flujo:
 *   1. EventPollerService detecta nuevo evento en events.json
 *   2. Llama a websocket.convertAndSend("/topic/events", evento)
 *   3. El navegador recibe el mensaje y actualiza la tabla sin recargar
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Endpoint de conexión WebSocket
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:*")
                .withSockJS(); // fallback para navegadores sin WebSocket nativo
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic/** → mensajes del servidor al cliente (broadcast)
        registry.enableSimpleBroker("/topic");
        // /app/**   → mensajes del cliente al servidor (si se necesitaran)
        registry.setApplicationDestinationPrefixes("/app");
    }
}
