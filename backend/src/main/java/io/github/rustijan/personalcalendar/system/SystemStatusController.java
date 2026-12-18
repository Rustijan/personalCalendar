package io.github.rustijan.personalcalendar.system;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Open to everyone, also before login. If PostgreSQL is down, the shared
 * GlobalExceptionHandler answers 503 with a Russian message.
 */
@RestController
@RequestMapping("/api/system")
public class SystemStatusController {

    private final SystemStatusService service;

    public SystemStatusController(SystemStatusService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public SystemStatus status() {
        return service.currentStatus();
    }
}
