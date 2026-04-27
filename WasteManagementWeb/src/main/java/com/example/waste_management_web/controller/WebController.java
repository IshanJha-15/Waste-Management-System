package com.example.waste_management_web.controller;

import com.example.waste_management_web.entity.RecyclingRequest;
import com.example.waste_management_web.entity.User;
import com.example.waste_management_web.service.FastApiService;
import com.example.waste_management_web.service.RecyclingRequestService;
import com.example.waste_management_web.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
public class WebController {

    private final UserService userService;
    private final FastApiService fastApiService;
    private final RecyclingRequestService recyclingRequestService;

    public WebController(UserService userService, FastApiService fastApiService, RecyclingRequestService recyclingRequestService) {
        this.userService = userService;
        this.fastApiService = fastApiService;
        this.recyclingRequestService = recyclingRequestService;
    }

    @PostMapping("/api/login")
    public ResponseEntity<Map<String, Object>> login(@RequestParam String username, @RequestParam String password, HttpSession session) {
        Optional<User> user = userService.authenticate(username, password);
        Map<String, Object> response = new HashMap<>();
        if (user.isPresent()) {
            session.setAttribute("user", user.get());
            response.put("success", true);
            response.put("role", user.get().getRole());
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("message", "Invalid credentials");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @PostMapping("/api/upload")
    public ResponseEntity<Map<String, Object>> uploadWaste(@RequestParam("file") MultipartFile file, @RequestParam("location") String location, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"USER".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            // Forward to FastAPI
            Map<String, Object> predictionResult = fastApiService.classifyWaste(file);
            String prediction = (String) predictionResult.get("prediction");

            Map<String, Object> response = new HashMap<>();
            response.put("prediction", prediction);
            response.put("confidence", predictionResult.get("confidence"));

            if ("Recycle waste".equalsIgnoreCase(prediction)) {
                recyclingRequestService.createRequest(user, location);
                response.put("success", true);
                response.put("message", "Waste is recyclable. Request submitted for pickup.");
            } else {
                response.put("success", false);
                response.put("message", "Warning: This is " + prediction + " and cannot be recycled through this service.");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Error communicating with classification model.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/api/admin/requests")
    public ResponseEntity<List<RecyclingRequest>> getAllRequests(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(recyclingRequestService.getAllRequests());
    }

    @PostMapping("/api/register")
    public ResponseEntity<Map<String, Object>> register(@RequestParam String username, @RequestParam String password) {
        boolean success = userService.registerUser(username, password);
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        if (success) {
            response.put("message", "Registration successful! You can now log in.");
            return ResponseEntity.ok(response);
        } else {
            response.put("message", "Username already exists.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }

    @GetMapping("/api/user/requests")
    public ResponseEntity<List<RecyclingRequest>> getUserRequests(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"USER".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(recyclingRequestService.getRequestsByUserId(user.getId()));
    }

    @PostMapping("/api/user/requests/{id}/feedback")
    public ResponseEntity<Map<String, Object>> addFeedback(@PathVariable Long id, @RequestParam String feedback, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"USER".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean success = recyclingRequestService.addFeedback(id, feedback);
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/api/admin/requests/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable Long id, @RequestParam String status, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean success = recyclingRequestService.updateStatus(id, status);
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/admin/requests/{id}")
    public ResponseEntity<Map<String, Object>> deleteRequest(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean success = recyclingRequestService.deleteRequest(id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/logout")
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok().build();
    }
}
