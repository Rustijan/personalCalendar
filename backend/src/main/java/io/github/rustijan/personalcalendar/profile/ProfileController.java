package io.github.rustijan.personalcalendar.profile;

import io.github.rustijan.personalcalendar.account.AccountPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The profile of the logged-in user. There is no id in the path: the account
 * comes from the session, so nobody can ask for someone else's profile.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    /** 404 until the user has filled in the profile; the frontend then shows the setup form. */
    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal AccountPrincipal principal) {
        return service.get(principal.accountId());
    }

    @PutMapping
    public ProfileResponse save(@AuthenticationPrincipal AccountPrincipal principal,
                                @Valid @RequestBody ProfileRequest request) {
        return service.save(principal.accountId(), request);
    }
}
