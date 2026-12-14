package com.example.demo.controller;

import com.example.demo.entity.Feedback;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.FeedbackService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * Phản ánh của cư dân. Cư dân: /api/user/feedback (chỉ của mình).
 * Ban quản lý: /api/admin/feedback (HomeSecurity: /api/admin/** chỉ Ban quản lý).
 */
@RestController
@BlueMoonApi
public class FeedbackController {

    private final FeedbackService service;

    public FeedbackController(FeedbackService service) {
        this.service = service;
    }

    private static String name(Principal principal) {
        return principal == null ? null : principal.getName();
    }

    @GetMapping("/api/user/feedback")
    public List<Feedback> mine(Principal principal) {
        return service.mine(name(principal));
    }

    @PostMapping("/api/user/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public Feedback submit(@RequestBody Map<String, String> body, Principal principal) {
        return service.submit(name(principal), body);
    }

    @GetMapping("/api/admin/feedback")
    public Map<String, Object> list(@RequestParam(required = false) String status) {
        return Map.of("items", service.list(status), "counts", service.counts());
    }

    @PostMapping("/api/admin/feedback/{id}/respond")
    public Feedback respond(@PathVariable Long id, @RequestBody Map<String, String> body, Principal principal) {
        return service.respond(id, body, name(principal));
    }
}
