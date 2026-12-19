package io.github.rustijan.personalcalendar.habit;

import java.time.LocalDate;
import java.util.List;

import io.github.rustijan.personalcalendar.account.AccountPrincipal;
import io.github.rustijan.personalcalendar.habit.HabitDtos.CreateHabitRequest;
import io.github.rustijan.personalcalendar.habit.HabitDtos.HabitOnDay;
import io.github.rustijan.personalcalendar.habit.HabitDtos.HistoryResponse;
import io.github.rustijan.personalcalendar.habit.HabitDtos.RenameHabitRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/habits")
public class HabitController {

    private final HabitService service;

    public HabitController(HabitService service) {
        this.service = service;
    }

    @GetMapping
    public List<HabitOnDay> listForDay(@AuthenticationPrincipal AccountPrincipal principal,
                                       @RequestParam LocalDate date) {
        return service.listForDay(principal.accountId(), date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitOnDay create(@AuthenticationPrincipal AccountPrincipal principal,
                             @Valid @RequestBody CreateHabitRequest request) {
        return service.create(principal.accountId(), request);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rename(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id,
                       @Valid @RequestBody RenameHabitRequest request) {
        service.rename(principal.accountId(), id, request.title());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id) {
        service.archive(principal.accountId(), id);
    }

    /** PUT, not POST: sending the same mark twice gives the same result. */
    @PutMapping("/{id}/completions/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void mark(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id,
                     @PathVariable LocalDate date) {
        service.mark(principal.accountId(), id, date);
    }

    @DeleteMapping("/{id}/completions/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unmark(@AuthenticationPrincipal AccountPrincipal principal, @PathVariable long id,
                       @PathVariable LocalDate date) {
        service.unmark(principal.accountId(), id, date);
    }

    @GetMapping("/history")
    public HistoryResponse history(@AuthenticationPrincipal AccountPrincipal principal,
                                   @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return service.history(principal.accountId(), from, to);
    }
}
