package com.example.democlient.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class DiscoveryConsumerService {

    private final DiscoveryClient discoveryClient;
    private final RestTemplate restTemplate;

    public DiscoveryConsumerService(DiscoveryClient discoveryClient, RestTemplate restTemplate) {
        this.discoveryClient = discoveryClient;
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> discover(String serviceName) {
        List<Map<String, Object>> instances = discoveryClient.getInstances(serviceName).stream()
            .map(this::toMap)
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("service", serviceName);
        response.put("instanceCount", instances.size());
        response.put("instances", instances);
        return response;
    }

    public Object consumeDemoService() {
        return restTemplate.getForObject("http://demo-service/api/message", Object.class);
    }

    private Map<String, Object> toMap(ServiceInstance instance) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("instanceId", instance.getInstanceId());
        item.put("serviceId", instance.getServiceId());
        item.put("host", instance.getHost());
        item.put("port", instance.getPort());
        item.put("uri", instance.getUri() != null ? instance.getUri().toString() : null);
        item.put("secure", instance.isSecure());
        return item;
    }
}

