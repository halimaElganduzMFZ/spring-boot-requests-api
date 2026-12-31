package com.example.requests;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ApplicationService {
    private final Map<Long, Long> odooIdsByApiId = new HashMap<>();
    private long nextOdooId = 0;
    private final ApplicationRepository repository;

    public ApplicationService(ApplicationRepository repository) {
    this.repository = repository;
}
    public SyncResult sync(long apiId) {
    Long newOdooId = repository.insertIfAbsent(apiId);

    if (newOdooId != null) {
        return new SyncResult(apiId, newOdooId, true);
    }

    Long existingOdooId = repository.findOdooId(apiId);
    return new SyncResult(apiId, existingOdooId, false);
}
   public Long findOdooId(long apiId) {
    return repository.findOdooId(apiId);
}
public Long updateOdooId(long apiId, long odooId) {
    return repository.updateOdooId(apiId, odooId);
}
public int deleteByApiId(long apiId) {
    return repository.deleteByApiId(apiId);
}
    public record SyncResult(long apiId, long odooId, boolean created) {}
}