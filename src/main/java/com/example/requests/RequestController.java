package com.example.requests;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.requests.RequestController.ApplicationResponse;
import com.example.requests.RequestController.CreateRequest;
import com.example.requests.RequestController.SyncApplication;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.web.bind.annotation.PutMapping;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.DeleteMapping;
@RestController
public class RequestController {
    @Value("${APP_WRITE_KEY:}")
private String writeKey;
    private final Map<Long, RequestResponse> requests = 
    new ConcurrentHashMap<>(Map.of(1L, new RequestResponse(1, "approved")));
private final AtomicLong nextId = new AtomicLong(1);
// private final Map<Long, Long> odooIdsByApiId = new ConcurrentHashMap<>();
// private final AtomicLong nextOdooId = new AtomicLong(0);
private final ApplicationService applicationService;

public RequestController(ApplicationService applicationService) {
    this.applicationService = applicationService;
}
    @GetMapping("/requests")
    public RequestResponse getRequest() {
       return new RequestResponse(1, "approved");
    }
   
   @GetMapping("/requests/{id}")
public ResponseEntity<RequestResponse> getRequestById(@PathVariable("id") long id) {
  RequestResponse request = requests.get(id);
return ResponseEntity.ofNullable(request);
}
     public record RequestResponse(long id, String status) {}
     @PostMapping("/requests")
public ResponseEntity<RequestResponse> createRequest(@RequestBody CreateRequest body) {
                           if (!"pending".equals(body.status()) && !"approved".equals(body.status())) {
    return ResponseEntity.badRequest().build();
}
                            long id = nextId.incrementAndGet();
RequestResponse created = new RequestResponse(id, body.status());
requests.put(id, created);

return ResponseEntity.created(URI.create("/requests/" + id)).body(created);
}
//@PostMapping("/applications")
// public synchronized ResponseEntity<ApplicationResponse> syncApplication(
//         @RequestBody SyncApplication body) {

//     Long apiId = body.apiId();
//     if (apiId == null || apiId <= 0) {
//         return ResponseEntity.badRequest().build();
//     }

//     Long existingOdooId = odooIdsByApiId.get(apiId);
//     if (existingOdooId != null) {
//         return ResponseEntity.ok(
//                 new ApplicationResponse(apiId, existingOdooId, false));
//     }

//     long odooId = nextOdooId.incrementAndGet();
//     odooIdsByApiId.put(apiId, odooId);

//     return ResponseEntity.status(HttpStatus.CREATED)
//             .body(new ApplicationResponse(apiId, odooId, true));
// }

@PostMapping("/applications")
public ResponseEntity<ApplicationResponse> syncApplication(
        @RequestBody SyncApplication body) {

    Long apiId = body.apiId();
    if (apiId == null || apiId <= 0) {
        return ResponseEntity.badRequest().build();
    }

    ApplicationService.SyncResult result = applicationService.sync(apiId);

    ApplicationResponse response = new ApplicationResponse(
            result.apiId(), result.odooId(), result.created());

    if (result.created()) {
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    return ResponseEntity.ok(response);
}
@GetMapping("/applications/{apiId}")
public ResponseEntity<ApplicationResponse> getApplication(
        @PathVariable("apiId") long apiId) {

    if (apiId <= 0) {
        return ResponseEntity.badRequest().build();
    }

    Long odooId = applicationService.findOdooId(apiId);
    if (odooId == null) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok(
            new ApplicationResponse(apiId, odooId, false));
}
@PutMapping("/applications/{apiId}")
public ResponseEntity<ApplicationResponse> updateApplication(
        @PathVariable("apiId") long apiId,
        @RequestBody UpdateApplication body ,
         @RequestHeader(value = "X-Write-Key", required = false) String suppliedKey) {
if (!hasValidWriteKey(suppliedKey)) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
}
    Long odooId = body.odooId();
    if (apiId <= 0 || odooId == null || odooId <= 0) {
        return ResponseEntity.badRequest().build();
    }

    Long updatedOdooId = applicationService.updateOdooId(apiId, odooId);
    if (updatedOdooId == null) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok(
            new ApplicationResponse(apiId, updatedOdooId, false));
}
private boolean hasValidWriteKey(String suppliedKey) {
    return !writeKey.isBlank()
            && suppliedKey != null
            && MessageDigest.isEqual(
                    writeKey.getBytes(StandardCharsets.UTF_8),
                    suppliedKey.getBytes(StandardCharsets.UTF_8));
}
@DeleteMapping("/applications/{apiId}")
public ResponseEntity<Void> deleteApplication(
        @PathVariable("apiId") long apiId,
        @RequestHeader(value = "X-Write-Key", required = false) String suppliedKey) {

    if (!hasValidWriteKey(suppliedKey)) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    if (apiId <= 0) {
        return ResponseEntity.badRequest().build();
    }

    int deletedRows = applicationService.deleteByApiId(apiId);
    if (deletedRows == 0) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.noContent().build();
}
public record UpdateApplication(Long odooId) {}
public record SyncApplication(Long apiId) {}

public record ApplicationResponse(long apiId, long odooId, boolean created) {}

public record CreateRequest(String status) {}
}