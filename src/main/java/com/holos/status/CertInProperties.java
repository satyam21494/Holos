package com.holos.status;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The organization's own registered Point of Contact for CERT-In (Annexure II of the Directions
 * -- a real PoC must already be registered with CERT-In via {@code info@cert-in.org.in} before
 * any of this matters; this class does not register one, it only lets the draft report
 * ({@link SystemStatusService#certInReportDraft}) include real contact details instead of
 * fabricated ones). Every field defaults blank -- the draft report shows a clear
 * {@code <CONFIGURE agent.cert-in.poc.*>} placeholder for anything unset, never an invented name
 * or number, the same "don't fabricate a provider identifier" discipline every mock adapter in
 * this codebase already follows for a different kind of missing real data. */
@ConfigurationProperties(prefix = "agent.cert-in.poc")
public class CertInProperties {

    private String name = "";
    private String designation = "";
    private String organisation = "Holos";
    private String officeAddress = "";
    private String email = "";
    private String mobile = "";
    private String officePhone = "";
    private String officeFax = "";

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getOrganisation() { return organisation; }
    public void setOrganisation(String organisation) { this.organisation = organisation; }
    public String getOfficeAddress() { return officeAddress; }
    public void setOfficeAddress(String officeAddress) { this.officeAddress = officeAddress; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getOfficePhone() { return officePhone; }
    public void setOfficePhone(String officePhone) { this.officePhone = officePhone; }
    public String getOfficeFax() { return officeFax; }
    public void setOfficeFax(String officeFax) { this.officeFax = officeFax; }
}
