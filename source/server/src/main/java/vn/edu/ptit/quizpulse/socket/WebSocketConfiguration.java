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
    // kiem tra frame STOMP
    private final SocketAuthInterceptor auth;
    // xu ly buoc http mo web socket
    private final SocketIdentityHandshake handshake;
    private final ThreadPoolTaskScheduler heartbeatScheduler;

    public WebSocketConfiguration(@Lazy SocketAuthInterceptor auth, SocketIdentityHandshake handshake, @Qualifier("gameScheduler") ThreadPoolTaskScheduler gameScheduler) {
        this.handshake = handshake;
        this.auth = auth;
        this.heartbeatScheduler = gameScheduler;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // chuyen messsage toi ket noi dang ky
        config.enableSimpleBroker("/topic", "/queue")
                .setTaskScheduler(heartbeatScheduler)
                // set heart beat 10s moi chieu
                .setHeartbeatValue(new long[] {10_000L, 10_000L});
        // send toi dich bat dau bang app
        config.setApplicationDestinationPrefixes("/app");
        // chon dich theo user
        config.setUserDestinationPrefix("/user");
        config.setPreservePublishOrder(true);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // mo diem ket noi websocket cho client(handshake)
        registry.addEndpoint("/ws").addInterceptors(handshake);
    }

    // cau hinh phan kiem tra frame(interceptor)
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(auth);
    }
}
