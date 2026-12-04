package com.keepcard.card.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CardFillTest {

    @ParameterizedTest
    @CsvSource({"0, 1", "770, 1", "999, 1", "1000, 2", "1070, 2", "2500, 3", "-50, 1"})
    void aFullCardOpensTheNextOne(int earned, int cards) {
        assertThat(CardFill.cardsNeeded(earned)).isEqualTo(cards);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            0    | 1 | 0
            770  | 1 | 770
            1070 | 2 | 1000,70
            1000 | 2 | 1000,0
            300  | 3 | 300,0,0
            2500 | 2 | 1000,1500
            -20  | 2 | 0,0
            """)
    void fillsTheOldestCardFirst(int earned, int cardCount, String expected) {
        var fills = List.of(expected.split(",")).stream().map(Integer::valueOf).toList();

        assertThat(CardFill.spread(earned, cardCount)).isEqualTo(fills);
    }
}
