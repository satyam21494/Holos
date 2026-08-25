package com.holos.otp;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "holos.otp")
public class MultiChannelOtpProperties {
    private Duration challengeTtl = Duration.ofMinutes(3);
    private int maxAttempts = 5;
    private long maxChallengesPerDestinationHour = 5;
    private long maxChallengesPerTenantMinute = 120;
    private boolean autofillEnabled = true;
    private String autofillOrigin = "";
    private String smsTemplate = "Your Holos verification code is {code}. It expires in {minutes} minutes.";
    private String whatsappTemplateName = "holos_otp";
    private String pepper = "";
    public Duration getChallengeTtl() { return challengeTtl; }
    public void setChallengeTtl(Duration challengeTtl) { this.challengeTtl = challengeTtl; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public long getMaxChallengesPerDestinationHour() { return maxChallengesPerDestinationHour; }
    public void setMaxChallengesPerDestinationHour(long value) { this.maxChallengesPerDestinationHour = value; }
    public long getMaxChallengesPerTenantMinute() { return maxChallengesPerTenantMinute; }
    public void setMaxChallengesPerTenantMinute(long value) { this.maxChallengesPerTenantMinute = value; }
    public boolean isAutofillEnabled() { return autofillEnabled; }
    public void setAutofillEnabled(boolean autofillEnabled) { this.autofillEnabled = autofillEnabled; }
    public String getAutofillOrigin() { return autofillOrigin; }
    public void setAutofillOrigin(String autofillOrigin) { this.autofillOrigin = autofillOrigin; }
    public String getSmsTemplate() { return smsTemplate; }
    public void setSmsTemplate(String smsTemplate) { this.smsTemplate = smsTemplate; }
    public String getWhatsappTemplateName() { return whatsappTemplateName; }
    public void setWhatsappTemplateName(String value) { this.whatsappTemplateName = value; }
    public String getPepper() { return pepper; }
    public void setPepper(String pepper) { this.pepper = pepper; }
}
