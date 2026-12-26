package com.example.tasks.repository;

import com.example.tasks.entity.TaskEventOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

import static com.example.tasks.util.Constants.Queries.FIND_NEXT_EVENTS_FOR_UPDATE;
import static com.example.tasks.util.Constants.Queries.RELEASE_EXPIRED_EVENTS;

public interface TaskEventOutboxRepository extends JpaRepository<TaskEventOutbox, Long> {

    @Modifying
    @Query(value = RELEASE_EXPIRED_EVENTS, nativeQuery = true)
    void releaseExpiredEvents(@Param("lockedBefore") Instant lockedBefore);

    @Query(value = FIND_NEXT_EVENTS_FOR_UPDATE, nativeQuery = true)
    List<TaskEventOutbox> findNextEventsForUpdate(@Param("batchSize") int batchSize);
}