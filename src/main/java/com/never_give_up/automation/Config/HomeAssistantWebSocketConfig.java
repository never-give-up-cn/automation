package com.never_give_up.automation.Config;

import com.never_give_up.automation.Service.HomeAssistantService;
import com.never_give_up.automation.WebSocket.HomeAssistantWebSocketClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class HomeAssistantWebSocketConfig {

    /** HomeAssistant 的 WebSocket 地址（application.yml → homeassistant.ws-url） */
    @Value("${homeassistant.ws-url:ws://homeassistant.local:8123/api/websocket}")
    private String hassWsUrl;

    /** Origin 头（application.yml → homeassistant.origin） */
    @Value("${homeassistant.origin:http://homeassistant.local:8123/}")
    private String hassOrigin;

    @Bean(destroyMethod = "close")
    public HomeAssistantWebSocketClient homeAssistantWebSocketClient() throws URISyntaxException {
        // 创建头信息
        Map<String, String> headers = new HashMap<>();
        headers.put("Origin", hassOrigin);

        // 创建客户端实例
        HomeAssistantWebSocketClient client = new HomeAssistantWebSocketClient(
                new URI(hassWsUrl),
                headers
        );

        return client;
    }

    @Bean
    public HomeAssistantService homeAssistantService(HomeAssistantWebSocketClient client) {
        HomeAssistantService service = new HomeAssistantService(client);
        // 建立双向关联
        client.setService(service);
        return service;
    }
}
