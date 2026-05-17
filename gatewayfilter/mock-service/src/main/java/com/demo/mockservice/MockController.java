package com.demo.mockservice;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MockController {

    /**
     * Simple hello endpoint — used by rewrite-route and add-header-route.
     */
    @GetMapping("/hello")
    public Map<String, String> hello(HttpServletRequest request) {
        Map<String, String> response = new LinkedHashMap<>();
        response.put("message", "Hello from mock-service!");
        response.put("path", request.getRequestURI());

        // Echo back all incoming request headers so we can verify manipulations
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            response.put("req-header-" + name, request.getHeader(name));
        }

        // Echo back query params
        request.getParameterMap().forEach((key, values) ->
                response.put("req-param-" + key, String.join(",", values)));

        return response;
    }

    /**
     * Dedicated endpoint to show request header injection.
     */
    @GetMapping("/headers")
    public Map<String, String> headers(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        Collections.list(request.getHeaderNames())
                .forEach(name -> headers.put(name, request.getHeader(name)));
        return headers;
    }

    /**
     * Echo endpoint — reflects body + headers, used for POST demos.
     */
    @PostMapping("/echo")
    public ResponseEntity<Map<String, Object>> echo(
            @RequestBody(required = false) String body,
            HttpServletRequest request) {

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("body", body);

        Map<String, String> headers = new LinkedHashMap<>();
        Collections.list(request.getHeaderNames())
                .forEach(name -> headers.put(name, request.getHeader(name)));
        result.put("receivedHeaders", headers);

        return ResponseEntity.ok(result);
    }
}

