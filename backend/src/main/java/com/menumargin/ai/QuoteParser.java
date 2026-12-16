package com.menumargin.ai;

import java.util.List;

/** 把供應商訊息整理成結構化的報價；只負責「讀懂文字」，不做任何計算或寫入 */
public interface QuoteParser {

    /** 顯示給使用者的解析方式名稱 */
    String name();

    List<ParsedLine> parse(String text, List<String> knownIngredientNames);
}
