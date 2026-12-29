package com.app.KwataJob.Config;

import com.app.KwataJob.Service.PromoCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class PromoCodeBackfillConfig {
    private final PromoCodeService promoCodeService;

    @Bean
    CommandLineRunner backfillPromoCodes() {
        return args -> promoCodeService.backfillExistingUsers();
    }
}
