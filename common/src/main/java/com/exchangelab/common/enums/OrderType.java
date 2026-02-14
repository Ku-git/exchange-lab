package com.exchangelab.common.enums;

/**
 * 訂單類型
 *
 * GTC - Good Till Cancel: 掛單直到成交或取消
 * IOC - Immediate or Cancel: 立即成交，未成交部分取消
 * FOK - Fill or Kill: 全部成交或全部取消
 */
public enum OrderType {

    GTC,
    IOC,
    FOK
}
