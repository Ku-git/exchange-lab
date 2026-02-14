package com.exchangelab.common.model;

import com.exchangelab.common.enums.OrderAction;
import com.exchangelab.common.enums.OrderSide;
import com.exchangelab.common.enums.OrderType;
import lombok.Builder;
import lombok.Data;

/**
 * 訂單指令 — Ring Buffer 中的事件單位
 *
 * 價格和數量用 long 表示（乘以 10^8），避免 BigDecimal 的 GC 壓力。
 * 例如：price = 5000000000000L 代表 50000.00000000
 *
 * @see <a href="https://github.com/exchange-core/exchange-core">exchange-core OrderCommand</a>
 */
@Data
@Builder
public class OrderCommand {

    private long orderId;

    private long uid;

    private int symbolId;

    private OrderAction action;

    private OrderType type;

    private OrderSide side;

    /**
     * 價格 (price * 10^8)
     * 例如 50000.00 USDT → 5_000_000_000_000L
     */
    private long price;

    /**
     * 數量 (size * 10^8)
     * 例如 1.5 BTC → 150_000_000L
     */
    private long size;

    private long timestamp;
}
