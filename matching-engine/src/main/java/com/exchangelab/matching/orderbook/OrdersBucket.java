package com.exchangelab.matching.orderbook;

import com.exchangelab.common.model.OrderCommand;
import com.exchangelab.common.model.TradeEvent;
import lombok.Getter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 同價格訂單佇列 — Price-Time Priority 的 Time 部分
 *
 * 同一個價格的所有訂單按 FIFO 排列。
 * Taker 進來時依序吃掉佇列中的 Maker 訂單。
 *
 * 參考: exchange-core OrdersBucketNaive
 */
public class OrdersBucket {

    @Getter
    private final long price;

    private final Deque<OrderCommand> orders = new ArrayDeque<>();

    public OrdersBucket(long price) {
        this.price = price;
    }

    /**
     * 加入訂單到佇列尾端 (Maker)
     */
    public void addOrder(OrderCommand order) {
        orders.addLast(order);
    }

    /**
     * 嘗試撮合 taker 訂單，回傳成交事件列表
     *
     * @param taker 主動方訂單
     * @return 成交事件列表
     */
    public List<TradeEvent> match(OrderCommand taker) {
        List<TradeEvent> trades = new ArrayList<>();

        while (!orders.isEmpty() && taker.getSize() > 0) {
            OrderCommand maker = orders.peekFirst();
            long matchSize = Math.min(taker.getSize(), maker.getSize());

            trades.add(TradeEvent.builder()
                    .makerOrderId(maker.getOrderId())
                    .takerOrderId(taker.getOrderId())
                    .price(price)
                    .size(matchSize)
                    .timestamp(System.nanoTime())
                    .build());

            taker.setSize(taker.getSize() - matchSize);
            maker.setSize(maker.getSize() - matchSize);

            if (maker.getSize() == 0) {
                orders.pollFirst();
            }
        }

        return trades;
    }

    /**
     * 移除指定訂單 (Cancel)
     *
     * @return true 如果找到並移除
     */
    public boolean removeOrder(long orderId) {
        return orders.removeIf(o -> o.getOrderId() == orderId);
    }

    public boolean isEmpty() {
        return orders.isEmpty();
    }

    public int size() {
        return orders.size();
    }

    /**
     * 佇列中所有訂單的剩餘總量
     */
    public long getTotalSize() {
        return orders.stream().mapToLong(OrderCommand::getSize).sum();
    }
}
