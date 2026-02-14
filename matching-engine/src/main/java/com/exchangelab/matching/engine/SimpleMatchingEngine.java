package com.exchangelab.matching.engine;

import com.exchangelab.common.enums.OrderAction;
import com.exchangelab.common.model.OrderCommand;
import com.exchangelab.common.model.TradeEvent;
import com.exchangelab.matching.orderbook.OrderBook;
import com.exchangelab.matching.orderbook.OrderBookNaiveImpl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 簡易撮合引擎 — Phase D 入口
 *
 * 單線程設計（Single Writer Principle），每個 symbol 一個 OrderBook。
 * Phase A 會升級為 Disruptor Ring Buffer 驅動。
 *
 * 參考: exchange-core MatchingEngineRouter
 */
public class SimpleMatchingEngine {

    /** symbolId → OrderBook */
    private final Map<Integer, OrderBook> orderBooks = new HashMap<>();

    /**
     * 處理訂單指令，回傳成交事件
     */
    public List<TradeEvent> processCommand(OrderCommand command) {
        OrderBook orderBook = orderBooks.computeIfAbsent(
                command.getSymbolId(),
                id -> new OrderBookNaiveImpl()
        );

        return switch (command.getAction()) {
            case PLACE -> orderBook.processOrder(command);
            case CANCEL -> {
                orderBook.cancelOrder(command.getOrderId());
                yield Collections.emptyList();
            }
            case MODIFY -> {
                // Phase D 簡化: 先 cancel 再 place
                orderBook.cancelOrder(command.getOrderId());
                yield orderBook.processOrder(command);
            }
        };
    }

    /**
     * 取得指定 symbol 的 OrderBook
     */
    public OrderBook getOrderBook(int symbolId) {
        return orderBooks.get(symbolId);
    }
}
