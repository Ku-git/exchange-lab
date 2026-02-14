package com.exchangelab.matching.orderbook;

import com.exchangelab.common.enums.OrderSide;
import com.exchangelab.common.enums.OrderType;
import com.exchangelab.common.model.OrderCommand;
import com.exchangelab.common.model.TradeEvent;

import java.util.*;

/**
 * TreeMap 版訂單簿 — Phase D 入門實作
 *
 * 使用標準 Java 集合，邏輯清晰，適合理解撮合演算法本身。
 * Phase A 會升級為 Adaptive Radix Tree + ObjectPool (參考 exchange-core OrderBookDirectImpl)。
 *
 * <pre>
 * Bids (買單): TreeMap 降序 → 價格高的優先
 *   50100: [O1, O2]
 *   50050: [O3]
 *   50000: [O4]
 *
 * Asks (賣單): TreeMap 升序 → 價格低的優先
 *   50200: [O5]
 *   50250: [O6, O7]
 *   50300: [O8]
 * </pre>
 *
 * @see <a href="https://github.com/exchange-core/exchange-core">exchange-core OrderBookNaiveImpl</a>
 */
public class OrderBookNaiveImpl implements OrderBook {

    /** 買單簿：降序排列（價格高優先） */
    private final NavigableMap<Long, OrdersBucket> bidBuckets = new TreeMap<>(Collections.reverseOrder());

    /** 賣單簿：升序排列（價格低優先） */
    private final NavigableMap<Long, OrdersBucket> askBuckets = new TreeMap<>();

    /** O(1) 訂單查找 (orderId → side)，用於快速 Cancel */
    private final Map<Long, OrderSide> orderSideIndex = new HashMap<>();

    @Override
    public List<TradeEvent> processOrder(OrderCommand command) {
        return switch (command.getSide()) {
            case BID -> processOrder(command, askBuckets, bidBuckets);
            case ASK -> processOrder(command, bidBuckets, askBuckets);
        };
    }

    /**
     * 核心撮合邏輯
     *
     * @param taker         主動方訂單
     * @param oppositeBook  對手方訂單簿（BID 的對手是 ASK，反之亦然）
     * @param sameBook      同方向訂單簿（未成交部分掛單用）
     */
    private List<TradeEvent> processOrder(
            OrderCommand taker,
            NavigableMap<Long, OrdersBucket> oppositeBook,
            NavigableMap<Long, OrdersBucket> sameBook) {

        List<TradeEvent> trades = new ArrayList<>();

        // 持續撮合直到無法匹配
        while (taker.getSize() > 0 && !oppositeBook.isEmpty()) {
            Map.Entry<Long, OrdersBucket> bestEntry = oppositeBook.firstEntry();
            long bestPrice = bestEntry.getKey();

            // 檢查價格是否可以撮合
            if (!canMatch(taker, bestPrice)) {
                break;
            }

            // 在該價格層級撮合
            OrdersBucket bucket = bestEntry.getValue();
            trades.addAll(bucket.match(taker));

            // 該價格層級的訂單全部成交後，移除空的 bucket
            if (bucket.isEmpty()) {
                oppositeBook.pollFirstEntry();
            }
        }

        // IOC: 未成交部分直接取消
        // FOK: 應在撮合前檢查（此處簡化處理）
        // GTC: 未成交部分掛單
        if (taker.getSize() > 0 && taker.getType() == OrderType.GTC) {
            addToBook(taker, sameBook);
        }

        return trades;
    }

    /**
     * 判斷 taker 和 maker 的最佳價格是否可以撮合
     */
    private boolean canMatch(OrderCommand taker, long bestOppositePrice) {
        return switch (taker.getSide()) {
            case BID -> taker.getPrice() >= bestOppositePrice;  // 買價 >= 最低賣價
            case ASK -> taker.getPrice() <= bestOppositePrice;  // 賣價 <= 最高買價
        };
    }

    /**
     * 將未成交部分加入訂單簿 (掛單)
     */
    private void addToBook(OrderCommand order, NavigableMap<Long, OrdersBucket> book) {
        book.computeIfAbsent(order.getPrice(), OrdersBucket::new)
                .addOrder(order);
        orderSideIndex.put(order.getOrderId(), order.getSide());
    }

    @Override
    public boolean cancelOrder(long orderId) {
        OrderSide side = orderSideIndex.remove(orderId);
        if (side == null) {
            return false;
        }

        NavigableMap<Long, OrdersBucket> book = (side == OrderSide.BID) ? bidBuckets : askBuckets;
        Iterator<Map.Entry<Long, OrdersBucket>> it = book.entrySet().iterator();
        while (it.hasNext()) {
            OrdersBucket bucket = it.next().getValue();
            if (bucket.removeOrder(orderId)) {
                if (bucket.isEmpty()) {
                    it.remove();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public NavigableMap<Long, OrdersBucket> getBidBuckets() {
        return Collections.unmodifiableNavigableMap(bidBuckets);
    }

    @Override
    public NavigableMap<Long, OrdersBucket> getAskBuckets() {
        return Collections.unmodifiableNavigableMap(askBuckets);
    }

    @Override
    public long getBestBidPrice() {
        return bidBuckets.isEmpty() ? -1 : bidBuckets.firstKey();
    }

    @Override
    public long getBestAskPrice() {
        return askBuckets.isEmpty() ? -1 : askBuckets.firstKey();
    }
}
