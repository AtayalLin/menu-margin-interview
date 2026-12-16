package com.menumargin.service;

import com.menumargin.common.BusinessException;
import com.menumargin.domain.Dish;
import com.menumargin.domain.Store;
import com.menumargin.repository.DishRepository;
import com.menumargin.repository.StoreRepository;
import com.menumargin.web.dto.DishMarginView;
import com.menumargin.web.dto.MarginReport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

import static com.menumargin.service.MarginCalculator.*;

@Service
public class MarginService {

    private final StoreRepository stores;
    private final DishRepository dishes;

    MarginService(StoreRepository stores, DishRepository dishes) {
        this.stores = stores;
        this.dishes = dishes;
    }

    @Transactional(readOnly = true)
    public MarginReport report(Long storeId) {
        return report(storeId, Map.of());
    }

    /** 目前每道菜的成本率；套用報價前先記下，用來和套用後比較 */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> costRatios(Long storeId) {
        return dishes.findByStoreIdOrderById(storeId).stream()
            .collect(Collectors.toMap(Dish::getId, d -> costRatioPct(dishCost(d), d.getPrice())));
    }

    @Transactional(readOnly = true)
    public MarginReport report(Long storeId, Map<Long, BigDecimal> previousCostRatios) {
        Store store = stores.findById(storeId).orElseThrow(() -> BusinessException.notFound("店家"));
        BigDecimal target = store.getTargetMarginPct();

        var views = dishes.findByStoreIdOrderById(storeId).stream().map(d -> {
            BigDecimal cost = dishCost(d);
            boolean below = belowTarget(cost, d.getPrice(), target);
            return new DishMarginView(
                d.getId(), d.getName(), d.getPrice(), cost,
                costRatioPct(cost, d.getPrice()),
                previousCostRatios.get(d.getId()),
                below,
                below ? suggestedPrice(cost, target) : null);
        }).toList();

        return new MarginReport(store.getName(), target, HUNDRED.subtract(target), views);
    }
}
