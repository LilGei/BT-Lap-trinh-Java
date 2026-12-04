import axiosClient from "@/infrastructure/http/axiosClient";

export const extractList = (res) => {
  const payload = res?.data ?? res;
  if (Array.isArray(payload)) return payload;
  if (Array.isArray(payload?.content)) return payload.content;
  if (Array.isArray(payload?.items)) return payload.items;
  return [];
};

export const productApi = {
  // --- THƯƠNG HIỆU (BRANDS) ---
  getBrands: () => axiosClient.get("/brands"),
  createBrand: (data) => axiosClient.post("/brands", data),
  updateBrand: (id, data) => axiosClient.put(`/brands/${id}`, data),
  deleteBrand: (id) => axiosClient.delete(`/brands/${id}`),

  // --- DANH MỤC (CATEGORIES) ---
  getCategories: () => axiosClient.get("/categories"),
  createCategory: (data) => axiosClient.post("/categories", data),
  updateCategory: (id, data) => axiosClient.put(`/categories/${id}`, data),
  deleteCategory: (id) => axiosClient.delete(`/categories/${id}`),

  // --- SẢN PHẨM (PRODUCTS) ---
  getProducts: (params = {}) => axiosClient.get("/products", { params }),
  getProductById: (id) => axiosClient.get(`/products/${id}`),
    createProduct: (data) => {
    const payload = {
      ...data,
      variants:
        Array.isArray(data?.variants) && data.variants.length > 0
          ? data.variants
          : [
              {
                skuCode: data?.skuCode || "",
                retailPrice: Number(data?.retailPrice ?? 0),
                wholesalePrice: Number(data?.wholesalePrice ?? 0),
                reorderThreshold: Number(data?.reorderThreshold ?? 5),
              },
            ],
    };
    return axiosClient.post("/products", payload);
  },
  updateProduct: (id, data) => axiosClient.put(`/products/${id}`, data),
  toggleProductActive: (id, active = false) =>
    axiosClient.patch(`/products/${id}/active`, null, { params: { active } }),
  deleteProduct: (id) =>
    axiosClient.patch(`/products/${id}/active`, null, { params: { active: false } }),

  // --- BIẾN THỂ & MÃ VẠCH (VARIANTS / SKUS) ---
  getSkus: (params = {}) => axiosClient.get("/variants/search", { params }),
  getVariantByBarcode: (code) => axiosClient.get(`/variants/by-barcode/${code}`),
    createSku: (data) => {
    const productId = data?.productId;
    const price = Number(data?.retailPrice ?? data?.price ?? data?.sellingPrice ?? 0);
    return axiosClient.post(`/products/${productId}/variants`, {
      skuCode: data?.skuCode || data?.sku || "",
      color: data?.color || null,
      size: data?.size || null,
      retailPrice: price,
      wholesalePrice: Number(data?.wholesalePrice ?? price),
      reorderThreshold: Number(data?.reorderThreshold ?? 5),
      barcode: data?.barcode || null,
    });
  },
  updateSku: (id, data) => {
    const price = Number(data?.retailPrice ?? data?.price ?? data?.sellingPrice ?? 0);
    return axiosClient.put(`/variants/${id}/prices`, {
      retailPrice: price,
      wholesalePrice: Number(data?.wholesalePrice ?? price),
    });
  },
  updateReorderThreshold: (id, data) =>
    axiosClient.put(`/variants/${id}/reorder-threshold`, data),
  deleteSku: (id) =>
    axiosClient.patch(`/variants/${id}/active`, null, { params: { active: false } }),
  addBarcode: (variantId, data) =>
    axiosClient.post(`/variants/${variantId}/barcodes`, data),
  generateBarcode: (variantId) =>
    axiosClient.post(`/variants/${variantId}/barcodes/generate`),
  deleteBarcode: (variantId, barcodeId) =>
    axiosClient.delete(`/variants/${variantId}/barcodes/${barcodeId}`),
};

export default productApi;