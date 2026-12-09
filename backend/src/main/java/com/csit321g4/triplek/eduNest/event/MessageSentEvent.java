package com.csit321g4.triplek.eduNest.event;

import com.csit321g4.triplek.eduNest.dto.MessageResponse;

/** Published after a chat message is saved. */
public record MessageSentEvent(MessageResponse message, Integer receiverId, boolean receiverIsOwner) {
}
