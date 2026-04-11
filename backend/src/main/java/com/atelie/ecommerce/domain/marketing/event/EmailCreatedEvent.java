package com.atelie.ecommerce.domain.marketing.event;

import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import java.util.UUID;

/**
 * Event triggered when a new email is added to the queue.
 * Used to implement a Push (Event-Driven) architecture, eliminating polling latency.
 */
public record EmailCreatedEvent(
    UUID emailId,
    EmailQueue.EmailPriority priority
) {}
