package com.exchangelab.common.model;

import lombok.Builder;
import lombok.Data;

/**
 * 成交事件 — 撮合引擎的輸出
 *
 * 每一筆撮合產生一個 TradeEvent，包含 maker 和 taker 的資訊。
 *
 * @see <a href="https://github.com/exchange-core/exchange-core">exchange-core TradeEvent</a>
 */
@Data
@Builder
public class TradeEvent {

    private long makerOrderId;

    private long takerOrderId;

    /**
     * 成交價格 (price * 10^8)
     */
    private long price;

    /**
     * 成交數量 (size * 10^8)
     */
    private long size;

    private long timestamp;
}
