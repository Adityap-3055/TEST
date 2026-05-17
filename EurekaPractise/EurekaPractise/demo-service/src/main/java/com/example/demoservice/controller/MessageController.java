package com.example.demoservice.controller;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MessageController {

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${server.port}")
    private String port;

    @Value("${eureka.instance.instance-id:${spring.application.name}:${server.port}}")
    private String instanceId;

    @GetMapping("/api/message")
    public Map<String, String> message() {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("service", serviceName);
        payload.put("instanceId", instanceId);
        payload.put("host", resolveHostName());
        payload.put("port", port);
        payload.put("timestamp", Instant.now().toString());
        payload.put("message", "Hello from demo-service");
        return payload;
    }

    private String resolveHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown-host";
        }
    }
}

