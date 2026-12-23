package io.github.rustijan.personalcalendar.news;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsSourceStatusRepository extends JpaRepository<NewsSourceStatus, String> {
}
