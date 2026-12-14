package it.stefanomilesi.myplatform.controller;

import it.stefanomilesi.myplatform.entity.UserRecord;
import it.stefanomilesi.myplatform.repository.UserRecordRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserRecordController extends CrudRestController<UserRecord> {

    private final UserRecordRepository repository;

    public UserRecordController(UserRecordRepository repository) {
        super(repository);
        this.repository = repository;
    }

    @PatchMapping("/{id}/active-role")
    public ResponseEntity<UserRecord> updateActiveRole(
            @PathVariable("id") String id,
            @RequestBody Map<String, String> request) {
        return repository.findById(id)
                .map(user -> {
                    user.setActiveRole(request.get("activeRole"));
                    return ResponseEntity.ok(repository.save(user));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
