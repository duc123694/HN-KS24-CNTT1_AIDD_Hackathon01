import { useEffect, useState } from "react";
import {
  confirmOrder,
  createOrder,
  deliverOrder,
  fetchDailyReport,
  fetchHealth,
  fetchMenuItems,
  fetchOrderHistory,
  fetchOrders,
  increaseOrder,
} from "./api/ordersApi";

const INITIAL_FORM = {
  menuItemId: "1",
  companyName: "",
  deliveryDate: "2026-12-18",
  quantity: "10",
};

const HISTORY_STORAGE_KEY = "cateringbox_active_history_order_id";

const STATUS_LABELS = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  DELIVERED: "Đã giao",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [menuItems, setMenuItems] = useState([]);
  const [orders, setOrders] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", date: "" });
  const [banner, setBanner] = useState(null);

  const [increaseTarget, setIncreaseTarget] = useState(null);
  const [newQuantityInput, setNewQuantityInput] = useState("");
  const [historyView, setHistoryView] = useState(null);

  const [deliverTarget, setDeliverTarget] = useState(null);
  const [lateMinutesInput, setLateMinutesInput] = useState("0");

  const [reportDate, setReportDate] = useState("2026-12-15");
  const [reportData, setReportData] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, ordersData] = await Promise.all([fetchHealth(), fetchOrders(nextFilters)]);
      setToday(healthData.today);
      setOrders(ordersData.orders);
      return ordersData.orders;
    } catch (err) {
      setBanner({ type: "err", text: err.message });
      return null;
    }
  }

  async function loadHistory(orderId, silentIfNotFound = false) {
    try {
      const data = await fetchOrderHistory(orderId);
      setHistoryView({ orderId: Number(orderId), items: data.history || [] });
      sessionStorage.setItem(HISTORY_STORAGE_KEY, String(orderId));
    } catch (err) {
      if (silentIfNotFound) {
        sessionStorage.removeItem(HISTORY_STORAGE_KEY);
      } else {
        setBanner({ type: "err", text: err.message });
      }
    }
  }

  async function loadReport(targetDate = reportDate) {
    try {
      const data = await fetchDailyReport(targetDate);
      setReportData(data);
    } catch (err) {
      setReportData(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchMenuItems()
      .then((data) => setMenuItems(data.menuItems))
      .catch((err) => setBanner({ type: "err", text: err.message }));

    loadReport("2026-12-15");

    const savedHistoryId = sessionStorage.getItem(HISTORY_STORAGE_KEY);
    if (savedHistoryId) {
      loadHistory(Number(savedHistoryId), true);
    }
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createOrder({ ...form, menuItemId: Number(form.menuItemId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleConfirm(orderId) {
    try {
      const data = await confirmOrder(orderId);
      setBanner({ type: "ok", text: `Đã xác nhận đơn #${data.order.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openIncreaseForm(order) {
    setDeliverTarget(null);
    setIncreaseTarget(order);
    setNewQuantityInput(String(order.quantity + 5));
  }

  async function handleIncreaseSubmit(event) {
    event.preventDefault();
    if (!increaseTarget) return;
    try {
      const parsedQty = newQuantityInput === "" ? null : Number(newQuantityInput);
      const data = await increaseOrder(increaseTarget.id, parsedQty);
      setBanner({
        type: "ok",
        text: `Đã tăng suất đơn #${data.order.id} lên ${data.order.quantity} suất · Phí lần này: ${money(data.fee)}`,
      });
      setIncreaseTarget(null);
      setHistoryView({ orderId: data.order.id, items: data.history || [] });
      sessionStorage.setItem(HISTORY_STORAGE_KEY, String(data.order.id));
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openDeliverForm(order) {
    setIncreaseTarget(null);
    setDeliverTarget(order);
    setLateMinutesInput("0");
  }

  async function handleDeliverSubmit(event) {
    event.preventDefault();
    if (!deliverTarget) return;
    try {
      const raw = lateMinutesInput.trim();
      const parsedLate = raw === "" ? null : Number(raw);
      const data = await deliverOrder(
        deliverTarget.id,
        raw !== "" && Number.isNaN(parsedLate) ? raw : parsedLate
      );
      const delivered = data.order;
      setBanner({
        type: "ok",
        text: `Đã giao đơn #${delivered.id} · Phí dịch vụ: ${money(delivered.serviceFee)} · VAT: ${money(
          delivered.vatAmount
        )} · Tổng tiền: ${money(delivered.totalAmount)}`,
      });
      setDeliverTarget(null);
      await refreshList();
      if (reportDate === delivered.deliveryDate) {
        await loadReport(reportDate);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleReportSubmit(event) {
    event.preventDefault();
    await loadReport(reportDate);
  }

  function closeHistoryView() {
    setHistoryView(null);
    sessionStorage.removeItem(HISTORY_STORAGE_KEY);
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  const historyOrder = historyView ? orders.find((o) => o.id === historyView.orderId) : null;

  return (
    <div>
      <h1>CateringBox</h1>
      <div className="meta">Đặt suất ăn cho công ty · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn suất ăn</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.menuItemId} onChange={(e) => setForm({ ...form, menuItemId: e.target.value })}>
            {menuItems.map((item) => (
              <option key={item.id} value={item.id}>
                {item.name} ({money(item.unitPrice)}/suất, {item.dailyLimit} suất/ngày)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên công ty"
            value={form.companyName}
            onChange={(e) => setForm({ ...form, companyName: e.target.value })}
          />
          <span />
          <label>
            Ngày giao <input type="date" value={form.deliveryDate} onChange={(e) => setForm({ ...form, deliveryDate: e.target.value })} />
          </label>
          <label>
            Số suất <input type="number" min="5" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <h3>Báo cáo theo ngày giao</h3>
        <form className="inline-form" onSubmit={handleReportSubmit}>
          <label className="filter-label">
            Chọn ngày báo cáo:
            <input
              type="date"
              value={reportDate}
              onChange={(e) => setReportDate(e.target.value)}
            />
          </label>
          <button type="submit">Xem báo cáo</button>
          {today !== "..." && (
            <button
              type="button"
              className="secondary"
              onClick={() => {
                setReportDate(today);
                loadReport(today);
              }}
            >
              Hôm nay ({today})
            </button>
          )}
        </form>
        {reportData && (
          <div className="report-grid">
            <div className="report-stat">
              <div className="stat-label">Ngày giao</div>
              <div className="stat-value">{reportData.date}</div>
            </div>
            <div className="report-stat">
              <div className="stat-label">Số đơn đã giao</div>
              <div className="stat-value">{reportData.deliveredOrders} đơn</div>
            </div>
            <div className="report-stat">
              <div className="stat-label">Tổng số suất đã giao</div>
              <div className="stat-value">{reportData.deliveredServings} suất</div>
            </div>
            <div className="report-stat">
              <div className="stat-label">Tỷ lệ lấp đầy</div>
              <div className="stat-value">
                {reportData.occupancyRate}%{" "}
                <span className="stat-sub">
                  ({reportData.deliveredServings}/{reportData.totalDailyLimit})
                </span>
              </div>
            </div>
            <div className="report-stat highlight">
              <div className="stat-label">Doanh thu</div>
              <div className="stat-value">{money(reportData.revenue)}</div>
            </div>
          </div>
        )}
      </div>

      {increaseTarget && (
        <div className="card subpanel">
          <h3>
            Tăng số suất – Đơn #{increaseTarget.id} ({increaseTarget.companyName})
          </h3>
          <div className="meta">
            Món: {increaseTarget.menuItem?.name} · Ngày giao: {increaseTarget.deliveryDate} · Hiện tại:{" "}
            <strong>{increaseTarget.quantity} suất</strong> · Đã tăng: {increaseTarget.modifyCount}/2 lần
          </div>
          <form className="inline-form" onSubmit={handleIncreaseSubmit}>
            <label className="filter-label">
              Số suất mới (tối đa +30 suất/lần):
              <input
                type="number"
                value={newQuantityInput}
                onChange={(e) => setNewQuantityInput(e.target.value)}
              />
            </label>
            <button type="submit">Xác nhận tăng suất</button>
            <button type="button" className="secondary" onClick={() => setIncreaseTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {deliverTarget && (
        <div className="card subpanel deliver-panel">
          <h3>
            Giao đơn – Đơn #{deliverTarget.id} ({deliverTarget.companyName})
          </h3>
          <div className="meta">
            Món: {deliverTarget.menuItem?.name} · Ngày giao: {deliverTarget.deliveryDate} · Tạm tính:{" "}
            <strong>{money(deliverTarget.baseAmount + deliverTarget.addedAmount)}</strong> (trễ ≥ 30 phút miễn phí dịch vụ)
          </div>
          <form className="inline-form" onSubmit={handleDeliverSubmit}>
            <label className="filter-label">
              Số phút giao trễ (không bắt buộc):
              <input
                type="number"
                min="0"
                placeholder="0"
                value={lateMinutesInput}
                onChange={(e) => setLateMinutesInput(e.target.value)}
              />
            </label>
            <button type="submit">Xác nhận giao đơn</button>
            <button type="button" className="secondary" onClick={() => setDeliverTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {historyView && (
        <div className="card subpanel">
          <div className="panel-header">
            <h3>
              Lịch sử tăng suất – Đơn #{historyView.orderId}
              {historyOrder ? ` (${historyOrder.companyName})` : ""}
            </h3>
            <button type="button" className="secondary" onClick={closeHistoryView}>
              Đóng lịch sử
            </button>
          </div>
          {historyOrder && (
            <div className="meta">
              Số lần đã tăng: {historyOrder.modifyCount}/2 · Tổng phí tăng suất cộng dồn:{" "}
              <strong>{money(historyOrder.addedAmount)}</strong>
            </div>
          )}
          {historyView.items.length === 0 ? (
            <div className="empty-note">Chưa có bản ghi lịch sử tăng suất nào trong MySQL cho đơn này.</div>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th>
                  <th>Số suất cũ</th>
                  <th>Số suất mới</th>
                  <th>Số suất thêm</th>
                  <th>Phí tăng suất</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyView.items.map((item, idx) => (
                  <tr key={item.id || idx}>
                    <td>{idx + 1}</td>
                    <td>{item.oldQuantity}</td>
                    <td>{item.newQuantity}</td>
                    <td>+{item.addedQuantity}</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.modifiedDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <label className="filter-label">
            Ngày giao:
            <input
              type="date"
              value={filters.date}
              onChange={(e) => changeFilter("date", e.target.value)}
            />
          </label>
          {filters.date && (
            <button type="button" className="secondary" onClick={() => changeFilter("date", "")}>
              Xoá ngày
            </button>
          )}
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Món</th>
              <th>Công ty</th>
              <th>Ngày giao</th>
              <th>Số suất</th>
              <th>Tạm tính</th>
              <th>Phí DV / VAT / Tổng</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{order.id}</td>
                <td>{order.menuItem?.name}</td>
                <td>{order.companyName}</td>
                <td>{order.deliveryDate}</td>
                <td>
                  {order.quantity}
                  {order.modifyCount > 0 && <span className="badge-mod"> (+{order.modifyCount} lần)</span>}
                </td>
                <td>{money(order.baseAmount + order.addedAmount)}</td>
                <td className="billing-cell">
                  {order.status === "DELIVERED" ? (
                    <div>
                      <div>DV: {money(order.serviceFee)} · VAT: {money(order.vatAmount)}</div>
                      <div>
                        <strong>Tổng: {money(order.totalAmount)}</strong>
                        {order.lateMinutes > 0 && <span className="late-tag"> (trễ {order.lateMinutes}p)</span>}
                      </div>
                    </div>
                  ) : (
                    <span className="muted">—</span>
                  )}
                </td>
                <td>{STATUS_LABELS[order.status] || order.status}</td>
                <td className="actions-cell">
                  {order.status === "PENDING" && (
                    <button type="button" onClick={() => handleConfirm(order.id)}>
                      Xác nhận
                    </button>
                  )}
                  {(order.status === "PENDING" || order.status === "CONFIRMED") && (
                    <button type="button" className="accent" onClick={() => openIncreaseForm(order)}>
                      Tăng suất
                    </button>
                  )}
                  {order.status === "CONFIRMED" && (
                    <button type="button" className="deliver-btn" onClick={() => openDeliverForm(order)}>
                      Giao đơn
                    </button>
                  )}
                  <button type="button" className="secondary" onClick={() => loadHistory(order.id)}>
                    Lịch sử ({order.modifyCount})
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
