import { useState } from "react";
import api, { getErrorMessage } from "../api/client";
export default function ProductForm({ product, onSaved, onCancel }) {
  const isEditing = Boolean(product);

  const [form, setForm] = useState({
    name: product?.name ?? "",
    barcode: product?.barcode ?? "",
    price: product?.price?.toString() ?? "",
    gstPercent: product?.gstPercent?.toString() ?? "0",
    minStock: product?.minStock?.toString() ?? "5",
  });

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  function handleChange(event) {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  async function handleSubmit(event) {
    event.preventDefault();

    if (saving) {
      return;
    }

    const name = form.name.trim();
    const barcode = form.barcode.trim();

    if (!name || !barcode) {
      setError("Product name and barcode are required.");
      return;
    }

    setSaving(true);
    setError("");

    // Stock quantity is changed through the stock module.
    const payload = {
      name,
      barcode,
      price: form.price,
      gstPercent: form.gstPercent,
      minStock: Number(form.minStock),
    };

    try {
      if (isEditing) {
        await api.put(`/products/${product.id}`, payload);
      } else {
        await api.post("/products", payload);
      }

      onSaved(
        isEditing
          ? "Product updated successfully."
          : "Product created successfully."
      );
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="card product-editor">
      <h2>{isEditing ? "Edit product" : "Add product"}</h2>

      <p className="muted">
        Stock quantity is managed separately through stock adjustments.
      </p>

      <form onSubmit={handleSubmit}>
        <fieldset className="product-fieldset" disabled={saving}>
          <div className="product-form-grid">
            <div className="form-field">
              <label htmlFor="product-name">Product name</label>
              <input
                id="product-name"
                name="name"
                type="text"
                value={form.name}
                onChange={handleChange}
                maxLength={150}
                required
              />
            </div>

            <div className="form-field">
              <label htmlFor="product-barcode">Barcode</label>
              <input
                id="product-barcode"
                name="barcode"
                type="text"
                value={form.barcode}
                onChange={handleChange}
                maxLength={50}
                pattern="[A-Za-z0-9\-]+"
                title="Use only letters, numbers, and hyphens."
                required
              />
            </div>

            <div className="form-field">
              <label htmlFor="product-price">Price (INR)</label>
              <input
                id="product-price"
                name="price"
                type="number"
                min="0.01"
                max="9999999999.99"
                step="0.01"
                value={form.price}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-field">
              <label htmlFor="product-gst">GST percentage</label>
              <input
                id="product-gst"
                name="gstPercent"
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={form.gstPercent}
                onChange={handleChange}
                required
              />
            </div>

            <div className="form-field">
              <label htmlFor="product-min-stock">Minimum stock</label>
              <input
                id="product-min-stock"
                name="minStock"
                type="number"
                min="0"
                max="2147483647"
                step="1"
                value={form.minStock}
                onChange={handleChange}
                required
              />
            </div>
          </div>

          {error && (
            <p className="error-message" role="alert">
              {error}
            </p>
          )}

          <div className="button-row form-actions">
            <button type="submit">
              {saving
                ? "Saving..."
                : isEditing
                  ? "Save changes"
                  : "Create product"}
            </button>

            <button
              type="button"
              className="secondary-button"
              onClick={onCancel}
            >
              Cancel
            </button>
          </div>
        </fieldset>
      </form>
    </section>
  );
}