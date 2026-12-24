package io.github.rustijan.personalcalendar.news;

import io.github.rustijan.personalcalendar.account.AccountPrincipal;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.FeedbackRequest;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.FeedbackResult;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService service;

    public NewsController(NewsService service) {
        this.service = service;
    }

    /** Failed sources are part of a 200 answer, next to the news that is available. */
    @GetMapping
    public NewsResponse list(@AuthenticationPrincipal AccountPrincipal principal) {
        return service.forUser(principal.accountId());
    }

    /** PUT, not POST: sending the same mark twice gives the same result. */
    @PutMapping("/{id}/feedback")
    public FeedbackResult mark(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id,
                               @Valid @RequestBody FeedbackRequest request) {
        return service.mark(principal.accountId(), id, request.value());
    }

    @DeleteMapping("/{id}/feedback")
    public FeedbackResult unmark(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id) {
        return service.unmark(principal.accountId(), id);
    }
}
