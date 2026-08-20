package com.holos.conductor;

/** @param websiteText  visible text already extracted from the tenant's site — never raw HTML;
 *                       see {@code ConductorService.draftAgent}
 * @param businessDescription free-text hint from the caller, used when the site's own text is
 *                       thin or absent; may be blank */
public record AgentDraftRequest(String websiteText, String businessDescription) {
}
