package com.example.tasks.exceptions;

public class TaskAccessDeniedException extends RuntimeException {

    public TaskAccessDeniedException(String msg) {
        super(msg);
    }
}
