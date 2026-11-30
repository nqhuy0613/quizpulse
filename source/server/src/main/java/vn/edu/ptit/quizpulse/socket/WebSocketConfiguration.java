package vn.edu.ptit.quizpulse.socket;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfiguration implements WebSocketMessageBrokerConfigurer {
    private final SocketAuthInterceptor auth;
    private final SocketIdentityHandshake handshake;
    private final ThreadPoolTaskScheduler heartbeatScheduler;

    public WebSocketConfiguration(@Lazy SocketAuthInterceptor auth, SocketIdentityHandshake handshake, @Qualifier("gameScheduler") ThreadPoolTaskScheduler gameScheduler) {
        this.handshake = handshake;
        this.auth = auth;
        this.heartbeatScheduler = gameScheduler;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue")
                .setTaskScheduler(heartbeatScheduler)
                .setHeartbeatValue(new long[] {10_000L, 10_000L});
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
        config.setPreservePublishOrder(true);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Same-origin clients use native WebSocket; no SockJS dependency required.
        registry.addEndpoint("/ws").addInterceptors(handshake);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(auth);
    }
}
