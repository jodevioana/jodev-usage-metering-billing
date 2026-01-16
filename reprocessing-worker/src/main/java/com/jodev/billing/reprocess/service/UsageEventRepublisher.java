package com.jodev.billing.reprocess.service;

import com.jodev.billing.reprocess.model.UsageEvent;

public interface UsageEventRepublisher {
    void publish(UsageEvent event);
}
