package com.example.democlient.controller;

import java.util.Map;

import com.example.democlient.service.DiscoveryConsumerService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConsumerController {

    private final DiscoveryConsumerService discoveryConsumerService;

    public ConsumerController(DiscoveryConsumerService discoveryConsumerService) {
        this.discoveryConsumerService = discoveryConsumerService;
    }

    @GetMapping("/api/discover/{serviceName}")
    public Map<String, Object> discover(@PathVariable("serviceName") String serviceName) {
        try {
            return discoveryConsumerService.discover(serviceName);
        } catch (Exception e) {
            Map<String, Object> err = new java.util.LinkedHashMap<>();
            err.put("error", e.getClass().getName());
            err.put("message", e.getMessage());
            Throwable cause = e.getCause();
            if (cause != null) {
                err.put("cause", cause.getClass().getName() + ": " + cause.getMessage());
            }
            return err;
        }
    }

    @GetMapping("/api/consume")
    public Object consume() {
        return discoveryConsumerService.consumeDemoService();
    }
}

