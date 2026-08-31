package com.holos.status;

/**
 * The 20 categories of cyber security incidents CERT-In's Directions (No. 20(3)/2022-CERT-In,
 * 28 April 2022, issued under section 70B(6) of the IT Act 2000) make mandatorily reportable
 * within 6 hours of noticing or being brought to notice — Annexure I, verbatim, confirmed against
 * the real published PDF (cert-in.org.in) rather than assumed or paraphrased from a summary. Not
 * every incident on the status page falls into one of these; only a human deciding an incident
 * matches one of these categories should ever set {@link SystemIncident#isCertInReportable()}.
 */
public enum CertInIncidentCategory {
    TARGETED_SCANNING_OR_PROBING("Targeted scanning/probing of critical networks/systems"),
    COMPROMISE_OF_CRITICAL_SYSTEMS("Compromise of critical systems/information"),
    UNAUTHORISED_ACCESS("Unauthorised access of IT systems/data"),
    WEBSITE_DEFACEMENT_OR_INTRUSION(
            "Defacement of website or intrusion into a website and unauthorised changes such as inserting malicious code, links to external websites etc."),
    MALICIOUS_CODE_ATTACK(
            "Malicious code attacks such as spreading of virus/worm/Trojan/Bots/Spyware/Ransomware/Cryptominers"),
    ATTACK_ON_SERVERS_OR_NETWORK_DEVICES(
            "Attack on servers such as Database, Mail and DNS and network devices such as Routers"),
    IDENTITY_THEFT_SPOOFING_OR_PHISHING("Identity Theft, spoofing and phishing attacks"),
    DOS_OR_DDOS_ATTACK("Denial of Service (DoS) and Distributed Denial of Service (DDoS) attacks"),
    ATTACK_ON_CRITICAL_INFRASTRUCTURE(
            "Attacks on Critical infrastructure, SCADA and operational technology systems and Wireless networks"),
    ATTACK_ON_APPLICATION("Attacks on Application such as E-Governance, E-Commerce etc."),
    DATA_BREACH("Data Breach"),
    DATA_LEAK("Data Leak"),
    ATTACK_ON_IOT_DEVICES("Attacks on Internet of Things (IoT) devices and associated systems, networks, software, servers"),
    ATTACK_ON_DIGITAL_PAYMENT_SYSTEMS("Attacks or incident affecting Digital Payment systems"),
    ATTACK_THROUGH_MALICIOUS_MOBILE_APPS("Attacks through Malicious mobile Apps"),
    FAKE_MOBILE_APP("Fake mobile Apps"),
    UNAUTHORISED_ACCESS_TO_SOCIAL_MEDIA("Unauthorised access to social media accounts"),
    ATTACK_ON_CLOUD_COMPUTING_SYSTEMS(
            "Attacks or malicious/suspicious activities affecting Cloud computing systems/servers/software/applications"),
    ATTACK_ON_EMERGING_TECH(
            "Attacks or malicious/suspicious activities affecting systems/servers/networks/software/applications related to "
                    + "Big Data, Block chain, virtual assets, virtual asset exchanges, custodian wallets, Robotics, "
                    + "3D and 4D Printing, additive manufacturing, Drones"),
    ATTACK_ON_AI_OR_ML_SYSTEMS(
            "Attacks or malicious/suspicious activities affecting systems/servers/software/applications related to "
                    + "Artificial Intelligence and Machine Learning");

    private final String officialDescription;

    CertInIncidentCategory(String officialDescription) {
        this.officialDescription = officialDescription;
    }

    /** The exact Annexure I wording, for the draft report -- not a paraphrase, so it reads
     * identically to what CERT-In itself published. */
    public String getOfficialDescription() {
        return officialDescription;
    }
}
