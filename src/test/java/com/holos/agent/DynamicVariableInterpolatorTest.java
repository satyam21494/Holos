package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DynamicVariableInterpolatorTest {

    @Test
    void aKnownVariableIsSubstituted() {
        String result = DynamicVariableInterpolator.interpolate(
                "You are {{business_name}}'s support agent.", "{\"business_name\":\"Acme Bank\"}");
        assertThat(result).isEqualTo("You are Acme Bank's support agent.");
    }

    @Test
    void multipleVariablesAreAllSubstituted() {
        String result = DynamicVariableInterpolator.interpolate(
                "{{greeting}}, welcome to {{business_name}}.",
                "{\"greeting\":\"Hello\",\"business_name\":\"Acme\"}");
        assertThat(result).isEqualTo("Hello, welcome to Acme.");
    }

    @Test
    void aKeyWithNoDefaultIsLeftLiteralRatherThanBlanked() {
        String result = DynamicVariableInterpolator.interpolate(
                "You are {{business_name}}'s agent.", "{\"other_key\":\"value\"}");
        assertThat(result).isEqualTo("You are {{business_name}}'s agent.");
    }

    @Test
    void whitespaceInsideTheBracesIsTolerated() {
        String result = DynamicVariableInterpolator.interpolate(
                "Hi {{ business_name }}.", "{\"business_name\":\"Acme\"}");
        assertThat(result).isEqualTo("Hi Acme.");
    }

    @Test
    void nullVariablesJsonLeavesTheTemplateUnchanged() {
        assertThat(DynamicVariableInterpolator.interpolate("Hi {{business_name}}.", null))
                .isEqualTo("Hi {{business_name}}.");
    }

    @Test
    void blankVariablesJsonLeavesTheTemplateUnchanged() {
        assertThat(DynamicVariableInterpolator.interpolate("Hi {{business_name}}.", "  "))
                .isEqualTo("Hi {{business_name}}.");
    }

    @Test
    void malformedVariablesJsonSurvivesRatherThanThrowing() {
        assertThat(DynamicVariableInterpolator.interpolate("Hi {{business_name}}.", "not json"))
                .isEqualTo("Hi {{business_name}}.");
    }

    @Test
    void nullTemplateStaysNull() {
        assertThat(DynamicVariableInterpolator.interpolate(null, "{\"a\":\"b\"}")).isNull();
    }

    @Test
    void aSubstitutedValueContainingARegexSpecialCharacterIsInsertedLiterally() {
        // Matcher.quoteReplacement's whole reason to exist: a value like "$1" or "a\b" must be
        // inserted as those literal characters, not interpreted as a backreference.
        String result = DynamicVariableInterpolator.interpolate(
                "Price: {{amount}}", "{\"amount\":\"$1.50 (per \\\\ unit)\"}");
        assertThat(result).isEqualTo("Price: $1.50 (per \\ unit)");
    }

    @Test
    void templateWithNoPlaceholdersIsUnchanged() {
        assertThat(DynamicVariableInterpolator.interpolate("Plain text.", "{\"a\":\"b\"}"))
                .isEqualTo("Plain text.");
    }
}
