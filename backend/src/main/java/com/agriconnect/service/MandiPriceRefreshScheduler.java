package com.agriconnect.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily IST morning refresh for Agmarknet mandi prices.
 * Runs only when DATA_GOV_IN_API_KEY is configured.
 */
@Component
public class MandiPriceRefreshScheduler {
    private static final Logger log = LoggerFactory.getLogger(MandiPriceRefreshScheduler.class);
    private final AgmarknetMandiPriceProvider agmarknet;

    public MandiPriceRefreshScheduler(AgmarknetMandiPriceProvider agmarknet) {
        this.agmarknet = agmarknet;
    }

    @Scheduled(cron = "${app.mandi.refresh-cron:0 30 7 * * *}", zone = "Asia/Kolkata")
    public void scheduledRefresh() {
        if (!agmarknet.isConfigured()) {
            log.debug("Skipping scheduled mandi refresh: DATA_GOV_IN_API_KEY not configured.");
            return;
        }
        var result = agmarknet.refresh(null, null, null);
        log.info("Scheduled mandi refresh finished: success={}, fetched={}, upserted={}",
                result.success(), result.fetchedCount(), result.upsertedCount());
    }
}
