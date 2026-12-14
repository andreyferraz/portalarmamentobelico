package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class PublicFeatureFlagsModelAdvice {

    private final boolean eventosEnabled;

    public PublicFeatureFlagsModelAdvice(
            @Value("${app.features.eventos-enabled:false}") boolean eventosEnabled) {
        this.eventosEnabled = eventosEnabled;
    }

    @ModelAttribute("eventosEnabled")
    public boolean eventosEnabled() {
        return eventosEnabled;
    }
}
