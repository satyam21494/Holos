package com.bankvoiceagent.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SpokenNumbersTest {

    @Test
    void readsDigitsSpokenOneByOne() {
        // The dominant way a caller reads a meter dial.
        assertThat(SpokenNumbers.digits("four eight nine zero zero", 3, 8)).contains("48900");
    }

    @Test
    void acceptsOhAndNoughtForZero() {
        assertThat(SpokenNumbers.digits("four eight nine oh oh", 3, 8)).contains("48900");
        assertThat(SpokenNumbers.digits("one nought nought", 3, 8)).contains("100");
    }

    @Test
    void expandsDoubleAndTriple() {
        // Common in Indian and British English; failing on it looks broken.
        assertThat(SpokenNumbers.digits("four double eight zero", 3, 8)).contains("4880");
        assertThat(SpokenNumbers.digits("triple seven one", 3, 8)).contains("7771");
    }

    @Test
    void toleratesDigitsMixedWithWords() {
        assertThat(SpokenNumbers.digits("it is 4 8 nine zero zero", 3, 8)).contains("48900");
    }

    @Test
    void ignoresFillerWordsAroundTheNumber() {
        assertThat(SpokenNumbers.digits("um the reading is four eight nine zero zero please", 3, 8))
                .contains("48900");
    }

    @Test
    void refusesSomethingLongerThanAnyPlausibleReading() {
        // Truncating into a wrong value would submit a wrong reading.
        assertThat(SpokenNumbers.digits("one two three four five six seven eight nine zero", 3, 8))
                .isEmpty();
    }

    @Test
    void refusesWhenThereIsNoNumberAtAll() {
        assertThat(SpokenNumbers.digits("I am not sure what it says", 3, 8)).isEmpty();
        assertThat(SpokenNumbers.digits("", 3, 8)).isEmpty();
        assertThat(SpokenNumbers.digits(null, 3, 8)).isEmpty();
    }

    @Test
    void refusesTooFewDigits() {
        assertThat(SpokenNumbers.digits("four eight", 3, 8)).isEmpty();
    }
}
