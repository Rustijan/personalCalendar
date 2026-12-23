package io.github.rustijan.personalcalendar.news;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService service;

    public NewsController(NewsService service) {
        this.service = service;
    }

    /** Always 200 when the database works: failed sources are part of the answer. */
    @GetMapping
    public NewsResponse latest() {
        return service.latest();
    }
}
