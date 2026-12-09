package com.csit321g4.triplek.eduNest.event;

/** Published when an owner creates or updates a dorm listing. */
public record DormSavedEvent(Integer dormId, boolean created) {
}
