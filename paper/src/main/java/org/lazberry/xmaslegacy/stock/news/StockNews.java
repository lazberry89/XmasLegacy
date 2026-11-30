package org.lazberry.xmaslegacy.stock.news;

import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;

/** @param rate price change it will cause, e.g. 0.2 for +20% */
@ConsumableClass
public record StockNews(String stock, double rate, String headline) {
}
