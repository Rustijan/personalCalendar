package io.github.rustijan.personalcalendar.personalization;

import io.github.rustijan.personalcalendar.account.AccountPrincipal;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.Overview;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** What the program has learned about the user, and a way to make it forget. */
@RestController
@RequestMapping("/api/personalization")
public class PersonalizationController {

    private final PersonalizationService service;

    public PersonalizationController(PersonalizationService service) {
        this.service = service;
    }

    @GetMapping
    public Overview overview(@AuthenticationPrincipal AccountPrincipal principal) {
        return service.overview(principal.accountId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@AuthenticationPrincipal AccountPrincipal principal) {
        service.reset(principal.accountId());
    }
}
