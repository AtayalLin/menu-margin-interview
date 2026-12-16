package com.menumargin.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedQuoteParserTest {

    final RuleBasedQuoteParser parser = new RuleBasedQuoteParser();
    final List<String> known = List.of("雞胸肉", "雞蛋", "鮮奶油", "培根");

    @Test
    void parsesTheDemoQuote() {
        List<ParsedLine> lines = parser.parse(
            "老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！", known);

        assertThat(lines).extracting(ParsedLine::ingredientName).containsExactly("雞胸肉", "雞蛋", "鮮奶油");
        assertThat(lines.get(0)).satisfies(l -> {
            assertThat(l.quantity()).isEqualByComparingTo("1");
            assertThat(l.unit()).isEqualTo("kg");
            assertThat(l.price()).isEqualByComparingTo("210");
        });
        assertThat(lines.get(1).quantity()).isEqualByComparingTo("30");
        assertThat(lines.get(1).unit()).isEqualTo("pcs");
        assertThat(lines.get(2).unit()).isEqualTo("l");
    }

    @Test
    void takesNewPriceFromOldToNewNotation() {
        ParsedLine line = parser.parse("培根 1kg 280→320", known).get(0);
        assertThat(line.price()).isEqualByComparingTo("320");
    }

    @Test
    void keepsUnknownNameSoUserCanFixIt() {
        ParsedLine line = parser.parse("松露醬 500g 1200", known).get(0);
        assertThat(line.ingredientName()).isEqualTo("松露醬");
        assertThat(line.price()).isEqualByComparingTo("1200");
    }
}
