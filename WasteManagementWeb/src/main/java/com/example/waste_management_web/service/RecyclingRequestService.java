package com.example.waste_management_web.service;

import com.example.waste_management_web.entity.RecyclingRequest;
import com.example.waste_management_web.entity.User;
import com.example.waste_management_web.repository.RecyclingRequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RecyclingRequestService {

    private final RecyclingRequestRepository requestRepository;

    public RecyclingRequestService(RecyclingRequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    public RecyclingRequest createRequest(User user, String location) {
        RecyclingRequest request = new RecyclingRequest(user, location, "PENDING_PICKUP");
        return requestRepository.save(request);
    }

    public List<RecyclingRequest> getAllRequests() {
        return requestRepository.findAll();
    }

    public List<RecyclingRequest> getRequestsByUserId(Long userId) {
        return requestRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public boolean updateStatus(Long id, String status) {
        return requestRepository.findById(id).map(req -> {
            req.setStatus(status);
            requestRepository.save(req);
            return true;
        }).orElse(false);
    }

    public boolean deleteRequest(Long id) {
        if (requestRepository.existsById(id)) {
            requestRepository.deleteById(id);
            return true;
        }
        return false;
    }

    public boolean addFeedback(Long id, String feedback) {
        return requestRepository.findById(id).map(req -> {
            req.setFeedback(feedback);
            requestRepository.save(req);
            return true;
        }).orElse(false);
    }
}
