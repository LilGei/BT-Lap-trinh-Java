import { useCallback, useEffect, useState } from "react";
import ProductArea from "@/presentation/components/pos/ProductArea";
import CartArea from "@/presentation/components/pos/CartArea";
import HeaderPos from "@/presentation/components/pos/HeaderPos";
import PosOnlineOrderNotification from "@/presentation/components/pos/PosOnlineOrderNotification";
import PosOrderHistory from "@/presentation/components/pos/PosOrderHistory";
import inventoryApi from "@/infrastructure/api/inventoryApi";
import productApi, { extractList } from "@/infrastructure/api/productApi";
import orderApi from "@/infrastructure/api/orderApi";
import "@/presentation/styles/PosPage.css";

const shopInfoStorageKey = "oism-pos-shop-info";
const defaultShopInfo = {
  name: "OISM POS",
  address: "",
  phone: "",
  email: "",
};

function loadShopInfo() {
  try {
    const savedShopInfo = window.localStorage.getItem(shopInfoStorageKey);
    if (!savedShopInfo) return defaultShopInfo;
    const parsed = JSON.parse(savedShopInfo);
    return parsed && typeof parsed === "object" ? { ...defaultShopInfo, ...parsed } : defaultShopInfo;
  } catch {
    return defaultShopInfo;
  }
}

function flattenSkusFromProducts(prodList = []) {
  return prodList.flatMap((prod) =>
    (prod.variants || []).map((v, idx) => ({
      ...v,
      id: v.id ?? `${prod.id}-${idx}`,
      productId: v.productId ?? prod.id,
      productName: v.productName ?? prod.name ?? "Sản phẩm",
      categoryName: v.categoryName ?? prod.categoryName ?? prod.category?.name ?? "Sản phẩm",
      skuCode: v.skuCode ?? v.sku ?? v.code ?? "",
      retailPrice: v.retailPrice ?? v.price ?? v.sellingPrice ?? 0,
      barcode: v.barcodes?.[0]?.code ?? v.barcode ?? "",
    }))
  );
}

function extractStockForBranch(sku, branchId) {
  const branchStocks = sku.branchStocks || sku.stocks || sku.inventories || [];
  if (Array.isArray(branchStocks) && branchStocks.length > 0) {
    const matched = branchStocks.find(
      (b) => String(b.branchId ?? b.warehouseId ?? b.id) === String(branchId)
    );
    if (matched) {
      return {
        onHand: Number(matched.onHand ?? matched.quantity ?? matched.stock ?? 0),
        reserved: Number(matched.reserved ?? 0),
      };
    }
  }

  if (sku.onHand !== undefined || sku.availableStock !== undefined || sku.stock !== undefined) {
    return {
      onHand: Number(sku.onHand ?? sku.availableStock ?? sku.stock ?? 0),
      reserved: Number(sku.reserved ?? 0),
    };
  }

  return null;
}

function PosPage() {
  const [branches, setBranches] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState("");
  const [cartItems, setCartItems] = useState([]);
  const [products, setProducts] = useState([]);
  const [shopInfo, setShopInfo] = useState(loadShopInfo);
  const [posOrders, setPosOrders] = useState([]);
  const [historyOpen, setHistoryOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const res = await inventoryApi.getBranches();
        const list = extractList(res).filter((b) => b.active !== false);
        if (!active) return;
        setBranches(list);
        if (list.length > 0) {
          setSelectedBranchId((prev) => prev || list[0].id);
        }
      } catch (err) {
        if (active) setLoadError("Không tải được danh sách chi nhánh.");
      }
    })();
    return () => { active = false; };
  }, []);

  const loadBranchData = useCallback(async () => {
    if (!selectedBranchId) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setLoadError("");

    try {
      const [skuRes, prodRes, stockRes, ordersRes] = await Promise.allSettled([
        productApi.getSkus(),
        productApi.getProducts(),
        inventoryApi.getInventoryStock({ branchId: selectedBranchId }),
        orderApi.getOrders({ branchId: selectedBranchId, limit: 50 }),
      ]);

      const directSkus =
        skuRes.status === "fulfilled" ? extractList(skuRes.value) : [];
      const prodList =
        prodRes.status === "fulfilled" ? extractList(prodRes.value) : [];
      const flatSkus = flattenSkusFromProducts(prodList);

      const mergedSkus = [...flatSkus];
      for (const item of directSkus) {
        const code = String(item.skuCode || item.sku || item.code || "").toLowerCase();
        const exists = mergedSkus.some(
          (m) =>
            (m.id && item.id && String(m.id) === String(item.id)) ||
            (code && String(m.skuCode || m.sku || m.code || "").toLowerCase() === code)
        );
        if (!exists) {
          mergedSkus.push({
            ...item,
            barcode: item.barcodes?.[0]?.code ?? item.barcode ?? "",
          });
        }
      }

      if (mergedSkus.length === 0 && skuRes.status === "rejected" && prodRes.status === "rejected") {
        setLoadError("Không tải được danh sách sản phẩm POS.");
      }

      const stocks =
        stockRes.status === "fulfilled" ? extractList(stockRes.value) : [];
      const stockMap = new Map(
        stocks.map((s) => [String(s.skuId ?? s.variantId ?? s.id), s])
      );

      const mappedProducts = mergedSkus
        .filter((sku) => sku.active !== false)
        .map((sku) => {
          const st = stockMap.get(String(sku.id));
          const fallbackStock = !st ? extractStockForBranch(sku, selectedBranchId) : null;
          const skuCode = sku.skuCode || sku.sku || sku.code || "";
          const variantSuffix = [sku.color, sku.size].filter(Boolean).join(" - ");
          const baseName = sku.productName || skuCode || "Sản phẩm";

          const onHand = st
            ? Number(st.onHand ?? st.quantity ?? 0)
            : fallbackStock
              ? fallbackStock.onHand
              : 0;
          const reserved = st
            ? Number(st.reserved ?? 0)
            : fallbackStock
              ? fallbackStock.reserved
              : 0;

          return {
            id: sku.id,
            sku: skuCode,
            name: variantSuffix ? `${baseName} (${variantSuffix})` : baseName,
            category: sku.categoryName || "Sản phẩm",
            price: Number(sku.retailPrice ?? sku.price ?? sku.sellingPrice ?? 0),
            onHand,
            reserved,
            barcode: sku.barcodes?.[0]?.code || sku.barcode || skuCode || "",
            icon: "📦",
            background: "#eef2ff",
          };
        });

      setProducts(mappedProducts);

      const rawOrders =
        ordersRes.status === "fulfilled"
          ? extractList(ordersRes.value).filter((o) => o.channel === "POS")
          : [];

      setPosOrders((prevOrders) => {
        const mappedFromApi = rawOrders.map((o) => ({
          id: o.orderCode || o.id,
          createdAt: o.createdAt || new Date().toISOString(),
          customer: { name: o.customerName || "Khách lẻ", phone: "" },
          items: [],
          subtotal: Number(o.totalAmount ?? 0),
          vat: 0,
          discount: 0,
          total: Number(o.totalAmount ?? 0),
          paymentMethod: "cash",
        }));
        return mappedFromApi.length > 0 ? mappedFromApi : prevOrders;
      });
    } catch (err) {
      setLoadError("Không tải được dữ liệu sản phẩm POS.");
    } finally {
      setLoading(false);
    }
  }, [selectedBranchId]);

  useEffect(() => {
    loadBranchData();
  }, [loadBranchData]);

  const handleBranchChange = (nextBranchId) => {
    setSelectedBranchId(nextBranchId);
    setCartItems([]);
  };

  const handleShopInfoSave = (nextShopInfo) => {
    try {
      window.localStorage.setItem(shopInfoStorageKey, JSON.stringify(nextShopInfo));
    } catch {
      return false;
    }
    setShopInfo(nextShopInfo);
    return true;
  };

  const handleClearCart = () => {
    if (cartItems.length === 0) return;
    if (window.confirm("Bạn có chắc muốn xóa toàn bộ sản phẩm khỏi giỏ hàng?")) {
      setCartItems([]);
    }
  };

  const handleAddProduct = (product) => {
    const currentItem = cartItems.find((item) => item.id === product.id);
    const available = product.onHand - product.reserved;
    if ((currentItem?.quantity ?? 0) >= available) return false;

    setCartItems((currentItems) => {
      const existing = currentItems.find((item) => item.id === product.id);
      if (existing) {
        if (existing.quantity >= available) return currentItems;
        return currentItems.map((item) =>
          item.id === product.id ? { ...item, quantity: item.quantity + 1 } : item
        );
      }
      return [...currentItems, { ...product, quantity: 1 }];
    });
    return true;
  };

  const handlePaymentComplete = async (order) => {
    setPosOrders((currentOrders) => [order, ...currentOrders]);
    await loadBranchData();
  };

  return (
    <div className="pos-page-shell">
      <HeaderPos
        onClearCart={handleClearCart}
        onHistory={() => setHistoryOpen((isOpen) => !isOpen)}
        historyOpen={historyOpen}
        cartIsEmpty={cartItems.length === 0}
        shopInfo={shopInfo}
        onShopInfoSave={handleShopInfoSave}
      />

      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 12,
          padding: "10px 24px",
          background: "#f8fafc",
          borderBottom: "1px solid #e2e8f0",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <strong style={{ fontSize: 14, color: "#0f172a" }}>Chi nhánh bán hàng:</strong>
          <select
            value={selectedBranchId}
            onChange={(e) => handleBranchChange(e.target.value)}
            style={{
              padding: "6px 12px",
              borderRadius: 8,
              border: "1px solid #cbd5e1",
              background: "#fff",
              fontWeight: 500,
            }}
          >
            {branches.length === 0 && <option value="">Chưa có chi nhánh</option>}
            {branches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name} ({b.code})
              </option>
            ))}
          </select>
        </div>
        <button
          type="button"
          onClick={loadBranchData}
          disabled={loading}
          style={{
            padding: "6px 12px",
            borderRadius: 8,
            border: "1px solid #cbd5e1",
            background: "#fff",
            cursor: "pointer",
          }}
        >
          {loading ? "Đang tải..." : "↻ Cập nhật tồn kho"}
        </button>
      </div>

      {loadError && (
        <div style={{ padding: "10px 24px", background: "#fef2f2", color: "#b91c1c" }}>
          {loadError}
        </div>
      )}

      <PosOnlineOrderNotification />
      {historyOpen ? (
        <PosOrderHistory orders={posOrders} />
      ) : (
        <div className="pos-page">
          <ProductArea
            products={products}
            cartItems={cartItems}
            onAddProduct={handleAddProduct}
          />
          <CartArea
            cartItems={cartItems}
            setCartItems={setCartItems}
            onPaymentComplete={handlePaymentComplete}
            shopInfo={shopInfo}
            branchId={selectedBranchId}
          />
        </div>
      )}
    </div>
  );
}

export default PosPage;