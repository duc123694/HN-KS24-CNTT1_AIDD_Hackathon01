package com.cateringbox.dto;

public class DailyReportResponse {
  private final String date;
  private final int deliveredOrders;
  private final int deliveredServings;
  private final int totalDailyLimit;
  private final int occupancyRate;
  private final long revenue;

  public DailyReportResponse(
      String date,
      int deliveredOrders,
      int deliveredServings,
      int totalDailyLimit,
      int occupancyRate,
      long revenue) {
    this.date = date;
    this.deliveredOrders = deliveredOrders;
    this.deliveredServings = deliveredServings;
    this.totalDailyLimit = totalDailyLimit;
    this.occupancyRate = occupancyRate;
    this.revenue = revenue;
  }

  public String getDate() {
    return date;
  }

  public int getDeliveredOrders() {
    return deliveredOrders;
  }

  public int getDeliveredServings() {
    return deliveredServings;
  }

  public int getTotalDailyLimit() {
    return totalDailyLimit;
  }

  public int getOccupancyRate() {
    return occupancyRate;
  }

  public long getRevenue() {
    return revenue;
  }
}
