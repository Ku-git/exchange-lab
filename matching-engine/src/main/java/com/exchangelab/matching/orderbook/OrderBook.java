package com.exchangelab.matching.orderbook;

import com.exchangelab.common.model.OrderCommand;
import com.exchangelab.common.model.TradeEvent;

import java.util.List;
import java.util.NavigableMap;

/**
 * 訂單簿介面 — 撮合核心操作定義
 *
 * Phase D: OrderBookNaiveImpl (TreeMap)
 * Phase A: 升級為 Disruptor + Adaptive Radix Tree (參考 exchange-core OrderBookDirectImpl)
 */
public interface OrderBook {

    /**
     * 處理訂單指令（下單），回傳產生的成交事件
     */
    List<TradeEvent> processOrder(OrderCommand command);

    /**
     * 取消訂單
     *
     * @return true 如果成功取消
     */
    boolean cancelOrder(long orderId);

    /**
     * 取得買單簿 (降序：價格高優先)
     */
    NavigableMap<Long, OrdersBucket> getBidBuckets();

    /**
     * 取得賣單簿 (升序：價格低優先)
     */
    NavigableMap<Long, OrdersBucket> getAskBuckets();

    /**
     * 取得最佳買價，無買單時回傳 -1
     */
    long getBestBidPrice();

    /**
     * 取得最佳賣價，無賣單時回傳 -1
     */
    long getBestAskPrice();
}
