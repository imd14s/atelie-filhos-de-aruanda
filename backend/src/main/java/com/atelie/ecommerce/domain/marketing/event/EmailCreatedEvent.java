package com.atelie.ecommerce.domain.marketing.event;

import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;

/**
 * Event triggered when a new email is added to the queue.
 * Used to implement a Push (Event-Driven) architecture, eliminating polling latency.
 */
public record EmailCreatedEvent(
    UUID emailId,
    EmailQueue.EmailPriority priority
) {}
