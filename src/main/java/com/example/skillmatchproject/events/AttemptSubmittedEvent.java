package com.example.skillmatchproject.events;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class AttemptSubmittedEvent extends ApplicationEvent {

    private final Long attemptId;

    public AttemptSubmittedEvent(Long attemptId) {
        super(attemptId);
        this.attemptId = attemptId;
    }
}
