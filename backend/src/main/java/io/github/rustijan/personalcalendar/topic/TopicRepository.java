package io.github.rustijan.personalcalendar.topic;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data writes the SQL for these methods from their names. */
public interface TopicRepository extends JpaRepository<Topic, String> {

    List<Topic> findAllByOrderByPositionAsc();
}
