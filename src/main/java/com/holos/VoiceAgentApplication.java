package com.holos;

import com.holos.campaign.CampaignDispatcherProperties;
import com.holos.config.AgentProperties;
import com.holos.config.BankApiProperties;
import com.holos.config.CustomerAuthProperties;
import com.holos.config.IciciBankApiProperties;
import com.holos.config.OutboxRelayProperties;
import com.holos.otp.MultiChannelOtpProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
        AgentProperties.class,
        BankApiProperties.class,
        IciciBankApiProperties.class,
        CustomerAuthProperties.class,
        OutboxRelayProperties.class,
        CampaignDispatcherProperties.class,
        MultiChannelOtpProperties.class
})
public class VoiceAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoiceAgentApplication.class, args);
    }
}
