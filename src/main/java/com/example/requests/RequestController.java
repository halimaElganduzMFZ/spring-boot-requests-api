package com.example.requests;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
@RestController
public class RequestController {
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
public record SyncApplication(Long apiId) {}

public record ApplicationResponse(long apiId, long odooId, boolean created) {}

public record CreateRequest(String status) {}
}