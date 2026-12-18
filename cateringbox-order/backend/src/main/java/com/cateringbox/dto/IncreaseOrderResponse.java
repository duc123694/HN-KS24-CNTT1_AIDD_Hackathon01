package com.cateringbox.dto;

import com.cateringbox.model.MealOrder;
import com.cateringbox.model.OrderModification;
import java.util.List;

public class IncreaseOrderResponse {
  private final MealOrder order;
  private final int fee;
  private final List<OrderModification> history;

  public IncreaseOrderResponse(MealOrder order, int fee, List<OrderModification> history) {
    this.order = order;
    this.fee = fee;
    this.history = history;
  }

  public MealOrder getOrder() {
    return order;
  }

  public int getFee() {
    return fee;
  }

  public List<OrderModification> getHistory() {
    return history;
  }
}
