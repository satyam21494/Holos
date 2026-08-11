package com.bankvoiceagent;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.config.CustomerAuthProperties;
import com.bankvoiceagent.config.IciciBankApiProperties;
import com.bankvoiceagent.config.OutboxRelayProperties;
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
        OutboxRelayProperties.class
})
public class VoiceAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoiceAgentApplication.class, args);
    }
}
