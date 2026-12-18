package io.github.rustijan.personalcalendar.topic;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    public record TopicResponse(String code, String name) {
    }

    private final TopicRepository topics;

    public TopicController(TopicRepository topics) {
        this.topics = topics;
    }

    /** All topics in display order, for the interests checkboxes. */
    @GetMapping
    @Transactional(readOnly = true)
    public List<TopicResponse> list() {
        return topics.findAllByOrderByPositionAsc().stream()
                .map(topic -> new TopicResponse(topic.getCode(), topic.getName()))
                .toList();
    }
}
