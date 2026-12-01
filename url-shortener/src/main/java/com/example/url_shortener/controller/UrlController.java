package com.example.url_shortener.controller;


import com.example.url_shortener.dtos.ShortenRequest;
import com.example.url_shortener.dtos.ShortenResponse;
import com.example.url_shortener.service.UrlService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Optional;

@RestController
public class UrlController {
    public record ShortenRequest(@NotBlank String url) {
    }

    public record ShortenResponse(String code, String shortUrl, String originalUrl) {
    }

    private final UrlService urlService;
    private final String baseUrl;

    public UrlController(UrlService service, @Value("${app.base-url}") String baseUrl) {
        this.urlService = service;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @PostMapping("/api/shorten")
    public ResponseEntity<ShortenResponse> shorten(@Valid @RequestBody ShortenRequest req) {
        String code = urlService.shorten(req.url().trim());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ShortenResponse(code, baseUrl + "/" + code, req.url().trim()));
    }

    @GetMapping("/api/{code:[0-9a-zA-Z]{1,12}}")
    public ResponseEntity<Void> getUrl(@PathVariable String code) {
        return urlService.resolve(code)
                .map(url->ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(url))
                        .<Void>build()).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/api/{code}/click-count")
    public ResponseEntity<String> getClickCount(@PathVariable String code) {
        Optional<String> url = urlService.getClickCount(code);
        return ResponseEntity.of(url);
    }
}
