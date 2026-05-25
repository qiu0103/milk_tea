package com.milktea.service.idempotency;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class IdempotencyRedisEntry {

    private IdempotencyEntryState state;
    private String body;

    public IdempotencyRedisEntry() {
    }

    public IdempotencyRedisEntry(IdempotencyEntryState state, String body) {
        this.state = state;
        this.body = body;
    }

    public static IdempotencyRedisEntry processing() {
        return new IdempotencyRedisEntry(IdempotencyEntryState.PROCESSING, null);
    }

    public static IdempotencyRedisEntry completed(String bodyJson) {
        return new IdempotencyRedisEntry(IdempotencyEntryState.COMPLETED, bodyJson);
    }

    public IdempotencyEntryState getState() {
        return state;
    }

    public void setState(IdempotencyEntryState state) {
        this.state = state;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}
