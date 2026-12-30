package com.app.KwataJob.Service;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EvolutionApiClientTests {
    @Test
    void sendsTextAtTopLevelForEvolutionV24() {
        assertEquals(
                Map.of("number", "237690000000", "text", "Code 123456"),
                EvolutionApiClient.textPayload("237690000000", "Code 123456"));
    }
}
