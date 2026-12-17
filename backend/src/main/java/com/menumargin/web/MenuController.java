package com.menumargin.web;

import com.menumargin.auth.CurrentStore;
import com.menumargin.repository.IngredientRepository;
import com.menumargin.service.MarginService;
import com.menumargin.service.QuoteService;
import com.menumargin.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 核心流程 API：所有端點都需要登入，店家一律取自 JWT */
@RestController
@RequestMapping("/api")
class MenuController {

    private final MarginService marginService;
    private final QuoteService quoteService;
    private final IngredientRepository ingredients;

    MenuController(MarginService marginService, QuoteService quoteService, IngredientRepository ingredients) {
        this.marginService = marginService;
        this.quoteService = quoteService;
        this.ingredients = ingredients;
    }

    /** 每道菜目前的成本、成本率、是否低於目標毛利、建議售價 */
    @GetMapping("/dishes/margins")
    MarginReport margins(@AuthenticationPrincipal Jwt jwt) {
        return marginService.report(CurrentStore.of(jwt));
    }

    /** 店內食材清單：「我的食材」頁（唯讀），以及確認報價時改選食材用 */
    @GetMapping("/ingredients")
    List<IngredientView> ingredients(@AuthenticationPrincipal Jwt jwt) {
        return ingredients.findByStoreIdOrderByName(CurrentStore.of(jwt)).stream()
            .map(i -> new IngredientView(i.getId(), i.getName(), i.getBaseUnit(), i.getPurchaseQty(), i.getPurchasePrice(), i.getUpdatedAt()))
            .toList();
    }

    /** 解析報價文字，回傳建議讓使用者逐筆確認（此時還不會修改任何價格） */
    @PostMapping("/quotes/parse")
    QuoteSuggestion parse(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ParseQuoteRequest request) {
        return quoteService.parse(CurrentStore.of(jwt), request.text());
    }

    /** 套用使用者確認過的報價，回傳重算後的毛利（含套用前的成本率供比較） */
    @PostMapping("/quotes/{id}/apply")
    MarginReport apply(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody ApplyQuoteRequest request) {
        return quoteService.apply(CurrentStore.of(jwt), id, request);
    }
}
